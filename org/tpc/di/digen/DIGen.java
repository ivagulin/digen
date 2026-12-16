package org.tpc.di.digen;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.JarURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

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
    static final String PDGF_JAR = "pdgf.jar";
    static final String PDGF_OUTDIR = "output";
    static final String REPORT_FILE = "digen_report.txt";
    static final String PDGF_JVMOPTION = "-Xmx32g";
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
        OptionBuilder.withDescription("JVM options. E.g. -jvm \"-Xms1g -Xmx2g\"");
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
                formatter.printHelp("java -jar DIGen.jar [options]", options);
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
            String javabin = String.valueOf(System.getProperty("java.home")) + File.separator + "bin" + File.separator + "java";
            if (this.pdgfArgs == null) {
                this.pdgfArgs = new ArrayList<String>();
            }
            this.pdgfArgs.add(javabin);
            if (cmdline.hasOption("jvm")) {
                this.pdgfArgs.addAll(Arrays.asList(cmdline.getOptionValue("jvm").split(" ")));
            } else {
                this.pdgfArgs.add(PDGF_JVMOPTION);
            }
            // java -jar uses the application class loader, which is not a
            // URLClassLoader on Java 9+. PDGF casts it and adds plugin jars
            // through URLClassLoader.addURL.
            this.pdgfArgs.add("--add-opens=java.base/java.net=ALL-UNNAMED");
            this.pdgfArgs.add("--add-opens=java.base/java.lang=ALL-UNNAMED");
            this.pdgfArgs.add("-cp");
            this.pdgfArgs.add(digenClasspath());
            this.pdgfArgs.add("org.tpc.di.digen.PdGfLaunch");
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
            if (this.clickhouseUrl != null) {
                try {
                    installClickHouseProvider();
                } catch (IOException e) {
                    System.err.println("Unable to install ClickHouse output provider: " + e.getMessage());
                    System.exit(-1);
                }
                // JVM -D flags must precede -jar. Insert them after the java binary.
                this.pdgfArgs.add(1, "-Ddigen.ch.outdir=" + this.outputDirForTables);
                this.pdgfArgs.add(1, "-Ddigen.ch.database=" + this.clickhouseDatabase);
                this.pdgfArgs.add(1, "-Ddigen.ch.url=" + this.clickhouseUrl);
                this.pdgfArgs.add(1, "-DFileChannelProvider=org.tpc.di.digen.ClickHouseChannelProvider");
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

    /**
     * PDGF is launched with {@code -jar}, which ignores the DIGen classpath.
     * Drop the provider into {@code plugins/} so PDGF's classloader finds
     * {@code -DFileChannelProvider}.
     */
    private void installClickHouseProvider() throws IOException {
        File plugins = new File(PDGF_HOME, "plugins");
        if (!plugins.isDirectory() && !plugins.mkdirs()) {
            throw new IOException("cannot create " + plugins.getAbsolutePath());
        }
        File dest = new File(plugins, "digen-clickhouse.jar");
        URL src = ClickHouseChannelProvider.class.getResource("ClickHouseChannelProvider.class");
        if (src == null) {
            throw new IOException("ClickHouseChannelProvider.class is not on the classpath");
        }
        JarOutputStream out = new JarOutputStream(new FileOutputStream(dest));
        try {
            if ("jar".equals(src.getProtocol())) {
                JarURLConnection connection = (JarURLConnection) src.openConnection();
                JarFile jar = connection.getJarFile();
                Enumeration<JarEntry> entries = jar.entries();
                String prefix = "org/tpc/di/digen/ClickHouse";
                while (entries.hasMoreElements()) {
                    JarEntry entry = entries.nextElement();
                    if (!entry.getName().startsWith(prefix) || entry.isDirectory()) {
                        continue;
                    }
                    out.putNextEntry(new JarEntry(entry.getName()));
                    copy(jar.getInputStream(entry), out);
                    out.closeEntry();
                }
            } else {
                File dir = new File(src.toURI()).getParentFile();
                File[] classes = dir.listFiles();
                if (classes == null) {
                    throw new IOException("no classes in " + dir);
                }
                for (int i = 0; i < classes.length; i++) {
                    File classFile = classes[i];
                    if (!classFile.getName().startsWith("ClickHouse") || !classFile.getName().endsWith(".class")) {
                        continue;
                    }
                    String name = "org/tpc/di/digen/" + classFile.getName();
                    out.putNextEntry(new JarEntry(name));
                    copy(new java.io.FileInputStream(classFile), out);
                    out.closeEntry();
                }
            }
        } catch (java.net.URISyntaxException e) {
            throw new IOException(e);
        } finally {
            out.close();
        }
    }

    private static void copy(InputStream in, JarOutputStream out) throws IOException {
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) >= 0) {
                out.write(buf, 0, n);
            }
        } finally {
            in.close();
        }
    }

    /** Absolute path of the jar or directory that contains this class. */
    private static String digenClasspath() {
        try {
            URL url = DIGen.class.getProtectionDomain().getCodeSource().getLocation();
            return new File(url.toURI()).getAbsolutePath();
        } catch (Exception e) {
            return "DIGen.jar";
        }
    }

    public void executePDGF() {
        ProcessBuilder builder = new ProcessBuilder(this.pdgfArgs);
        try {
            builder.directory(new File(PDGF_HOME).getAbsoluteFile());
            final Process process = builder.start();
            new Thread() {
                @Override
                public void run() {
                    BufferedReader in_err = new BufferedReader(new InputStreamReader(process.getErrorStream()));
                    try {
                        String line;
                        while ((line = in_err.readLine()) != null) {
                            System.err.println(line);
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }.start();
            new Thread() {
                @Override
                public void run() {
                    BufferedReader in_std = new BufferedReader(new InputStreamReader(process.getInputStream()));
                    try {
                        String line;
                        while ((line = in_std.readLine()) != null) {
                            if (line.contains("PDGF v")) {
                                DIGen.this.report.setPdgf_version(line.trim());
                            } else if (line.contains(" TotalRecords ")) {
                                DIGen.this.report.addRow_count(line);
                            }
                            System.out.println(line);
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }.start();
            new Thread() {
                @Override
                public void run() {
                    OutputStreamWriter out_std = new OutputStreamWriter(process.getOutputStream());
                    try {
                        BufferedReader bf = new BufferedReader(new InputStreamReader(System.in));
                        String s = "";
                        while (true) {
                            s = bf.readLine();
                            out_std.write(String.valueOf(s) + "\r\n");
                            out_std.flush();
                        }
                    } catch (IOException e) {
                        if (e.getMessage() == null || !e.getMessage().toLowerCase().contains("closed")) {
                            e.printStackTrace();
                        }
                    }
                }
            }.start();
            int retcode = process.waitFor();
            if (retcode == 0) {
                System.out.println("DIGen completed successfully.");
                this.report.writeReport();
                System.exit(0);
            } else {
                System.out.println("DIGen failed with non-zero return code from PDGF.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        DIGen digen = new DIGen();
        digen.parseCommandLineOptions(args);
        digen.executePDGF();
    }
}
