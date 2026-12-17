package org.tpc.di.digen;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.channels.GatheringByteChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicLong;

import pdgf.util.caching.fileWriter.OutputFileWriter;

/**
 * Sends each PDGF output straight into the TPC-DI staging table with its real
 * columns. Rows are the delimited fields of that output, cast by ClickHouse
 * into the same types as {@code ch_ddl_cluster.sql}. No data file is written.
 * Opening a table that already exists fails the run.
 */
public class ClickHouseChannelProvider implements OutputFileWriter.ChannelProvider {
    static final String PROP_URL = "digen.ch.url";
    static final String PROP_DATABASE = "digen.ch.database";
    static final String PROP_OUTDIR = "digen.ch.outdir";

    private static final int FLUSH_BYTES = 32 * 1024 * 1024;
    private static final String CSV_SETTINGS =
            "SETTINGS format_csv_delimiter='%s', input_format_csv_empty_as_default=1, date_time_input_format='best_effort', input_format_parallel_parsing=1 ";
    private static final Inserts INSERTS = new Inserts();

    static {
        System.setProperty("http.keepAlive", "true");
        System.setProperty("http.maxConnections", "8");
    }
    private static final Object DDL = new Object();
    private static final Set<String> created = new HashSet<String>();
    private static final AtomicLong rows = new AtomicLong();
    private static final AtomicLong bytes = new AtomicLong();
    private static final AtomicLong tables = new AtomicLong();
    private static volatile boolean progressStarted;
    private static volatile boolean mergesPaused;
    private static long progressAt;
    private static long progressBytes;

    private final String baseUrl;
    private final String database;
    private final String outdir;

    public ClickHouseChannelProvider() {
        this(System.getProperty(PROP_URL), System.getProperty(PROP_DATABASE), System.getProperty(PROP_OUTDIR, ""));
    }

    ClickHouseChannelProvider(String url, String database, String outdir) {
        if (url == null || url.isEmpty()) {
            throw new IllegalStateException("missing " + PROP_URL);
        }
        if (database == null || !database.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalStateException("missing or illegal " + PROP_DATABASE);
        }
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        this.database = database;
        this.outdir = outdir == null ? "" : outdir;
    }

    /** SELECT 1 and create the database. Called from DIGen before PDGF starts. */
    public static void prepare(String url, String database) throws IOException {
        ClickHouseChannelProvider client = new ClickHouseChannelProvider(url, database, "");
        client.exec("SELECT 1", null);
        client.exec("CREATE DATABASE IF NOT EXISTS " + quote(database), null);
        // Merges are stopped per table in ensureTable. Resume them when the load ends.
        if (!mergesPaused) {
            mergesPaused = true;
            final String resumeUrl = client.baseUrl;
            final String resumeDb = database;
            Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        new ClickHouseChannelProvider(resumeUrl, resumeDb, "").exec("SYSTEM START MERGES", null);
                    } catch (IOException ignored) {
                    }
                }
            }, "digen-clickhouse-merges"));
        }
    }

    @Override
    public GatheringByteChannel getChannel(String fileName, boolean append) throws IOException {
        String rel = relativePath(fileName);
        if (rel.endsWith("/CustomerMgmt.xml") || rel.equals("CustomerMgmt.xml")) {
            return new ClickHouseCustomerXml(this);
        }
        Target target = targetFor(rel);
        if (target == null) {
            throw new IOException("no column schema for " + rel);
        }
        String qualified = ensureTable(target.table, target.ddl);
        String insert;
        if (target.line) {
            insert = "INSERT INTO " + qualified + " FORMAT LineAsString";
        } else if (target.delimiter == ',') {
            insert = "INSERT INTO " + qualified + " SETTINGS input_format_parallel_parsing=1 FORMAT CSV";
        } else {
            insert = "INSERT INTO " + qualified + " " + String.format(CSV_SETTINGS, sqlChar(target.delimiter)) + "FORMAT CSV";
        }
        return new RowChannel(this, insert, target.skipHeader, target.batchPrefix);
    }

    @Override
    public String getAbsolutePath(String fileName) {
        return new File(fileName).getAbsolutePath();
    }

    String ensureTable(String table, String ddl) throws IOException {
        String qualified = quote(database) + "." + quote(table);
        synchronized (DDL) {
            if (!created.contains(qualified)) {
                String exists = exec("EXISTS TABLE " + qualified, null).trim();
                if ("1".equals(exists)) {
                    String msg = "table " + database + "." + table + " already exists";
                    System.err.println(msg);
                    throw new IOException(msg);
                }
                exec("CREATE TABLE " + qualified + " (" + ddl + ") ENGINE = MergeTree ORDER BY tuple()", null);
                // Merges rewrite parts while the insert is still running and saturate the disk.
                exec("SYSTEM STOP MERGES " + qualified, null);
                created.add(qualified);
                tables.incrementAndGet();
                System.out.println("digen clickhouse create " + database + "." + table);
                startProgress();
            }
        }
        return qualified;
    }

    String exec(String query, byte[] body) throws IOException {
        HttpURLConnection conn = null;
        try {
            String target = baseUrl + "/?query=" + URLEncoder.encode(query, "UTF-8");
            conn = (HttpURLConnection) new URL(target).openConnection(Proxy.NO_PROXY);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(600000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            byte[] payload = body == null ? new byte[0] : body;
            conn.setFixedLengthStreamingMode(payload.length);
            OutputStream out = conn.getOutputStream();
            out.write(payload);
            out.close();
            int code = conn.getResponseCode();
            InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String text = read(in);
            if (code >= 400) {
                conn.disconnect();
                throw new IOException("ClickHouse HTTP " + code + " for " + query + ": " + text);
            }
            return text;
        } catch (IOException e) {
            if (conn != null) {
                conn.disconnect();
            }
            throw e;
        }
    }

    void submitInsert(List<Future<Void>> pending, String sql, byte[] body) throws IOException {
        reap(pending);
        pending.add(INSERTS.submit(this, sql, body));
    }

    void finishInserts(List<Future<Void>> pending) throws IOException {
        for (int i = 0; i < pending.size(); i++) {
            Inserts.join(pending.get(i));
        }
        pending.clear();
    }

    private static void reap(List<Future<Void>> pending) throws IOException {
        Iterator<Future<Void>> it = pending.iterator();
        while (it.hasNext()) {
            Future<Void> future = it.next();
            if (future.isDone()) {
                Inserts.join(future);
                it.remove();
            }
        }
    }

    static void addRows(long n, long nbytes) {
        rows.addAndGet(n);
        bytes.addAndGet(nbytes);
    }

    private static String read(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] tmp = new byte[4096];
        int n;
        int cap = 4096;
        while ((n = in.read(tmp)) >= 0 && buf.size() < cap) {
            buf.write(tmp, 0, Math.min(n, cap - buf.size()));
        }
        in.close();
        return buf.toString("UTF-8");
    }

    static String quote(String ident) {
        return "`" + ident.replace("`", "``") + "`";
    }

    private static String sqlChar(char delimiter) {
        return delimiter == '\'' ? "\\'" : String.valueOf(delimiter);
    }

    private String relativePath(String fileName) {
        String abs = new File(fileName).getAbsolutePath();
        if (outdir != null && !outdir.isEmpty()) {
            String root = new File(outdir).getAbsolutePath();
            if (!root.endsWith(File.separator)) {
                root = root + File.separator;
            }
            if (abs.startsWith(root)) {
                return abs.substring(root.length()).replace('\\', '/');
            }
        }
        return abs.replace('\\', '/');
    }

    private static Target targetFor(String rel) {
        int slash = rel.lastIndexOf('/');
        String dir = slash < 0 ? "" : rel.substring(0, slash);
        String file = slash < 0 ? rel : rel.substring(slash + 1);
        int batch = batchOf(dir);
        if (file.endsWith("_audit.csv")) {
            return Target.csv("audit", AUDIT, ',', true, 0);
        }
        if (file.startsWith("FINWIRE")) {
            return Target.line("financial_news", "fn_line String");
        }
        if ("BatchDate.txt".equals(file)) {
            return Target.csv("batchdate", "batch_id UInt8, batch_date Date", ',', false, batch);
        }
        if ("Prospect.csv".equals(file)) {
            return Target.csv("prospect", PROSPECT, ',', false, 0);
        }
        if ("HR.csv".equals(file)) {
            return Target.csv("broker", BROKER, ',', false, 0);
        }
        if (batch >= 2) {
            if ("Trade.txt".equals(file)) {
                return Target.pipe("trade_msg", TRADE_MSG);
            }
            if ("CashTransaction.txt".equals(file)) {
                return Target.pipe("cash_transaction_msg", CASH_MSG);
            }
            if ("HoldingHistory.txt".equals(file)) {
                return Target.pipe("holding_history_msg", HOLDING_MSG);
            }
            if ("WatchHistory.txt".equals(file)) {
                return Target.pipe("watch_history_msg", WATCH_MSG);
            }
            if ("DailyMarket.txt".equals(file)) {
                return Target.pipe("daily_market_msg", MARKET_MSG);
            }
            if ("Customer.txt".equals(file)) {
                return Target.pipe("customer_msg", CUSTOMER_MSG);
            }
            if ("Account.txt".equals(file)) {
                return Target.pipe("account_msg", ACCOUNT_MSG);
            }
        }
        if ("Trade.txt".equals(file)) {
            return Target.pipe("trade", TRADE);
        }
        if ("TradeHistory.txt".equals(file)) {
            return Target.pipe("trade_history", TRADE_HISTORY);
        }
        if ("CashTransaction.txt".equals(file)) {
            return Target.pipe("cash_transaction", CASH);
        }
        if ("HoldingHistory.txt".equals(file)) {
            return Target.pipe("holding_history", HOLDING);
        }
        if ("WatchHistory.txt".equals(file)) {
            return Target.pipe("watch_history", WATCH);
        }
        if ("DailyMarket.txt".equals(file)) {
            return Target.pipe("daily_market", MARKET);
        }
        if ("Date.txt".equals(file)) {
            return Target.pipe("date", strings("d_f", 18));
        }
        if ("Time.txt".equals(file)) {
            return Target.pipe("time", strings("t_f", 10));
        }
        if ("Industry.txt".equals(file)) {
            return Target.pipe("industry", "in_id String, in_name String, in_sector_id String");
        }
        if ("StatusType.txt".equals(file)) {
            return Target.pipe("status_type", "st_id String, st_name String");
        }
        if ("TaxRate.txt".equals(file)) {
            return Target.pipe("tax_rate", "tx_id String, tx_name String, tx_rate Nullable(Float64)");
        }
        if ("TradeType.txt".equals(file)) {
            return Target.pipe("trade_type", "tt_id String, tt_name String, tt_is_market Nullable(UInt8), tt_is_sell Nullable(UInt8)");
        }
        return null;
    }

    private static int batchOf(String dir) {
        if (!dir.startsWith("Batch")) {
            return 0;
        }
        try {
            return Integer.parseInt(dir.substring("Batch".length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String strings(String prefix, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= n; i++) {
            if (i > 1) {
                sb.append(", ");
            }
            sb.append(prefix).append(String.format("%02d", i)).append(" String");
        }
        return sb.toString();
    }

    private static String msg(String prefix, int n) {
        StringBuilder sb = new StringBuilder();
        sb.append(prefix).append("_op String");
        for (int i = 1; i <= n; i++) {
            sb.append(", ").append(prefix).append("_f").append(String.format("%02d", i)).append(" String");
        }
        return sb.toString();
    }

    private static final String TRADE =
            "t_id Nullable(Int64), t_dts Nullable(DateTime), t_st_id String, t_tt_id String, t_is_cash Nullable(UInt8), "
                    + "t_s_symb String, t_quantity Nullable(Int32), t_bid_price Nullable(Float64), t_ca_id Nullable(Int64), "
                    + "t_exec_name String, t_trade_price Nullable(Float64), t_chrg Nullable(Float64), t_comm Nullable(Float64), t_tax Nullable(Float64)";
    private static final String TRADE_HISTORY = "th_t_id Nullable(Int64), th_dts Nullable(DateTime), th_st_id String";
    private static final String CASH = "ct_ca_id Nullable(Int64), ct_dts Nullable(DateTime), ct_amt Nullable(Float64), ct_name String";
    private static final String HOLDING = "hh_h_t_id Nullable(Int64), hh_t_id Nullable(Int64), hh_ca_id Nullable(Int64), hh_quantity Nullable(Int32)";
    private static final String WATCH = "wh_w_c_id Nullable(Int64), wh_s_symb String, wh_dts Nullable(DateTime), wh_action String";
    private static final String MARKET =
            "dm_date Nullable(Date), dm_s_symb String, dm_close Nullable(Float64), dm_high Nullable(Float64), dm_low Nullable(Float64), dm_vol Nullable(Int64)";
    private static final String PROSPECT =
            "p_agency_id String, p_last_name String, p_first_name String, p_middle_initial String, p_gndr String, p_title String, "
                    + "p_adline1 String, p_adline2 String, p_zipcode String, p_city String, p_state_prov String, p_ctry String, "
                    + "p_phone1 String, p_phone2 String, p_phone3 String, p_email1 String, p_email2 String, p_age String, "
                    + "p_education String, p_income String, p_employer String, p_num_credit_cards String";
    private static final String BROKER =
            "employee_id Nullable(Int32), manager_id Nullable(Int32), first_name String, last_name String, mi String, "
                    + "job_code Nullable(Int32), branch String, office String, phone String";
    private static final String CUSTOMER_MSG =
            "cm_op String, c_id Nullable(Int64), c_ca_id Nullable(Int64), c_tax_id String, c_status String, c_l_name String, "
                    + "c_f_name String, c_m_name String, c_gndr String, c_tier Nullable(Int32), c_dob Nullable(Date), "
                    + "c_adline1 String, c_adline2 String, c_zipcode String, c_city String, c_state_prov String, c_ctry String, "
                    + "c_p1_ctry String, c_p1_area String, c_p1_local String, c_p1_ext String, "
                    + "c_p2_ctry String, c_p2_area String, c_p2_local String, c_p2_ext String, "
                    + "c_p3_ctry String, c_p3_area String, c_p3_local String, c_p3_ext String, "
                    + "c_prim_email String, c_alt_email String, c_lcl_tx_id String, c_nat_tx_id String";
    private static final String ACCOUNT_MSG =
            "am_op String, a_id Nullable(Int64), a_ca_id Nullable(Int64), a_c_id Nullable(Int64), a_b_id Nullable(Int64), "
                    + "a_nick String, a_dt_id Nullable(Int32), a_status String";
    private static final String TRADE_MSG = msg("tm", 15);
    private static final String CASH_MSG = msg("ctm", 5);
    private static final String HOLDING_MSG = msg("hhm", 5);
    private static final String WATCH_MSG = msg("whm", 5);
    private static final String MARKET_MSG = msg("dmm", 7);
    private static final String AUDIT = "dataset String, batch_id String, date String, attribute String, value String, dvalue String";

    static final class Target {
        final String table;
        final String ddl;
        final char delimiter;
        final boolean line;
        final boolean skipHeader;
        final int batchPrefix;

        private Target(String table, String ddl, char delimiter, boolean line, boolean skipHeader, int batchPrefix) {
            this.table = table;
            this.ddl = ddl;
            this.delimiter = delimiter;
            this.line = line;
            this.skipHeader = skipHeader;
            this.batchPrefix = batchPrefix;
        }

        static Target pipe(String table, String ddl) {
            return new Target(table, ddl, '|', false, false, 0);
        }

        static Target csv(String table, String ddl, char delimiter, boolean skipHeader, int batchPrefix) {
            return new Target(table, ddl, delimiter, false, skipHeader, batchPrefix);
        }

        static Target line(String table, String ddl) {
            return new Target(table, ddl, '\0', true, false, 0);
        }
    }

    private static void startProgress() {
        if (progressStarted) {
            return;
        }
        synchronized (DDL) {
            if (progressStarted) {
                return;
            }
            progressStarted = true;
            progressAt = System.currentTimeMillis();
            progressBytes = bytes.get();
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        while (true) {
                            Thread.sleep(5000);
                            logProgress();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }, "digen-clickhouse-progress");
            t.setDaemon(true);
            t.start();
            Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
                @Override
                public void run() {
                    logProgress();
                }
            }, "digen-clickhouse-final"));
        }
    }

    /**
     * PDGF reuses the same ByteBuffer from another thread (encode flips it
     * while a sorted writer is still reading). Copy through a duplicate, whose
     * position and limit stay put, then consume the original if it is still valid.
     */
    static byte[] take(ByteBuffer src) {
        ByteBuffer view;
        try {
            view = src.duplicate();
        } catch (IllegalArgumentException e) {
            return new byte[0];
        }
        int n = view.remaining();
        if (n < 0) {
            n = 0;
        }
        byte[] incoming = new byte[n];
        if (n > 0) {
            if (view.hasArray()) {
                System.arraycopy(view.array(), view.arrayOffset() + view.position(), incoming, 0, n);
            } else {
                view.get(incoming);
            }
        }
        try {
            int pos = src.position();
            int lim = src.limit();
            if (n > 0 && pos <= lim) {
                int adv = Math.min(n, lim - pos);
                if (adv > 0) {
                    src.position(pos + adv);
                }
            }
        } catch (IllegalArgumentException ignored) {
            try {
                int p = src.position();
                int l = src.limit();
                if (p < l) {
                    src.position(l);
                }
            } catch (IllegalArgumentException ignored2) {
            }
        }
        return incoming;
    }

    static void logProgress() {
        long b = bytes.get();
        long now = System.currentTimeMillis();
        long elapsed;
        long delta;
        synchronized (DDL) {
            elapsed = Math.max(1, now - progressAt);
            delta = b - progressBytes;
            progressAt = now;
            progressBytes = b;
        }
        double mibPerS = (delta / 1048576.0) / (elapsed / 1000.0);
        System.out.println(String.format(
                "digen clickhouse %.2f GiB  %d rows  %.0f MiB/s  tables=%d",
                b / 1073741824.0, rows.get(), mibPerS, tables.get()));
    }

    static final class RowChannel implements GatheringByteChannel {
        private final ClickHouseChannelProvider owner;
        private final String insertSql;
        private final boolean skipHeader;
        private final int batchPrefix;
        private final ByteArrayOutputStream batch = new ByteArrayOutputStream(1024 * 1024);
        private final List<Future<Void>> pending = new ArrayList<Future<Void>>();
        private byte[] tail = new byte[0];
        private int pendingRows;
        private boolean open = true;
        private boolean headerPending;

        RowChannel(ClickHouseChannelProvider owner, String insertSql, boolean skipHeader, int batchPrefix) {
            this.owner = owner;
            this.insertSql = insertSql;
            this.skipHeader = skipHeader;
            this.headerPending = skipHeader;
            this.batchPrefix = batchPrefix;
        }

        @Override
        public int write(ByteBuffer src) throws IOException {
            byte[] incoming = take(src);
            accept(incoming);
            return incoming.length;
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
            if (tail.length > 0) {
                emit(tail, 0, tail.length);
                tail = new byte[0];
            }
            flush();
            owner.finishInserts(pending);
        }

        private void accept(byte[] incoming) throws IOException {
            if (!open) {
                throw new IOException("closed");
            }
            byte[] data;
            if (tail.length == 0) {
                data = incoming;
            } else {
                data = Arrays.copyOf(tail, tail.length + incoming.length);
                System.arraycopy(incoming, 0, data, tail.length, incoming.length);
                tail = new byte[0];
            }
            int start = 0;
            for (int i = 0; i < data.length; i++) {
                if (data[i] == '\n') {
                    int end = i;
                    if (end > start && data[end - 1] == '\r') {
                        end--;
                    }
                    emit(data, start, end - start);
                    start = i + 1;
                    if (batch.size() >= FLUSH_BYTES) {
                        flush();
                    }
                }
            }
            if (start < data.length) {
                tail = Arrays.copyOfRange(data, start, data.length);
            }
        }

        private void emit(byte[] data, int off, int len) {
            if (headerPending) {
                headerPending = false;
                return;
            }
            if (batchPrefix > 0) {
                byte[] prefix = (batchPrefix + ",").getBytes();
                batch.write(prefix, 0, prefix.length);
            }
            batch.write(data, off, len);
            batch.write('\n');
            pendingRows++;
        }

        private void flush() throws IOException {
            if (batch.size() == 0) {
                return;
            }
            byte[] body = batch.toByteArray();
            int n = pendingRows;
            batch.reset();
            pendingRows = 0;
            owner.submitInsert(pending, insertSql, body);
            addRows(n, body.length);
        }
    }

    /**
     * Several HTTP inserts in flight. One connection at a time kept the generator
     * waiting on every 8 MiB block.
     */
    static final class Inserts {
        private static final int WORKERS = 8;
        private static final Runnable STOP = new Runnable() {
            @Override
            public void run() {
            }
        };
        private final BlockingQueue<Runnable> jobs = new ArrayBlockingQueue<Runnable>(2);
        private final Thread[] workers = new Thread[WORKERS];

        Inserts() {
            for (int i = 0; i < WORKERS; i++) {
                workers[i] = new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            while (true) {
                                Runnable job = jobs.take();
                                if (job == STOP) {
                                    return;
                                }
                                job.run();
                            }
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }, "digen-clickhouse-insert");
                workers[i].setDaemon(true);
                workers[i].start();
            }
        }

        Future<Void> submit(final ClickHouseChannelProvider owner, final String sql, final byte[] body) throws IOException {
            final FutureTask<Void> task = new FutureTask<Void>(new Callable<Void>() {
                @Override
                public Void call() throws IOException {
                    owner.exec(sql, body);
                    return null;
                }
            });
            try {
                jobs.put(task);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("insert interrupted", e);
            }
            return task;
        }

        static void join(Future<Void> future) throws IOException {
            try {
                future.get();
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (cause instanceof IOException) {
                    throw (IOException) cause;
                }
                throw new IOException(cause == null ? e : cause);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("insert interrupted", e);
            }
        }
    }
}
