package org.tpc.di.digen;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.GatheringByteChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Future;

/**
 * Flattens {@code CustomerMgmt.xml} into {@code customer_xml} and
 * {@code account_xml} as the rows are generated.
 *
 * The document is a flat sequence of {@code TPCDI:Action} elements. One scan
 * thread could not keep up with the generators, so complete actions are handed
 * to several scanners. A general XML parser does not keep up either.
 */
final class ClickHouseCustomerXml implements GatheringByteChannel {
    private static final int FLUSH_BYTES = 32 * 1024 * 1024;
    private static final String CUSTOMER_DDL =
            "cx_action_type String, cx_action_ts Nullable(DateTime), cx_c_id Nullable(Int64), cx_c_tax_id String, "
                    + "cx_c_gndr String, cx_c_tier Nullable(Int32), cx_c_dob Nullable(Date), "
                    + "cx_c_l_name String, cx_c_f_name String, cx_c_m_name String, "
                    + "cx_c_adline1 String, cx_c_adline2 String, cx_c_zipcode String, cx_c_city String, "
                    + "cx_c_state_prov String, cx_c_ctry String, cx_c_prim_email String, cx_c_alt_email String, "
                    + "cx_p1_ctry String, cx_p1_area String, cx_p1_local String, cx_p1_ext String, "
                    + "cx_p2_ctry String, cx_p2_area String, cx_p2_local String, cx_p2_ext String, "
                    + "cx_p3_ctry String, cx_p3_area String, cx_p3_local String, cx_p3_ext String, "
                    + "cx_c_lcl_tx_id String, cx_c_nat_tx_id String";
    private static final String ACCOUNT_DDL =
            "ax_action_type String, ax_action_ts Nullable(DateTime), ax_c_id Nullable(Int64), ax_ca_id Nullable(Int64), "
                    + "ax_ca_tax_st Nullable(Int32), ax_ca_b_id Nullable(Int64), ax_ca_name String";

    private final ClickHouseChannelProvider owner;
    private final String customerInsert;
    private final String accountInsert;
    private final PipedOutputStream pipeOut;
    private final Thread parser;
    private volatile IOException failure;
    private boolean open = true;

    ClickHouseCustomerXml(ClickHouseChannelProvider owner) throws IOException {
        this.owner = owner;
        String customer = owner.ensureTable("customer_xml", CUSTOMER_DDL);
        String account = owner.ensureTable("account_xml", ACCOUNT_DDL);
        String settings = "SETTINGS format_csv_delimiter='|', input_format_csv_empty_as_default=1, date_time_input_format='best_effort', input_format_parallel_parsing=1 ";
        this.customerInsert = "INSERT INTO " + customer + " " + settings + "FORMAT CSV";
        this.accountInsert = "INSERT INTO " + account + " " + settings + "FORMAT CSV";
        PipedInputStream pipeIn = new PipedInputStream(32 << 20);
        this.pipeOut = new PipedOutputStream(pipeIn);
        this.parser = new Thread(new Runnable() {
            @Override
            public void run() {
                parse(pipeIn);
            }
        }, "digen-customer-xml");
        this.parser.start();
    }

    @Override
    public int write(ByteBuffer src) throws IOException {
        check();
        byte[] buf = ClickHouseChannelProvider.take(src);
        pipeOut.write(buf);
        check();
        return buf.length;
    }

    @Override
    public long write(ByteBuffer[] srcs, int offset, int length) throws IOException {
        long n = 0;
        for (int i = 0; i < length; i++) {
            n += write(srcs[offset + i]);
        }
        return n;
    }

    @Override
    public long write(ByteBuffer[] srcs) throws IOException {
        return write(srcs, 0, srcs.length);
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public void close() throws IOException {
        if (!open) {
            return;
        }
        open = false;
        pipeOut.close();
        try {
            parser.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("customer xml parser interrupted", e);
        }
        check();
    }

    private void check() throws IOException {
        IOException err = failure;
        if (err != null) {
            throw err;
        }
    }

    private static final int PARSERS = 8;
    private static final int CHUNK_BYTES = 1 << 20;
    private static final byte[] ACTION_END = "</TPCDI:Action>".getBytes();
    private static final byte[] STOP = new byte[0];

    private void parse(InputStream in) {
        BlockingQueue<byte[]> jobs = new ArrayBlockingQueue<byte[]>(PARSERS);
        Thread[] workers = new Thread[PARSERS];
        for (int i = 0; i < PARSERS; i++) {
            workers[i] = new Thread(new ChunkParser(jobs), "digen-customer-xml-" + i);
            workers[i].start();
        }
        try {
            split(in, jobs, CHUNK_BYTES);
        } catch (Exception e) {
            fail(e);
        } finally {
            try {
                for (int i = 0; i < PARSERS; i++) {
                    jobs.put(STOP);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                fail(e);
            }
            for (int i = 0; i < PARSERS; i++) {
                try {
                    workers[i].join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    fail(e);
                }
            }
        }
    }

    private void fail(Exception e) {
        if (failure == null) {
            failure = e instanceof IOException ? (IOException) e : new IOException("customer xml parse failed", e);
        }
    }

    private final class ChunkParser implements Runnable {
        private final BlockingQueue<byte[]> jobs;

        ChunkParser(BlockingQueue<byte[]> jobs) {
            this.jobs = jobs;
        }

        @Override
        public void run() {
            ByteArrayOutputStream customers = new ByteArrayOutputStream(1 << 20);
            ByteArrayOutputStream accounts = new ByteArrayOutputStream(1 << 20);
            List<Future<Void>> pending = new ArrayList<Future<Void>>();
            Flat flat = new Flat(ClickHouseCustomerXml.this, customers, accounts, pending);
            try {
                while (true) {
                    byte[] chunk = jobs.take();
                    if (chunk == STOP) {
                        break;
                    }
                    if (failure != null) {
                        continue;
                    }
                    flat.read(new java.io.ByteArrayInputStream(chunk));
                }
                flat.finish();
            } catch (Exception e) {
                fail(e);
            } finally {
                try {
                    owner.finishInserts(pending);
                } catch (IOException e) {
                    fail(e);
                }
            }
        }
    }

    private void flush(String insertSql, ByteArrayOutputStream batch, int nrows, List<Future<Void>> pending) throws IOException {
        if (batch.size() == 0) {
            return;
        }
        byte[] body = batch.toByteArray();
        batch.reset();
        owner.submitInsert(pending, insertSql, body);
        ClickHouseChannelProvider.addRows(nrows, body.length);
    }

    /**
     * Cut the document on complete actions. Row order across chunks does not
     * matter: the staging tables are {@code ORDER BY tuple()}.
     */
    private static void split(InputStream in, BlockingQueue<byte[]> jobs, int chunkBytes) throws IOException, InterruptedException {
        byte[] buf = new byte[4 << 20];
        int len = 0;
        int from = 0;
        int done = 0;
        while (true) {
            if (len == buf.length) {
                throw new IOException("customer action does not fit in the split buffer");
            }
            int n = in.read(buf, len, buf.length - len);
            if (n < 0) {
                break;
            }
            len += n;
            int search = done;
            while (search < len) {
                int at = find(buf, search, len, ACTION_END);
                if (at < 0) {
                    break;
                }
                done = at + ACTION_END.length;
                search = done;
                if (done - from >= chunkBytes) {
                    jobs.put(Arrays.copyOfRange(buf, from, done));
                    from = done;
                }
            }
            if (from > 0) {
                int keep = len - from;
                System.arraycopy(buf, from, buf, 0, keep);
                done -= from;
                len = keep;
                from = 0;
            }
        }
        if (len > from) {
            jobs.put(Arrays.copyOfRange(buf, from, len));
        }
    }

    private static int find(byte[] buf, int from, int to, byte[] needle) {
        int last = to - needle.length;
        for (int i = from; i <= last; i++) {
            if (buf[i] != needle[0]) {
                continue;
            }
            int j = 1;
            while (j < needle.length && buf[i + j] == needle[j]) {
                j++;
            }
            if (j == needle.length) {
                return i;
            }
        }
        return -1;
    }

    /** Package-visible so a direct scan can be checked without ClickHouse. */
    static byte[][] flatten(byte[] xml) throws IOException {
        return flatten(new java.io.ByteArrayInputStream(xml));
    }

    static byte[][] flatten(InputStream in) throws IOException {
        ByteArrayOutputStream customers = new ByteArrayOutputStream();
        ByteArrayOutputStream accounts = new ByteArrayOutputStream();
        new Flat(null, customers, accounts, null).read(in);
        return new byte[][] {customers.toByteArray(), accounts.toByteArray()};
    }

    /** Same rows as {@link #flatten(byte[])}, possibly in a different order. */
    static byte[][] flattenParallel(byte[] xml, int parsers, int chunkBytes) throws IOException, InterruptedException {
        BlockingQueue<byte[]> jobs = new ArrayBlockingQueue<byte[]>(parsers);
        ByteArrayOutputStream[] customers = new ByteArrayOutputStream[parsers];
        ByteArrayOutputStream[] accounts = new ByteArrayOutputStream[parsers];
        Thread[] workers = new Thread[parsers];
        for (int i = 0; i < parsers; i++) {
            customers[i] = new ByteArrayOutputStream();
            accounts[i] = new ByteArrayOutputStream();
            final ByteArrayOutputStream customerOut = customers[i];
            final ByteArrayOutputStream accountOut = accounts[i];
            workers[i] = new Thread(new Runnable() {
                @Override
                public void run() {
                    Flat flat = new Flat(null, customerOut, accountOut, null);
                    try {
                        while (true) {
                            byte[] chunk = jobs.take();
                            if (chunk == STOP) {
                                return;
                            }
                            flat.read(new java.io.ByteArrayInputStream(chunk));
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
            });
            workers[i].start();
        }
        split(new java.io.ByteArrayInputStream(xml), jobs, chunkBytes);
        for (int i = 0; i < parsers; i++) {
            jobs.put(STOP);
        }
        for (int i = 0; i < parsers; i++) {
            workers[i].join();
        }
        return new byte[][] {cat(customers), cat(accounts)};
    }

    private static byte[] cat(ByteArrayOutputStream[] parts) {
        int n = 0;
        for (int i = 0; i < parts.length; i++) {
            n += parts[i].size();
        }
        byte[] out = new byte[n];
        int o = 0;
        for (int i = 0; i < parts.length; i++) {
            byte[] b = parts[i].toByteArray();
            System.arraycopy(b, 0, out, o, b.length);
            o += b.length;
        }
        return out;
    }

    private static final class Flat {
        private static final int F_TYPE = 0;
        private static final int F_TS = 1;
        private static final int F_CID = 2;
        private static final int F_TAX = 3;
        private static final int F_GNDR = 4;
        private static final int F_TIER = 5;
        private static final int F_DOB = 6;
        private static final int F_LNAME = 7;
        private static final int F_FNAME = 8;
        private static final int F_MNAME = 9;
        private static final int F_AD1 = 10;
        private static final int F_AD2 = 11;
        private static final int F_ZIP = 12;
        private static final int F_CITY = 13;
        private static final int F_STATE = 14;
        private static final int F_CTRY = 15;
        private static final int F_PRIM = 16;
        private static final int F_ALT = 17;
        private static final int F_LCL = 30;
        private static final int F_NAT = 31;
        private static final int F_CAID = 32;
        private static final int F_CAST = 33;
        private static final int F_CABID = 34;
        private static final int F_CANAME = 35;
        private static final int NFIELDS = 36;

        private static final int TAG_ACTION = 1;
        private static final int TAG_CUSTOMER = 2;
        private static final int TAG_ACCOUNT = 3;
        private static final int TAG_PHONE1 = 4;
        private static final int TAG_PHONE2 = 5;
        private static final int TAG_PHONE3 = 6;
        private static final int TAG_CTRY_CODE = 7;
        private static final int TAG_AREA = 8;
        private static final int TAG_LOCAL = 9;
        private static final int TAG_EXT = 10;

        private static final int[] CUSTOMER_FIELDS = {
                F_TYPE, F_TS, F_CID, F_TAX, F_GNDR, F_TIER, F_DOB,
                F_LNAME, F_FNAME, F_MNAME, F_AD1, F_AD2, F_ZIP, F_CITY, F_STATE, F_CTRY, F_PRIM, F_ALT,
                18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, F_LCL, F_NAT
        };
        private static final int[] ACCOUNT_FIELDS = {F_TYPE, F_TS, F_CID, F_CAID, F_CAST, F_CABID, F_CANAME};

        private final ClickHouseCustomerXml owner;
        private final ByteArrayOutputStream customers;
        private final ByteArrayOutputStream accounts;
        private final List<Future<Void>> pending;
        private final byte[] buf = new byte[1 << 20];
        private byte[] arena = new byte[4096];
        private final int[] off = new int[NFIELDS];
        private final int[] len = new int[NFIELDS];
        private final byte[] row = new byte[2048];
        private int arenaLen;
        /** Text up to the next tag belongs to that tag's closing name. */
        private boolean openValue;
        private int phone;
        private boolean sawCustomer;
        private int customerRows;
        private int accountRows;

        Flat(ClickHouseCustomerXml owner, ByteArrayOutputStream customers, ByteArrayOutputStream accounts, List<Future<Void>> pending) {
            this.owner = owner;
            this.customers = customers;
            this.accounts = accounts;
            this.pending = pending;
        }

        void read(InputStream in) throws IOException {
            int pos = 0;
            int lim = 0;
            boolean eof = false;
            while (true) {
                int consumed = process(pos, lim, eof);
                if (eof) {
                    return;
                }
                if (consumed > 0 && consumed < lim) {
                    int keep = lim - consumed;
                    System.arraycopy(buf, consumed, buf, 0, keep);
                    pos = 0;
                    lim = keep;
                } else if (consumed == lim) {
                    pos = 0;
                    lim = 0;
                } else {
                    pos = consumed;
                }
                if (lim == buf.length) {
                    throw new IOException("customer xml token does not fit in the scan buffer");
                }
                int n = in.read(buf, lim, buf.length - lim);
                if (n < 0) {
                    eof = true;
                    pos = 0;
                    continue;
                }
                lim += n;
            }
        }

        void finish() throws IOException {
            if (owner == null) {
                return;
            }
            owner.flush(owner.customerInsert, customers, customerRows, pending);
            owner.flush(owner.accountInsert, accounts, accountRows, pending);
            customerRows = 0;
            accountRows = 0;
        }

        /** @return index up to which input is fully consumed */
        private int process(int i, int end, boolean eof) throws IOException {
            while (i < end) {
                int lt = indexOf(buf, i, end, (byte) '<');
                if (lt < 0) {
                    if (!eof) {
                        return i;
                    }
                    openValue = false;
                    return end;
                }
                if (openValue) {
                    int close = indexOfGt(buf, lt, end);
                    if (close < 0) {
                        return eof ? end : i;
                    }
                    int field = endLeaf(lt, close);
                    if (field >= 0) {
                        putField(field, buf, i, lt);
                    }
                    openValue = false;
                }
                int gt = indexOfGt(buf, lt, end);
                if (gt < 0) {
                    if (lt + 3 < end && buf[lt + 1] == '!' && buf[lt + 2] == '-' && buf[lt + 3] == '-') {
                        int close = indexOfClose(buf, lt + 4, end);
                        if (close < 0) {
                            return eof ? end : lt;
                        }
                        i = close;
                        continue;
                    }
                    return eof ? end : lt;
                }
                onTag(lt, gt);
                i = gt + 1;
            }
            return i;
        }

        private void onTag(int lt, int gt) throws IOException {
            int name = lt + 1;
            if (name >= gt) {
                return;
            }
            byte kind = buf[name];
            if (kind == '?' || kind == '!') {
                return;
            }
            boolean end = false;
            if (kind == '/') {
                end = true;
                name++;
            }
            int nameEnd = name;
            while (nameEnd < gt && buf[nameEnd] > ' ' && buf[nameEnd] != '/') {
                nameEnd++;
            }
            int id = tag(buf, name, nameEnd);
            if (end) {
                onEnd(id);
                return;
            }
            int slash = gt - 1;
            while (slash > lt && buf[slash] <= ' ') {
                slash--;
            }
            boolean empty = buf[slash] == '/';
            int attrEnd = empty ? slash : gt;
            onStart(id, nameEnd, attrEnd, empty);
        }

        private void onStart(int id, int attrFrom, int attrTo, boolean empty) throws IOException {
            if (id == TAG_ACTION) {
                resetAction();
                attrs(attrFrom, attrTo, true);
                return;
            }
            if (id == TAG_CUSTOMER) {
                sawCustomer = true;
                attrs(attrFrom, attrTo, false);
                return;
            }
            if (id == TAG_ACCOUNT) {
                len[F_CAID] = 0;
                len[F_CAST] = 0;
                len[F_CABID] = 0;
                len[F_CANAME] = 0;
                accountAttrs(attrFrom, attrTo);
                if (empty) {
                    endAccount();
                }
                return;
            }
            if (id == TAG_PHONE1) {
                phone = 1;
                return;
            }
            if (id == TAG_PHONE2) {
                phone = 2;
                return;
            }
            if (id == TAG_PHONE3) {
                phone = 3;
                return;
            }
            if (leaf(id) >= 0 && !empty) {
                openValue = true;
            }
        }

        private void onEnd(int id) throws IOException {
            if (id == TAG_PHONE1 || id == TAG_PHONE2 || id == TAG_PHONE3) {
                phone = 0;
                return;
            }
            if (id == TAG_ACCOUNT) {
                endAccount();
                return;
            }
            if (id == TAG_ACTION && sawCustomer) {
                writeRow(customers, CUSTOMER_FIELDS);
                customerRows++;
                if (owner != null && customers.size() >= FLUSH_BYTES) {
                    owner.flush(owner.customerInsert, customers, customerRows, pending);
                    customerRows = 0;
                }
            }
        }

        /** Field id of a closing tag, or -1. The generator writes middle name as {@code <C_F_NAME>…</C_M_NAME>}. */
        private int endLeaf(int lt, int gt) {
            int name = lt + 1;
            if (name >= gt || buf[name] != '/') {
                return -1;
            }
            name++;
            int nameEnd = name;
            while (nameEnd < gt && buf[nameEnd] > ' ' && buf[nameEnd] != '/') {
                nameEnd++;
            }
            return leaf(tag(buf, name, nameEnd));
        }

        private int leaf(int id) {
            if (id == TAG_CTRY_CODE) {
                return phone == 1 ? 18 : phone == 2 ? 22 : phone == 3 ? 26 : -1;
            }
            if (id == TAG_AREA) {
                return phone == 1 ? 19 : phone == 2 ? 23 : phone == 3 ? 27 : -1;
            }
            if (id == TAG_LOCAL) {
                return phone == 1 ? 20 : phone == 2 ? 24 : phone == 3 ? 28 : -1;
            }
            if (id == TAG_EXT) {
                return phone == 1 ? 21 : phone == 2 ? 25 : phone == 3 ? 29 : -1;
            }
            if (id >= 100) {
                return id - 100;
            }
            return -1;
        }

        private void endAccount() throws IOException {
            writeRow(accounts, ACCOUNT_FIELDS);
            accountRows++;
            if (owner != null && accounts.size() >= FLUSH_BYTES) {
                owner.flush(owner.accountInsert, accounts, accountRows, pending);
                accountRows = 0;
            }
        }

        private void resetAction() {
            arenaLen = 0;
            for (int i = 0; i < NFIELDS; i++) {
                len[i] = 0;
            }
            openValue = false;
            phone = 0;
            sawCustomer = false;
        }

        private void attrs(int from, int to, boolean action) {
            int i = from;
            while (i < to) {
                while (i < to && buf[i] <= ' ') {
                    i++;
                }
                if (i >= to || buf[i] == '/' || buf[i] == '>') {
                    break;
                }
                int ns = i;
                while (i < to && buf[i] != '=' && buf[i] > ' ') {
                    i++;
                }
                int ne = i;
                while (i < to && buf[i] != '"') {
                    i++;
                }
                if (i >= to) {
                    break;
                }
                i++;
                int vs = i;
                while (i < to && buf[i] != '"') {
                    i++;
                }
                int ve = i;
                if (i < to) {
                    i++;
                }
                int field = action ? actionAttr(buf, ns, ne) : customerAttr(buf, ns, ne);
                if (field >= 0) {
                    putField(field, buf, vs, ve);
                }
            }
        }

        private void accountAttrs(int from, int to) {
            int i = from;
            while (i < to) {
                while (i < to && buf[i] <= ' ') {
                    i++;
                }
                if (i >= to || buf[i] == '/' || buf[i] == '>') {
                    break;
                }
                int ns = i;
                while (i < to && buf[i] != '=' && buf[i] > ' ') {
                    i++;
                }
                int ne = i;
                while (i < to && buf[i] != '"') {
                    i++;
                }
                if (i >= to) {
                    break;
                }
                i++;
                int vs = i;
                while (i < to && buf[i] != '"') {
                    i++;
                }
                int ve = i;
                if (i < to) {
                    i++;
                }
                if (eq(buf, ns, ne, "CA_ID")) {
                    putField(F_CAID, buf, vs, ve);
                } else if (eq(buf, ns, ne, "CA_TAX_ST")) {
                    putField(F_CAST, buf, vs, ve);
                }
            }
        }

        private void putField(int field, byte[] src, int s, int e) {
            while (s < e && src[s] <= ' ') {
                s++;
            }
            while (e > s && src[e - 1] <= ' ') {
                e--;
            }
            int n = e - s;
            if (arenaLen + n > arena.length) {
                byte[] bigger = new byte[Math.max(arena.length * 2, arenaLen + n)];
                System.arraycopy(arena, 0, bigger, 0, arenaLen);
                arena = bigger;
            }
            off[field] = arenaLen;
            int d = arenaLen;
            for (int i = s; i < e; i++) {
                byte c = src[i];
                if (c == '|' || c == '\n' || c == '\r') {
                    c = ' ';
                }
                arena[d++] = c;
            }
            len[field] = d - arenaLen;
            arenaLen = d;
        }

        private void writeRow(ByteArrayOutputStream out, int[] fields) throws IOException {
            int n = 0;
            for (int k = 0; k < fields.length; k++) {
                if (k > 0) {
                    row[n++] = '|';
                }
                int field = fields[k];
                int s = off[field];
                int ln = len[field];
                if (n + ln + 1 > row.length) {
                    out.write(row, 0, n);
                    out.write(arena, s, ln);
                    for (int r = k + 1; r < fields.length; r++) {
                        out.write('|');
                        int f = fields[r];
                        out.write(arena, off[f], len[f]);
                    }
                    out.write('\n');
                    return;
                }
                if (ln > 0) {
                    System.arraycopy(arena, s, row, n, ln);
                    n += ln;
                }
            }
            row[n++] = '\n';
            out.write(row, 0, n);
        }

        private static int actionAttr(byte[] b, int s, int e) {
            int n = e - s;
            if (n == 10 && b[s + 6] == 'T') {
                return F_TYPE;
            }
            if (n == 8 && b[s + 6] == 'T') {
                return F_TS;
            }
            return -1;
        }

        private static int customerAttr(byte[] b, int s, int e) {
            int n = e - s;
            if (n == 4) {
                return F_CID;
            }
            if (n == 8 && b[s + 2] == 'T') {
                return F_TAX;
            }
            if (n == 6 && b[s + 2] == 'G') {
                return F_GNDR;
            }
            if (n == 6 && b[s + 2] == 'T') {
                return F_TIER;
            }
            if (n == 5) {
                return F_DOB;
            }
            return -1;
        }

        private static int tag(byte[] b, int s, int e) {
            for (int i = s; i < e; i++) {
                if (b[i] == ':') {
                    s = i + 1;
                    break;
                }
            }
            int n = e - s;
            if (n == 6 && b[s] == 'A') {
                return TAG_ACTION;
            }
            if (n == 7 && b[s] == 'A' && b[s + 1] == 'c' && b[s + 6] == 't') {
                return TAG_ACCOUNT;
            }
            if (n == 8 && b[s] == 'C' && b[s + 1] == 'u') {
                return TAG_CUSTOMER;
            }
            if (n == 9 && b[s] == 'C' && b[s + 2] == 'P') {
                byte which = b[s + 8];
                if (which == '1') {
                    return TAG_PHONE1;
                }
                if (which == '2') {
                    return TAG_PHONE2;
                }
                if (which == '3') {
                    return TAG_PHONE3;
                }
            }
            if (n == 11 && b[s] == 'C' && b[s + 2] == 'C') {
                return TAG_CTRY_CODE;
            }
            if (n == 11 && b[s] == 'C' && b[s + 2] == 'A' && b[s + 3] == 'R') {
                return TAG_AREA;
            }
            if (n == 7 && b[s] == 'C' && b[s + 2] == 'L') {
                return TAG_LOCAL;
            }
            if (n == 5 && b[s] == 'C') {
                return TAG_EXT;
            }
            if (n == 8 && b[s] == 'C' && b[s + 2] == 'L') {
                return 100 + F_LNAME;
            }
            if (n == 8 && b[s] == 'C' && b[s + 2] == 'F') {
                return 100 + F_FNAME;
            }
            if (n == 8 && b[s] == 'C' && b[s + 2] == 'M') {
                return 100 + F_MNAME;
            }
            if (n == 9 && b[s] == 'C' && b[s + 3] == 'D' && b[s + 8] == '1') {
                return 100 + F_AD1;
            }
            if (n == 9 && b[s] == 'C' && b[s + 3] == 'D' && b[s + 8] == '2') {
                return 100 + F_AD2;
            }
            if (n == 9 && b[s] == 'C' && b[s + 2] == 'Z') {
                return 100 + F_ZIP;
            }
            if (n == 6 && b[s] == 'C' && b[s + 2] == 'C' && b[s + 3] == 'I') {
                return 100 + F_CITY;
            }
            if (n == 12 && b[s + 2] == 'S') {
                return 100 + F_STATE;
            }
            if (n == 6 && b[s] == 'C' && b[s + 2] == 'C' && b[s + 3] == 'T') {
                return 100 + F_CTRY;
            }
            if (n == 12 && b[s + 2] == 'P') {
                return 100 + F_PRIM;
            }
            if (n == 11 && b[s] == 'C' && b[s + 2] == 'A' && b[s + 3] == 'L') {
                return 100 + F_ALT;
            }
            if (n == 11 && b[s] == 'C' && b[s + 2] == 'L') {
                return 100 + F_LCL;
            }
            if (n == 11 && b[s] == 'C' && b[s + 2] == 'N') {
                return 100 + F_NAT;
            }
            if (n == 7 && b[s] == 'C' && b[s + 1] == 'A' && b[s + 3] == 'B') {
                return 100 + F_CABID;
            }
            if (n == 7 && b[s] == 'C' && b[s + 1] == 'A' && b[s + 3] == 'N') {
                return 100 + F_CANAME;
            }
            return 0;
        }

        private static boolean eq(byte[] b, int s, int e, String literal) {
            int n = e - s;
            if (n != literal.length()) {
                return false;
            }
            for (int i = 0; i < n; i++) {
                if (b[s + i] != literal.charAt(i)) {
                    return false;
                }
            }
            return true;
        }

        private static int indexOf(byte[] b, int from, int to, byte needle) {
            for (int i = from; i < to; i++) {
                if (b[i] == needle) {
                    return i;
                }
            }
            return -1;
        }

        private static int indexOfGt(byte[] b, int from, int to) {
            boolean quote = false;
            for (int i = from + 1; i < to; i++) {
                byte c = b[i];
                if (c == '"') {
                    quote = !quote;
                } else if (c == '>' && !quote) {
                    return i;
                }
            }
            return -1;
        }

        private static int indexOfClose(byte[] b, int from, int to) {
            for (int i = from; i + 2 < to; i++) {
                if (b[i] == '-' && b[i + 1] == '-' && b[i + 2] == '>') {
                    return i + 3;
                }
            }
            return -1;
        }
    }
}
