package pdgf.util.xml;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.lang.reflect.Field;
import java.nio.channels.FileChannel;
import java.sql.Types;
import java.util.List;
import pdgf.Controller;
import pdgf.core.parser.AbstractParser;
import pdgf.generator.PackageLocator;
import pdgf.plugin.Generator;
import pdgf.util.Constants;

public class CreateDTD {
   static final int VERSION_v2 = 2;
   static final int VERSION_v3 = 3;
   static final int VERSION_DEFAULT = 2;

   public static void main(String[] args) throws IOException, NoSuchFieldException, SecurityException, InstantiationException, IllegalAccessException {
      CreateDTD.Version version = CreateDTD.Version.DEFAULT_VERSION;
      if (args.length > 0) {
         version = CreateDTD.Version.getVersion(Integer.parseInt(args[0]));
      }

      File srcFile = new File(Constants.CONFIG_FILE_DIR + File.separator + "structure" + File.separator + "pdgfSchemaBase.dtd");
      File destFile = new File(Constants.CONFIG_FILE_DIR + File.separator + "structure" + File.separator + "pdgfSchema.dtd");
      FileInputStream source = new FileInputStream(srcFile);
      FileOutputStream destination = new FileOutputStream(destFile);
      OutputStreamWriter outWriter = new OutputStreamWriter(destination);
      FileChannel sourceFileChannel = source.getChannel();
      FileChannel destinationFileChannel = destination.getChannel();

      try {
         long size = sourceFileChannel.size();
         sourceFileChannel.transferTo(0L, size, destinationFileChannel);
         StringBuilder sb = new StringBuilder();
         sb.append("\n<!-- ###AUTO GENERATED ###-->\n");
         System.out.println("Generating DTD schema for PDGF " + version + "\nOutput to file: " + destFile);
         switch (version) {
            case Version_v2:
               appendGeneratorNameAttributes(sb);
               break;
            case Version_v3:
               appendGeneratorNodes(sb);
               break;
            default:
               throw new IllegalArgumentException("Developer exception. Unhandled switch case '" + version + " for enum 'Version'.");
         }

         appendFieldTypeAttributes(sb);
         outWriter.write(sb.toString());
      } finally {
         outWriter.close();
         source.close();
      }

      System.out.println("Finished generating DTD");
   }

   private static void appendFieldTypeAttributes(StringBuilder sb) throws NoSuchFieldException, SecurityException {
      Field firstfield = Types.class.getField("VARCHAR");
      sb.append("<!ATTLIST field type (");
      sb.append(firstfield.getName()).append('|');

      for (Field f : Types.class.getFields()) {
         if (!f.getName().equals(firstfield.getName())) {
            sb.append(f.getName());
            sb.append('|');
         }
      }

      if (sb.charAt(sb.length() - 1) == '|') {
         sb.setLength(sb.length() - 1);
      }

      sb.append(") #REQUIRED  >\n");
   }

   protected static void appendGeneratorChilds(String name, Class c, StringBuilder sb) throws InstantiationException, IllegalAccessException {
      Generator g = (Generator)c.newInstance();
      List<AbstractParser> ap = g.getAttrParserList();
      List<AbstractParser> np = g.getNodeParserList();
      sb.append("\n<!-- ### Begin: Generator ").append(name).append(" ### -->\n");
      sb.append("<!ELEMENT ").append(name);
      if (np.isEmpty()) {
         sb.append(" EMPTY >\n");
      } else {
         sb.append(" (");

         for (AbstractParser parser : np) {
            sb.append(parser.getName());
            if (!parser.isRequired()) {
               sb.append('?');
            }

            sb.append(',');
         }

         if (sb.charAt(sb.length() - 1) == ',') {
            sb.setLength(sb.length() - 1);
         }

         sb.append(") >\n");
      }

      if (!ap.isEmpty()) {
         sb.append("<!ATTLIST ").append(name).append(" \n");

         for (AbstractParser parser : ap) {
            sb.append('\t').append(parser.getName()).append(" CDATA ");
            if (parser.isRequired()) {
               sb.append("#REQUIRED");
            } else {
               sb.append("#IMPLIED");
            }

            sb.append('\n');
         }

         sb.append(">\n");
      }

      for (AbstractParser parser : np) {
         appendParserChilds(parser, sb);
      }

      sb.append("<!-- ### END Generator: ").append(name).append(" ### -->\n");
   }

   protected static void appendParserChilds(AbstractParser p, StringBuilder sb) throws InstantiationException, IllegalAccessException {
      sb.append("<!ELEMENT ").append(p.getName()).append(" ANY >\n");
   }

   protected static void appendGeneratorNodes(StringBuilder sb) throws InstantiationException, IllegalAccessException {
      sb.append("<!ELEMENT field (");
      List<Class> genPlugins = Controller.getInstance().getPlugins(Generator.class);

      for (Class<?> plugin : genPlugins) {
         String name;
         if (plugin.getPackage() == PackageLocator.class.getPackage()) {
            name = plugin.getSimpleName();
         } else {
            name = plugin.getName();
         }

         if (!name.contains("$")) {
            sb.append("gen:");
            sb.append(name).append('?');
            sb.append(',');
         }
      }

      if (sb.charAt(sb.length() - 1) == ',') {
         sb.setLength(sb.length() - 1);
      }

      sb.append(") >\n");

      for (Class<?> plugin : genPlugins) {
         String namex;
         if (plugin.getPackage() == PackageLocator.class.getPackage()) {
            namex = plugin.getSimpleName();
         } else {
            namex = plugin.getName();
         }

         if (!namex.contains("$")) {
            appendGeneratorChilds("gen:" + namex, plugin, sb);
         }
      }
   }

   protected static void appendGeneratorNameAttributes(StringBuilder sb) {
      sb.append("<!ATTLIST generator name (");

      for (Class<?> plugin : Controller.getInstance().getPlugins(Generator.class)) {
         String name;
         if (plugin.getPackage() == PackageLocator.class.getPackage()) {
            name = plugin.getSimpleName();
         } else {
            name = plugin.getName();
         }

         if (!name.contains("$")) {
            sb.append(name);
            sb.append('|');
         }
      }

      if (sb.charAt(sb.length() - 1) == '|') {
         sb.setLength(sb.length() - 1);
      }

      sb.append(") #REQUIRED >\n");
   }

   static enum Version {
      Version_v2(2),
      Version_v3(3);

      public static CreateDTD.Version DEFAULT_VERSION = Version_v2;
      int version;

      private Version(int version) {
         this.version = version;
      }

      public int getVersioNumber() {
         return this.version;
      }

      public static CreateDTD.Version getVersion(int versionNumber) {
         if (versionNumber <= values()[0].version) {
            return values()[0];
         } else {
            if (versionNumber >= values()[values().length - 1].version) {
            }

            for (CreateDTD.Version v : values()) {
               if (v.version == versionNumber) {
                  return v;
               }
            }

            return null;
         }
      }

      @Override
      public String toString() {
         return this.name() + "=" + this.version;
      }
   }
}
