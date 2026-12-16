package org.tpc.di.digen;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.GatheringByteChannel;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Future;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

/**
 * Flattens {@code CustomerMgmt.xml} into {@code customer_xml} and
 * {@code account_xml} as the rows are generated.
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
        PipedInputStream pipeIn = new PipedInputStream(8 << 20);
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

    private void parse(PipedInputStream in) {
        ByteArrayOutputStream customers = new ByteArrayOutputStream(1 << 20);
        ByteArrayOutputStream accounts = new ByteArrayOutputStream(1 << 20);
        List<Future<Void>> pending = new ArrayList<Future<Void>>();
        int customerRows = 0;
        int accountRows = 0;
        try {
            XMLInputFactory factory = XMLInputFactory.newInstance();
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
            XMLStreamReader reader = factory.createXMLStreamReader(in);
            Deque<String> stack = new ArrayDeque<String>();
            StringBuilder text = new StringBuilder();
            Row row = new Row();
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT) {
                    String name = reader.getLocalName();
                    stack.addLast(name);
                    text.setLength(0);
                    if ("Action".equals(name)) {
                        row.actionType = attr(reader, "ActionType");
                        row.actionTs = attr(reader, "ActionTS");
                        row.sawCustomer = false;
                    } else if ("Customer".equals(name)) {
                        row.sawCustomer = true;
                        row.cId = attr(reader, "C_ID");
                        row.cTaxId = attr(reader, "C_TAX_ID");
                        row.cGndr = attr(reader, "C_GNDR");
                        row.cTier = attr(reader, "C_TIER");
                        row.cDob = attr(reader, "C_DOB");
                    } else if ("Account".equals(name)) {
                        row.caId = attr(reader, "CA_ID");
                        row.caTaxSt = attr(reader, "CA_TAX_ST");
                        row.caBId = "";
                        row.caName = "";
                    }
                } else if (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA) {
                    text.append(reader.getText());
                } else if (event == XMLStreamConstants.END_ELEMENT) {
                    String name = stack.removeLast();
                    String parent = stack.isEmpty() ? "" : stack.peekLast();
                    String value = text.toString();
                    text.setLength(0);
                    row.take(parent, name, value);
                    if ("Account".equals(name)) {
                        row.writeAccount(accounts);
                        accountRows++;
                        if (accounts.size() >= FLUSH_BYTES) {
                            flush(accountInsert, accounts, accountRows, pending);
                            accountRows = 0;
                        }
                    } else if ("Action".equals(name) && row.sawCustomer) {
                        row.writeCustomer(customers);
                        customerRows++;
                        if (customers.size() >= FLUSH_BYTES) {
                            flush(customerInsert, customers, customerRows, pending);
                            customerRows = 0;
                        }
                    }
                }
            }
            reader.close();
            flush(customerInsert, customers, customerRows, pending);
            flush(accountInsert, accounts, accountRows, pending);
        } catch (Exception e) {
            failure = e instanceof IOException ? (IOException) e : new IOException("customer xml parse failed", e);
        } finally {
            try {
                owner.finishInserts(pending);
            } catch (IOException e) {
                if (failure == null) {
                    failure = e;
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

    private static String attr(XMLStreamReader reader, String name) {
        String value = reader.getAttributeValue(null, name);
        return value == null ? "" : value;
    }

    private static final class Row {
        String actionType = "";
        String actionTs = "";
        boolean sawCustomer;
        String cId = "";
        String cTaxId = "";
        String cGndr = "";
        String cTier = "";
        String cDob = "";
        String lName = "";
        String fName = "";
        String mName = "";
        String ad1 = "";
        String ad2 = "";
        String zip = "";
        String city = "";
        String state = "";
        String ctry = "";
        String prim = "";
        String alt = "";
        String p1c = "";
        String p1a = "";
        String p1l = "";
        String p1e = "";
        String p2c = "";
        String p2a = "";
        String p2l = "";
        String p2e = "";
        String p3c = "";
        String p3a = "";
        String p3l = "";
        String p3e = "";
        String lcl = "";
        String nat = "";
        String caId = "";
        String caTaxSt = "";
        String caBId = "";
        String caName = "";
        byte[] scratch = new byte[256];

        void take(String parent, String name, String value) {
            if ("C_L_NAME".equals(name)) {
                lName = value;
            } else if ("C_F_NAME".equals(name)) {
                fName = value;
            } else if ("C_M_NAME".equals(name)) {
                mName = value;
            } else if ("C_ADLINE1".equals(name)) {
                ad1 = value;
            } else if ("C_ADLINE2".equals(name)) {
                ad2 = value;
            } else if ("C_ZIPCODE".equals(name)) {
                zip = value;
            } else if ("C_CITY".equals(name)) {
                city = value;
            } else if ("C_STATE_PROV".equals(name)) {
                state = value;
            } else if ("C_CTRY".equals(name) && "Address".equals(parent)) {
                ctry = value;
            } else if ("C_PRIM_EMAIL".equals(name)) {
                prim = value;
            } else if ("C_ALT_EMAIL".equals(name)) {
                alt = value;
            } else if ("C_LCL_TX_ID".equals(name)) {
                lcl = value;
            } else if ("C_NAT_TX_ID".equals(name)) {
                nat = value;
            } else if ("CA_B_ID".equals(name)) {
                caBId = value;
            } else if ("CA_NAME".equals(name)) {
                caName = value;
            } else if ("C_PHONE_1".equals(parent)) {
                phone(1, name, value);
            } else if ("C_PHONE_2".equals(parent)) {
                phone(2, name, value);
            } else if ("C_PHONE_3".equals(parent)) {
                phone(3, name, value);
            }
        }

        private void phone(int which, String name, String value) {
            if ("C_CTRY_CODE".equals(name)) {
                setPhone(which, 0, value);
            } else if ("C_AREA_CODE".equals(name)) {
                setPhone(which, 1, value);
            } else if ("C_LOCAL".equals(name)) {
                setPhone(which, 2, value);
            } else if ("C_EXT".equals(name)) {
                setPhone(which, 3, value);
            }
        }

        private void setPhone(int which, int part, String value) {
            if (which == 1) {
                if (part == 0) p1c = value;
                else if (part == 1) p1a = value;
                else if (part == 2) p1l = value;
                else p1e = value;
            } else if (which == 2) {
                if (part == 0) p2c = value;
                else if (part == 1) p2a = value;
                else if (part == 2) p2l = value;
                else p2e = value;
            } else {
                if (part == 0) p3c = value;
                else if (part == 1) p3a = value;
                else if (part == 2) p3l = value;
                else p3e = value;
            }
        }

        void writeCustomer(ByteArrayOutputStream out) {
            write(out, actionType, actionTs, cId, cTaxId, cGndr, cTier, cDob,
                    lName, fName, mName, ad1, ad2, zip, city, state, ctry, prim, alt,
                    p1c, p1a, p1l, p1e, p2c, p2a, p2l, p2e, p3c, p3a, p3l, p3e, lcl, nat);
        }

        void writeAccount(ByteArrayOutputStream out) {
            write(out, actionType, actionTs, cId, caId, caTaxSt, caBId, caName);
        }

        private void write(ByteArrayOutputStream out, String... fields) {
            int need = fields.length;
            for (int i = 0; i < fields.length; i++) {
                String value = fields[i];
                if (value != null) {
                    need += value.length();
                }
            }
            if (scratch.length < need) {
                scratch = new byte[need];
            }
            int p = 0;
            for (int i = 0; i < fields.length; i++) {
                if (i > 0) {
                    scratch[p++] = '|';
                }
                String value = fields[i] == null ? "" : fields[i];
                for (int c = 0; c < value.length(); c++) {
                    char ch = value.charAt(c);
                    scratch[p++] = (byte) (ch == '|' || ch == '\n' || ch == '\r' ? ' ' : ch);
                }
            }
            out.write(scratch, 0, p);
            out.write('\n');
        }
    }
}
