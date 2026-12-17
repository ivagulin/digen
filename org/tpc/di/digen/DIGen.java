package org.tpc.di.digen;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.cli.BasicParser;
import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.HelpFormatter;
import org.apache.commons.cli.OptionBuilder;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;

public class DIGen {
    static final String VERSION = "1.1.0";
    static final String PDGF_SCHEMA_FILE = "tpc-di-schema.xml";
    static final String PDGF_GENERATION_FILE = "tpc-di-generation.xml";
    static final String PDGF_CONFIG_DIR = "config";
    static final String PDGF_HOME = Configuration.getString("PDGF_HOME");
    static final String PDGF_OUTDIR = "output";
    static final String REPORT_FILE = "digen_report.txt";
    static final int DEFAULT_SF = 5;
    static final int SF_UNIT = 1000;
    private boolean DEBUG = false;
    private List<String> pdgfArgs;
    private DIGenReport report;
    private String clickhouseUrl;
    private String clickhouseDatabase;
    private String outputDirForTables = "";

    public DIGen() {
        String reportfile = String.valueOf(PDGF_HOME) + File.separator + PDGF_OUTDIR + File.separator + REPORT_FILE;
        this.report = new DIGenReport(reportfile);
        this.report.setDigen_version(VERSION);
        this.report.setStartTS();
    }

    @SuppressWarnings("static-access")
    public void parseCommandLineOptions(String[] args) {
        StringBuffer command = new StringBuffer();
        for (int i = 0; i < args.length; i++) {
            command.append(args[i]).append(" ");
        }
        this.report.setCommand(command.toString());
        BasicParser parser = new BasicParser();
        Options options = new Options();
        options.addOption("h", false, "print this message");
        options.addOption("v", false, "print DIGen version");
        OptionBuilder.withArgName("sf");
        OptionBuilder.withDescription("Scale factor.  Default value is 5. (range: 3 -  2147483647");
        OptionBuilder.hasArgs();
        options.addOption(OptionBuilder.create("sf"));
        OptionBuilder.withArgName("directory");
        OptionBuilder.withDescription("Specify output directory.  Default is output. With -ch this directory is not filled with data files; it only names the tables and holds digen_report.txt.");
        OptionBuilder.hasArg();
        options.addOption(OptionBuilder.create("o"));
        OptionBuilder.withArgName("JVM options");
        OptionBuilder.withDescription("JVM options such as -Xmx belong on the java command that starts DIGen. -jvm exits with that reminder.");
        OptionBuilder.hasArg();
        options.addOption(OptionBuilder.create("jvm"));
        OptionBuilder.withArgName("url");
        OptionBuilder.withDescription("Insert each generated output directly into ClickHouse over HTTP. Example: -ch http://127.0.0.1:8123. No data files are written.");
        OptionBuilder.hasArg();
        options.addOption(OptionBuilder.create("ch"));
        OptionBuilder.withArgName("name");
        OptionBuilder.withDescription("ClickHouse database for -ch. Required with -ch. Each output is loaded into the staging table with its real columns (trade, daily_market, ...). Fails if that table already exists.");
        OptionBuilder.hasArg();
        options.addOption(OptionBuilder.create("database"));
        try {
            CommandLine cmdline = parser.parse(options, args);
            if (cmdline.hasOption("h")) {
                System.out.println("DIGen Version: 1.1.0");
                HelpFormatter formatter = new HelpFormatter();
                formatter.printHelp("java -jar target/pdgf.jar [options]", options);
                System.exit(255);
            } else if (cmdline.hasOption("v")) {
                System.out.println("DIGen Version: 1.1.0");
                System.exit(255);
            }
            if (cmdline.hasOption("d")) {
                this.DEBUG = true;
            }
            if (cmdline.hasOption("ch")) {
                this.clickhouseUrl = cmdline.getOptionValue("ch");
                if (!cmdline.hasOption("database")) {
                    System.err.println("-database is required with -ch. DIGen failed.");
                    System.exit(-1);
                }
                this.clickhouseDatabase = cmdline.getOptionValue("database");
                try {
                    ClickHouseChannelProvider.prepare(this.clickhouseUrl, this.clickhouseDatabase);
                } catch (IOException e) {
                    System.err.println("ClickHouse " + this.clickhouseUrl + " database " + this.clickhouseDatabase + ": " + e.getMessage());
                    System.exit(-1);
                }
                System.out.println("DIGen writing directly to ClickHouse " + this.clickhouseUrl + " database " + this.clickhouseDatabase);
            }
            if (cmdline.hasOption("jvm")) {
                System.err.println("Pass JVM options to the java command that starts DIGen.");
                System.err.println("Example: java -Xmx32g --add-opens=java.base/java.net=ALL-UNNAMED --add-opens=java.base/java.lang=ALL-UNNAMED -jar target/pdgf.jar ...");
                System.exit(-1);
            }
            if (this.pdgfArgs == null) {
                this.pdgfArgs = new ArrayList<String>();
            }
            this.pdgfArgs.add("-closeWhenDone");
            this.pdgfArgs.add("-start");
            this.pdgfArgs.add("-sf");
            if (cmdline.hasOption("sf")) {
                String sf = cmdline.getOptionValue("sf");
                if (Integer.parseInt(sf) >= 3) {
                    this.pdgfArgs.add(Integer.toString(Integer.parseInt(sf) * 1000));
                    this.report.setScaleFactor(sf);
                } else {
                    System.err.println("Incorect Scale factor:" + sf + " Value must be in range: 3 - 2147483647");
                    System.exit(-1);
                }
            } else {
                this.pdgfArgs.add(Integer.toString(5000));
                this.report.setScaleFactor(Integer.toString(5));
            }
            if (cmdline.hasOption("o")) {
                String outputdir = cmdline.getOptionValue("o");
                File outdir = new File(outputdir);
                if (outdir.exists()) {
                    if (!outdir.isDirectory()) {
                        System.err.println(String.valueOf(outputdir) + " is not a directory. DIGen failed.");
                        System.exit(-1);
                    } else if (!outdir.canWrite()) {
                        System.err.println(String.valueOf(outputdir) + " is not writable. DIGen failed.");
                        System.exit(-1);
                    }
                } else if (!outdir.mkdirs()) {
                    System.err.println("Unable to create " + outputdir + ". DIGen failed.");
                    System.exit(-1);
                }
                this.pdgfArgs.add("-o");
                this.pdgfArgs.add("'" + outdir.getAbsolutePath() + File.separator + "'");
                this.outputDirForTables = outdir.getAbsolutePath();
                System.out.println(outdir.getAbsolutePath());
                String reportfile = String.valueOf(outdir.getAbsolutePath()) + File.separator + REPORT_FILE;
                this.report.setFilename(reportfile);
            }
            if (this.DEBUG) {
                System.out.println(this.pdgfArgs);
            }
        } catch (ParseException e) {
            HelpFormatter formatter = new HelpFormatter();
            formatter.printHelp("DIGen", options);
            System.exit(255);
        }
    }

    public void executePDGF() {
        File home = new File(PDGF_HOME).getAbsoluteFile();
        System.setProperty("pdgf.log.folder", new File(home, "logs").getAbsolutePath());
        if (this.clickhouseUrl != null) {
            System.setProperty("digen.ch.outdir", this.outputDirForTables);
            System.setProperty("digen.ch.database", this.clickhouseDatabase);
            System.setProperty("digen.ch.url", this.clickhouseUrl);
            System.setProperty("FileChannelProvider", "org.tpc.di.digen.ClickHouseChannelProvider");
        }
        final PrintStream original = System.out;
        PrintStream tee = new PrintStream(new ReportOutput(original, this.report), true);
        System.setOut(tee);
        final DIGenReport report = this.report;
        Thread hook = new Thread() {
            @Override
            public void run() {
                DIGen.this.finish(original, report, false);
            }
        };
        Runtime.getRuntime().addShutdownHook(hook);
        try {
            String[] args = this.pdgfArgs.toArray(new String[this.pdgfArgs.size()]);
            PdGfLaunch.launch(home, args);
            Runtime.getRuntime().removeShutdownHook(hook);
            finish(original, report, true);
        } catch (Throwable e) {
            System.setOut(original);
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException ignored) {
                return;
            }
            e.printStackTrace();
        }
    }

    private boolean finished;

    private void finish(PrintStream original, DIGenReport report, boolean exit) {
        synchronized (this) {
            if (this.finished) {
                return;
            }
            this.finished = true;
        }
        System.setOut(original);
        Integer code = PdGfLaunch.exitCode();
        int rc = code == null ? 1 : code.intValue();
        if (rc == 0) {
            System.out.println("DIGen completed successfully.");
            report.writeReport();
        } else {
            System.out.println("DIGen failed with non-zero return code from PDGF.");
        }
        if (exit) {
            System.exit(rc);
        }
    }

    /** Forwards stdout and keeps the lines the report file records. */
    private static final class ReportOutput extends OutputStream {
        private final OutputStream out;
        private final DIGenReport report;
        private final ByteArrayOutputStream line = new ByteArrayOutputStream();

        ReportOutput(OutputStream out, DIGenReport report) {
            this.out = out;
            this.report = report;
        }

        @Override
        public void write(int b) throws IOException {
            this.out.write(b);
            accept(b);
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            this.out.write(b, off, len);
            for (int i = 0; i < len; i++) {
                accept(b[off + i] & 0xff);
            }
        }

        private void accept(int b) {
            if (b == '\r') {
                return;
            }
            if (b == '\n') {
                String text = new String(this.line.toByteArray(), StandardCharsets.UTF_8);
                this.line.reset();
                if (text.contains("PDGF v")) {
                    this.report.setPdgf_version(text.trim());
                } else if (text.contains(" TotalRecords ")) {
                    this.report.addRow_count(text);
                }
                return;
            }
            this.line.write(b);
        }
    }

    public static void main(String[] args) {
        DIGen digen = new DIGen();
        digen.parseCommandLineOptions(args);
        digen.executePDGF();
    }
}
