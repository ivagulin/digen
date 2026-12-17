package pdgf.util.text;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.apache.log4j.BasicConfigurator;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import pdgf.common.io.IOUtil;
import pdgf.generator.MarkovChainGenerator;
import pdgf.util.cmdCommands.Command;
import pdgf.util.cmdCommands.CommandFactory;
import pdgf.util.cmdCommands.CommandPreconditionException;

public class MarkovChainBuilder {
   private static final CommandFactory cf = new CommandFactory(
      MarkovChainBuilder.ViewCommand.class,
      MarkovChainBuilder.GenerateCommand.class,
      MarkovChainBuilder.CreateBatchFolderCommand.class,
      MarkovChainBuilder.AppendCommand.class,
      MarkovChainBuilder.NewChainCommand.class,
      MarkovChainBuilder.CreateBatchFileCommand.class
   );

   private static final void initLog4j() {
      if (!Logger.getRootLogger().getAllAppenders().hasMoreElements()) {
         System.out.println("LOG4J cfg file missing. Fall back to BasicConfigurator. Do only console logging.");
         BasicConfigurator.configure();
         Logger.getRootLogger().setLevel(Level.INFO);
      }
   }

   public static void main(String[] args) throws Exception {
      new MarkovChainBuilder().exec(args);
   }

   private void exec(String[] args) throws Exception {
      if (args.length < 1) {
         cf.getHelpCommand().execute(this);
      } else {
         cf.exec(args, this);
      }
   }

   public void generate(String string, int samples, int maxLen) throws ClassNotFoundException, IOException {
      this.generate(MarkovChain.fromBytes(string), samples, maxLen);
   }

   public void generate(MarkovChain c, int samples, int maxLen) {
      Random r = new Random();

      for (int i = 0; i < samples; i++) {
         System.out.println(c.generate(maxLen, r));
      }
   }

   public void viewChainMetrics(String string) throws ClassNotFoundException, IOException {
      System.out.println("loading chain '" + string + "'");
      this.viewChainMetrics(MarkovChain.fromBytes(string));
   }

   public void viewChainMetrics(MarkovChain c) {
      System.out.println(c.toString());
   }

   public void makeAChain(String infile, int order, String outfile, int sampleLimit) throws ClassNotFoundException, IOException {
      System.out.println("Processing '" + infile + "' ... ");
      MarkovChain c = new MarkovChain(order);
      addFileLinesToChain(c, new File(infile), sampleLimit);
      System.out.println(" " + c + " Write result to:" + outfile);
      c.toBytes(outfile);
   }

   public void append(String infile, String outfile, int sampleLimit) throws ClassNotFoundException, IOException {
      MarkovChain c = MarkovChain.fromBytes(outfile);
      addFileLinesToChain(c, new File(infile), sampleLimit);
      c.toBytes(outfile);
   }

   public void makeChainsFile(String inFolder, final int order, final String outfile, final int sampleLimit) throws ClassNotFoundException, IOException {
      File folder = new File(inFolder);
      new StringBuilder();
      ExecutorService pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

      for (final File file : folder.listFiles()) {
         System.out.println("Processing file: " + file.getName());
         if (file.isFile()) {
            pool.execute(new Runnable() {
               @Override
               public void run() {
                  File outfileString = new File(new File(outfile), file.getName().substring(0, file.getName().lastIndexOf(".")) + ".bin");
                  outfileString.getParentFile().mkdirs();

                  try {
                     MarkovChainBuilder.this.makeAChain(file.getAbsolutePath(), order, outfileString.getAbsolutePath(), sampleLimit);
                  } catch (ClassNotFoundException var3) {
                     var3.printStackTrace();
                  } catch (IOException var4) {
                     var4.printStackTrace();
                  }
               }
            });
         }
      }

      pool.shutdown();

      try {
         pool.awaitTermination(30L, TimeUnit.DAYS);
      } catch (InterruptedException var12) {
         var12.printStackTrace();
      }
   }

   private void makeChainsFolder(String inFolder, int order, String outPutFolder, int sampleLimit) throws IOException {
      File folder = new File(inFolder);
      StringBuilder sb = new StringBuilder();

      for (File subfolder : folder.listFiles()) {
         System.out.println("Processing subfolder: " + subfolder);
         processFolder(subfolder, order, outPutFolder, sb, sampleLimit);
      }

      PrintWriter pw = new PrintWriter(IOUtil.newFile(new File(outPutFolder), "markovPDGFTemplates.xml"));
      pw.print(sb);
      pw.close();
      System.out.println(sb);
   }

   private static void processFolder(File folder, int order, String outPutFolder, StringBuilder sb, int sampleLimit) throws IOException {
      MarkovChain chain = new MarkovChain(2);
      File[] subs = folder.listFiles();

      for (File sub : subs) {
         System.out.println("Processing input file: " + sub);
         if (sub.isFile()) {
            addFileLinesToChain(chain, sub, sampleLimit);
         }
      }

      File outFile = IOUtil.newFile(new File(outPutFolder), folder.getName() + "_markov.bin");
      chain.toBytes(IOUtil.newFile(new File(outPutFolder), folder.getName() + "_markov.bin"));
      printMarkovGenerator(chain, outFile, sb, 1);
   }

   private static void addFileLinesToChain(MarkovChain chain, File sub, int sampleLimit) throws IOException {
      BufferedReader br = new BufferedReader(new FileReader(sub));
      String line = null;
      int lines = 0;

      while ((line = br.readLine()) != null && lines++ < sampleLimit) {
         chain.addSample(line);
      }

      br.close();
   }

   private static void println(String xmlStart, StringBuilder sb, int tidx) {
      for (int i = 0; i < tidx; i++) {
         sb.append("  ");
      }

      sb.append(xmlStart).append("\n");
   }

   private static void printMarkovGenerator(MarkovChain chain, File file, StringBuilder c, int tidx) {
      println(xmlNodeStart("gen_" + MarkovChainGenerator.class.getSimpleName()), c, tidx);
      println(xmlNodeSimple("min", "" + chain.getMinSampleLen()), c, tidx + 1);
      println(xmlNodeSimple("max", "" + chain.getMaxSampleLen()), c, tidx + 1);
      println(xmlNodeSimple("file", file.getAbsolutePath()), c, tidx + 1);
      println(xmlNodeEnd("gen_" + MarkovChainGenerator.class.getSimpleName()), c, tidx);
   }

   private static String xmlNodeSimple(String nodeName, String nodeTextContent) {
      return xmlNodeStart(nodeName) + nodeTextContent + xmlNodeEnd(nodeName);
   }

   private static String xmlNodeStart(String string) {
      return "<" + string + ">";
   }

   private static String xmlNodeEnd(String string) {
      return "</" + string + ">";
   }

   static {
      initLog4j();
   }

   public static class AppendCommand extends Command<MarkovChainBuilder> {
      public AppendCommand() {
         super("append", "ap", "add a file line wise to an existing markov chain", "<markovChain.bin file> <input file>  <(optional)sampleLimit>", 2, 3);
      }

      protected void execute(MarkovChainBuilder invoker, String[] tokens) throws CommandPreconditionException, Exception {
         int sampleLimit = Integer.MAX_VALUE;
         if (tokens.length > 3) {
            sampleLimit = this.tokenAsInteger(3, tokens);
         }

         invoker.append(tokens[1], tokens[2], sampleLimit);
      }
   }

   public static class CreateBatchFileCommand extends Command<MarkovChainBuilder> {
      public CreateBatchFileCommand() {
         super(
            "appendBatchFiles",
            "ab",
            "make markov chain from samples. Takes a <baseDir> and for every <file> in it, a markov chain will be generated (one line == one sample)",
            "<markovOrder> <indir> <outdir> <(optional)sampleLimit>",
            3,
            4
         );
      }

      protected void execute(MarkovChainBuilder invoker, String[] tokens) throws CommandPreconditionException, Exception {
         int sampleLimit = Integer.MAX_VALUE;
         if (tokens.length > 4) {
            sampleLimit = this.tokenAsInteger(4, tokens);
         }

         invoker.makeChainsFile(tokens[2], this.tokenAsInteger(1, tokens), tokens[3], sampleLimit);
      }
   }

   public static class CreateBatchFolderCommand extends Command<MarkovChainBuilder> {
      public CreateBatchFolderCommand() {
         super(
            "appendBatchFolders",
            "abf",
            "make markov chain from samples. Takes a <baseDir> and for every <subdir> in it, all containing text files will be integrated into the same markov chain",
            "<markovOrder> <indir> <outdir> <(optional)sampleLimit>",
            3,
            4
         );
      }

      protected void execute(MarkovChainBuilder invoker, String[] tokens) throws CommandPreconditionException, Exception {
         int sampleLimit = Integer.MAX_VALUE;
         if (tokens.length > 4) {
            sampleLimit = this.tokenAsInteger(4, tokens);
         }

         invoker.makeChainsFolder(tokens[2], this.tokenAsInteger(1, tokens), tokens[3], sampleLimit);
      }
   }

   public static class GenerateCommand extends Command<MarkovChainBuilder> {
      public GenerateCommand() {
         super("generate", "g", "generate markov samples", "<markovChain.bin file> <samples> <sample max len>", 3, 3);
      }

      protected void execute(MarkovChainBuilder invoker, String[] tokens) throws CommandPreconditionException, Exception {
         int samples = this.tokenAsInteger(2, tokens);
         int maxLen = this.tokenAsInteger(3, tokens);
         invoker.generate(tokens[1], samples, maxLen);
      }
   }

   public static class NewChainCommand extends Command<MarkovChainBuilder> {
      public NewChainCommand() {
         super(
            "new",
            "n",
            "Create a new markov chain and add a file line wise",
            "<markov order> <input file>  <markovChain.bin file> <(optional)sampleLimit>",
            3,
            4
         );
      }

      protected void execute(MarkovChainBuilder invoker, String[] tokens) throws CommandPreconditionException, Exception {
         int sampleLimit = Integer.MAX_VALUE;
         if (tokens.length > 4) {
            sampleLimit = this.tokenAsInteger(4, tokens);
         }

         invoker.makeAChain(tokens[2], this.tokenAsInteger(1, tokens), tokens[3], sampleLimit);
      }
   }

   public static class ViewCommand extends Command<MarkovChainBuilder> {
      public ViewCommand() {
         super("view", "v", "view metrics of a markov chain", "<markovChain.bin file>", 1, 1);
      }

      protected void execute(MarkovChainBuilder invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.viewChainMetrics(tokens[1]);
      }
   }
}
