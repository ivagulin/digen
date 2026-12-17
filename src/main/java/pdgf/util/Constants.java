package pdgf.util;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.RoundingMode;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import pdgf.Controller;
import pdgf.common.PDGFProperties;
import pdgf.common.io.resources.ResourceManager;
import pdgf.util.concurrent.BoundedConcurrentLinkedQueue;
import pdgf.util.concurrent.RingBufferBlockingQueue;
import pdgf.util.concurrent.Sequence;
import pdgf.util.concurrent.WaitStrategy;

public class Constants {
   public static int UI_CONSOLE_MAX_LINE_LENGTH = PDGFProperties.getSystemProperty("UI_CONSOLE_MAX_LINE_LENGTH", 120);
   public static final double MIN_JAVA_VERSION = 1.7;
   public static final boolean EV = false;
   public static final boolean DEVELOPER = false;
   public static final boolean DEBUG;
   public static final int DEBUG_PRINT_PERIODIC_THREAD_DUMPS;
   public static final boolean DEBUG_TRACE_KEYS = false;
   public static final boolean DEBUG_OUTPUT_PRINT_LINEBUFFER_BEFORE_WRITE = false;
   public static boolean DEBUG_PRINT_ELEMENT_HASHES;
   public static final boolean VALIDATE_MODE;
   public static final boolean VALIDATE_MODE_VERBOSE;
   public static final boolean USE_FAST_DOUBLE_TO_STRING;
   public static final boolean USE_FAST_DATE_TO_STRING;
   public static final RoundingMode DEFAULT_ROUNDING_MODE;
   public static final boolean FvDtoValueFormater_CacheString = true;
   public static final boolean FvDtoValueFormater_LAZY_doFormat = true;
   public static final boolean FvDtoValueFormater_REUSE_STRINGBUFFER = false;
   public static final boolean OUTPUT_USE_BUCKET_SORT;
   public static final boolean OUTPUT_FILE_CALCMD5;
   public static final boolean OUTPUT_FILE_KEEP_OUTPUTDIR;
   public static final boolean OUTPUT_CACHEWRITES;
   public static final boolean OUTPUT_CACHEWRITES_NATIVEBUFFER;
   public static final boolean OUTPUT_FILE_SYSOUT;
   public static final boolean CONCURRENT_USE_THREAD_PRIORITES;
   public static final boolean CONCURRENT_WORKER_DEAMON = false;
   public static final boolean CONCURRENT_SCHEDULER_DEAMON = false;
   public static final boolean CONCURRENT_SCHEDULER_SIGNALR_DEAMON = true;
   public static final boolean CONCURRENT_MEATASCHEDULER_SIGNALR_DEAMON = false;
   public static final boolean CONCURRENT_OUTPUT_DEAMON = false;
   public static final boolean CONCURRENT_PRODUCER_DEAMON = false;
   public static final int CONCURRENT_WORKER_PRIORITY;
   public static final int CONCURRENT_SCHEDULER_SIGNALR_PRIORITY;
   public static final int CONCURRENT_MEATASCHEDULER_SIGNALR_PRIORITY;
   public static final int CONCURRENT_OUTPUT_PRIORITY;
   public static final int CONCURRENT_PRODUCER_PRIORITY;
   public static final int CONCURRENT_SCHED_QUEUE_SIZE_PER_WORKER;
   public static final int CONCURRENT_BUCKETSORT_BUCKETS_PER_WORKER;
   public static final int CONCURRENT_ORDERING_CACHE_SIZE_PER_WORKER;
   public static final boolean CONCURRENT_BENCHMARK_PRODUCER;
   public static final int CONCURRENT_SCHED_DEFAULT_WORKUNIT_SIZE;
   private static final Constants.BLOCKING_QUEUES_STRATEGY DEFAULT_BLOCKINGQUEUE;
   public static final boolean BENCHMARK_OUTPUT_DUMMY;
   public static final boolean BENCHMARK_OUTPUT_IO_DISABLED;
   public static final boolean BENCHMARK_OUTPUT_SORTINGCACHE_IO_DISABLED;
   public static final boolean BENCHMARK_GENERATORS_DISABLED = false;
   public static final boolean BENCHMARK_GENERATORS_PROFILE = false;
   public static final boolean BENCHMARK_SCHEDULER_THROUGPUT = false;
   public static final boolean SELF_MONITORING_ENABLED;
   public static final boolean SELF_MONITORING_HUMANREADABLE;
   public static final String SELF_MONITORING_Comment;
   public static final boolean GENERATION_STATISTICS_TO_FILE;
   public static final String GENERATION_STATISTICS_PROFILING_FILENAME = "GenerationStatistics";
   public static final String GENERATION_STATISTICS_TABLE_FILENAME = "TableGenerationStatistics";
   public static final boolean PARALLEL_PROJECT_CLONEING_ENABLED = false;
   public static final boolean ENABLE_LAST_VALUE_CACHE_FOR_ALL_REFERENCES;
   public static final boolean ENABLE_LAST_VALUE_CACHE = true;
   public static final double DEFAULT_FIELD_UPDATE_PERCENTAGE;
   public static final boolean ELEMENT_LAZY_RNG_INIT;
   public static final int DEFAULT_DISTRIBUTION_SAMPLING_RETRYS;
   public static final boolean MEMORY_CHECK_RESTART_PROMT_ENABLED;
   public static final long GENERATION_PROGRESS_UPDATE_INTERVALL;
   public static final int MAX_CACHABLE_FILE_SIZE;
   public static final String EULA_FILE = "LICENSE.txt";
   public static boolean IS_EULA_ACCEPTED;
   public static final String LOG4J_CFG_FILE;
   public static final String PDGF_LOG_FOLDER_PROPERTY_KEY = "pdgf.log.folder";
   public static final String PDGF_LOG_FILE_PROPERTY_KEY = "pdgf.log.file";
   public static final File PDGF_LOG_FOLDER;
   public static final String PDGF_LOG_FILE_NAME;
   public static final String CONFIG_FILE_DIR;
   public static final String[] CLASSLOADING_DEFAULT_RESOURCE_LOCATIONS;
   private static final String CLASSLOADING_DEFAULT_EXCLUDES;
   private static final String CLASSLOADING_CLASSFINDER_DEFAULT_INCLUDES;
   public static final String CLASSLOADING_EXCLUDE_FROM_PLUGINLOADER_REGEX;
   public static final String CLASSLOADING_CLASSFINDER_INCLUDE_REGEX;
   public static final boolean CLASSLOADING_DEBUG;
   public static final boolean CLASSLOADING_FEATURE_INCLUDE_FROM_CLASS_LOADER_URLS;
   public static final boolean CLASSLOADING_FEATURE_INCLUDE_FROM_JAVA_CLASS_PATH;
   public static final String[] CLASSLOADING_FILETYPES;
   public static final Locale DEFAULT_LOCALE;
   public static final TimeZone DEFAULT_TIMEZONE;
   public static final String DEFAULT_LINESEPARATOR_PLAIN;
   public static final String DEFAULT_LINESEPARATOR;
   public static final Charset DEFAULT_CHARSET;
   public static final String DATETIME_FORMAT_DEFAULT;
   public static final String DATE_FORMAT_DEFAULT;
   public static final String TIME_FORMAT_DEFAULT;
   public static final int DOUBLE_EVALUATION_PRECISION;
   public static final long ONE_DAY_IN_ms = 86400000L;
   public static final int DAYS_PER_CENTURY = 36525;
   public static final long ONE_CENTURY_IN_MS = 3155760000000L;
   public static final char PROPERTIES_IDENTIFIER = '$';
   public static final String XML_PLUGIN_SPLIT_CHAR = "_";
   public static final int DEFAULT_SPELL_SUGGESTION_COUNT = 3;
   public static final String ERROR = "ERROR! ";
   public static final String PROGRAMM_SHELL_NAME = "PDGF";
   public static final String PROGRAMM_NAME_SHORT = "PDGF";
   public static final String PROGRAMM_NAME = "Parallel Data Generation Framework";
   public static final String NON_JAR_DEVELOPER_VERSION = "PDGF 2.5 Dev - non Jar";
   public static final String C = "3BKWWZVWkFCcQ4UI8BqXEtcb0AnREtgGyQHfEdQLxw/MCtNX1luwb6NgpivLSMlErWGiZrh2sz7eXdxRrmKtbOEYmxbTCtMOmRuZQ5lDwA/DAMYGyhXTUJlR";
   public static final boolean JARPACKAGED;
   public static final String VERSION;
   public static final String FAKE_FIELD = "FAKEFIELD";
   public static final boolean PURGE_PARSERS_ON_INITIALIZE = false;
   public static final String L = "oGWtIN4c1w7UGMcPgkaYFcgX1Q7KA8sCj1aUGc0P11qWSMUY1AvSX51W2wLHD4J7hmjlCsIBzwrKBtkfknufHJE=";
   public static final String LD = "o2aubeA45iLhK6Z/un6gLfMx+iP5Neoir3u5Yews9CrzfrJ4p2+nKvMxvGWgaOUk4C7mJfszvmO8fqVhqGCpJOAjrk+rRa1OsFjbItcuo2GqJ/47/yGscb1ztXmze/h1jVObFtIMgV6WSJFOikSdVZwRyAqHfoNt4AntYK9npGqvb6N8un69d/on/yD9P+Ep93q2aOU75i7gJO8r4yqnY6AtzCjGLs0z21ihVK0uo0eMAdUXz0KYWoJDigfGAsQMgViaF88R2VSNSIAN0xHaA9kVygKPRIZZ1BbPCsIdkE2VSpdVi0OdHJFFh1/SEsoUzUCOTI9WmlSNAM8DwAbGCtUTnmaMAYRBjUafR4ROkF+XSYdCnVGZWpxFwUzJDNUM0UbERpxGnB/QHN8Z2RXKDI9GjgqHXpwRzBTLBcAM0hqXW9YdxQTFEZxdmVefXIJKgw7AAt8LhkSPAtse1lulZ6x1r2O8dPc=";
   public static final long T = 0L;
   public static final boolean HARD_CODED_SCHEMA = true;
   public static final boolean HARD_CODED_SCHEMA_BUILD;
   public static final boolean HARD_CODED_SCHEMA_SECURITY_FEATURE_SECURITYMANAGER = false;
   public static final boolean HARD_CODED_SCHEMA_SECURITY_FEATURE_TAMPERDETECTION = true;
   public static final boolean HARD_CODED_SCHEMA_SECURITY_FEATURE_CALLER_VERIFICATION = true;
   public static final boolean HARD_CODED_SCHEMA_TRACE_SEC_CALLER_VERIFICATION = false;
   public static final boolean HARD_CODED_SCHEMA_SECURITY_FEATURE_TIME_Server = true;
   public static final boolean HARD_CODED_SCHEMA_TRACE_SEC_SM = false;
   public static final boolean HARD_CODED_SCHEMA_FORCE_TERMINATION = false;

   private static final int selecetThreadPriority(int customPriority) {
      return CONCURRENT_USE_THREAD_PRIORITES ? customPriority : 5;
   }

   private static String makeClassfinderDefaultIncludes() {
      String jar = ResourceManager.findContainingJar(Constants.class);
      jar = jar != null && !jar.isEmpty() ? new File(jar).getName() : null;
      return (jar != null && !jar.isEmpty() ? jar + ";" : "") + "plugins;bin";
   }

   private static String listToExcludeRegex(String s) {
      return listToExcludeRegex(s.split(";"));
   }

   private static String listToExcludeRegex(String[] s) {
      StringBuilder sb = new StringBuilder();
      sb.append("^.*(");
      int i = 0;

      while (true) {
         sb.append("\\\\").append(s[i]).append("|").append("/").append(s[i]);
         if (i == s.length - 1) {
            sb.append(").*$");
            return sb.toString();
         }

         sb.append("|");
         i++;
      }
   }

   public static void main(String[] args) {
      System.out.println();
   }

   private static String getLineSeperatorsFromString(String systemProperty) {
      return systemProperty.replace("CR", "\r").replace("LF", "\n").replace("NEL", String.valueOf(133)).replace("LS", String.valueOf(Character.toChars(8232)));
   }

   private static String getStringForLineSeperators(String systemProperty) {
      return systemProperty.replace("\r", "CR").replace("\n", "LF").replace(String.valueOf(133), "NEL").replace(String.valueOf(Character.toChars(8232)), "LS");
   }

   public static String toStringDebug() {
      StringBuilder sb = new StringBuilder();
      sb.append("Constants{\n\t");
      Field[] fields = Constants.class.getDeclaredFields();
      int i = 0;

      while (true) {
         Field f = fields[i];
         if (Modifier.isStatic(f.getModifiers())) {
            sb.append(f.getName() + "=");

            try {
               Object value = f.get(null);
               sb.append(value == null ? "NULL" : value.toString());
            } catch (IllegalArgumentException var5) {
               var5.printStackTrace();
            } catch (IllegalAccessException var6) {
               var6.printStackTrace();
            }
         }

         if (i == fields.length - 1) {
            return sb.append("\n}").toString();
         }

         sb.append("\n\t");
         i++;
      }
   }

   public static List<PDGFProperties.Param> getAllParams() {
      List<PDGFProperties.Param> params = new ArrayList<>();
      Field[] fields = Constants.class.getDeclaredFields();

      for (int i = 0; i < fields.length; i++) {
         Field f = fields[i];
         if (Modifier.isStatic(f.getModifiers())) {
            try {
               Object value = f.get(null);
               String defaultValue = value == null ? "NULL" : value.toString();
               params.add(new PDGFProperties.Param(f.getName(), f.getType(), defaultValue, defaultValue));
            } catch (IllegalArgumentException var6) {
               var6.printStackTrace();
            } catch (IllegalAccessException var7) {
               var7.printStackTrace();
            }
         }
      }

      return params;
   }

   static {
      String t = System.getProperty("java.version");
      if (t != null) {
         int pos = t.indexOf(46, t.indexOf(46) + 1);
         t = t.substring(0, pos);

         try {
            double v = Double.parseDouble(t);
            if (v < 1.7) {
               System.out
                  .println(
                     "===================== WARNING ===================\nJava version "
                        + System.getProperty("java.version")
                        + ".detected\nMin required version: "
                        + 1.7
                        + "\n================================================="
                  );
            }
         } catch (NumberFormatException var4) {
         }
      }

      DEBUG = PDGFProperties.getSystemProperty("Debug", false);
      DEBUG_PRINT_PERIODIC_THREAD_DUMPS = PDGFProperties.getSystemProperty("DEBUG_PRINT_PERIODIC_THREAD_DUMPS", -1);
      DEBUG_PRINT_ELEMENT_HASHES = false;
      VALIDATE_MODE = PDGFProperties.getSystemProperty("VALIDATE_MODE", false);
      VALIDATE_MODE_VERBOSE = PDGFProperties.getSystemProperty("VALIDATE_MODE_VERBOSE", false);
      if (PDGFProperties.getSystemProperty("USE_FAST_DOUBLE_TO_STRING", false)) {
      }

      USE_FAST_DOUBLE_TO_STRING = false;
      if (PDGFProperties.getSystemProperty("USE_FAST_DATE_TO_STRING", false)) {
      }

      USE_FAST_DATE_TO_STRING = false;
      DEFAULT_ROUNDING_MODE = RoundingMode.valueOf(PDGFProperties.getSystemProperty("DEFAULT_ROUNDING_MODE", RoundingMode.HALF_EVEN.toString()));
      OUTPUT_USE_BUCKET_SORT = PDGFProperties.getSystemProperty("OUTPUT_USE_BUCKET_SORT", true);
      OUTPUT_FILE_CALCMD5 = PDGFProperties.getSystemProperty("OUTPUT_FILE_CALCMD5", false);
      OUTPUT_FILE_KEEP_OUTPUTDIR = PDGFProperties.getSystemProperty("OUTPUT_FILE_KEEP_OUTPUTDIR", false);
      OUTPUT_CACHEWRITES = PDGFProperties.getSystemProperty("OUTPUT_CACHEWRITES", false);
      OUTPUT_CACHEWRITES_NATIVEBUFFER = PDGFProperties.getSystemProperty("OUTPUT_CACHEWRITES_NATIVEBUFFER", false);
      OUTPUT_FILE_SYSOUT = PDGFProperties.getSystemProperty("OUTPUT_FILE_SYSOUT", false);
      CONCURRENT_USE_THREAD_PRIORITES = PDGFProperties.getSystemProperty("CONCURRENT_USE_THREAD_PRIORITES", false);
      CONCURRENT_WORKER_PRIORITY = selecetThreadPriority(5);
      CONCURRENT_SCHEDULER_SIGNALR_PRIORITY = selecetThreadPriority(10);
      CONCURRENT_MEATASCHEDULER_SIGNALR_PRIORITY = selecetThreadPriority(10);
      CONCURRENT_OUTPUT_PRIORITY = selecetThreadPriority(10);
      CONCURRENT_PRODUCER_PRIORITY = selecetThreadPriority(10);
      CONCURRENT_SCHED_QUEUE_SIZE_PER_WORKER = PDGFProperties.getSystemProperty("CONCURRENT_SCHED_QUEUE_SIZE_PER_WORKER", 100);
      CONCURRENT_BUCKETSORT_BUCKETS_PER_WORKER = PDGFProperties.getSystemProperty("CONCURRENT_BUCKETSORT_BUCKETS_PER_WORKER", 4);
      CONCURRENT_ORDERING_CACHE_SIZE_PER_WORKER = PDGFProperties.getSystemProperty("CONCURRENT_ORDERING_CACHE_SIZE_PER_WORKER", 16);
      CONCURRENT_BENCHMARK_PRODUCER = PDGFProperties.getSystemProperty("CONCURRENT_BENCHMARK_PRODUCER", false);
      CONCURRENT_SCHED_DEFAULT_WORKUNIT_SIZE = PDGFProperties.getSystemProperty("CONCURRENT_SCHED_DEFAULT_WORKUNIT_SIZE", 100);
      DEFAULT_BLOCKINGQUEUE = Constants.BLOCKING_QUEUES_STRATEGY.defaultQueue;
      BENCHMARK_OUTPUT_DUMMY = PDGFProperties.getSystemProperty("BENCHMARK_OUTPUT_DUMMY", false);
      BENCHMARK_OUTPUT_IO_DISABLED = PDGFProperties.getSystemProperty("BENCHMARK_OUTPUT_IO_DISABLED", false);
      BENCHMARK_OUTPUT_SORTINGCACHE_IO_DISABLED = PDGFProperties.getSystemProperty("BENCHMARK_OUTPUT_SORTINGCACHE_IO_DISABLED", false);
      SELF_MONITORING_ENABLED = PDGFProperties.getSystemProperty("SELF_MONITORING_ENABLED", DEBUG);
      SELF_MONITORING_HUMANREADABLE = PDGFProperties.getSystemProperty("SELF_MONITORING_HUMANREADABLE", false);
      SELF_MONITORING_Comment = PDGFProperties.getSystemProperty("SELF_MONITORING_Comment", "");
      GENERATION_STATISTICS_TO_FILE = PDGFProperties.getSystemProperty("GENERATION_STATISTICS_TO_FILE", false);
      ENABLE_LAST_VALUE_CACHE_FOR_ALL_REFERENCES = PDGFProperties.getSystemProperty("ENABLE_LAST_VALUE_CACHE_FOR_ALL_REFERENCES", false);
      DEFAULT_FIELD_UPDATE_PERCENTAGE = PDGFProperties.getSystemProperty("DEFAULT_FIELD_UPDATE_PERCENTAGE", 0.0);
      ELEMENT_LAZY_RNG_INIT = PDGFProperties.getSystemProperty("ELEMENT_LAZY_RNG_INIT", true);
      DEFAULT_DISTRIBUTION_SAMPLING_RETRYS = PDGFProperties.getSystemProperty("DEFAULT_DISTRIBUTION_SAMPLING_RETRYS", 300);
      MEMORY_CHECK_RESTART_PROMT_ENABLED = PDGFProperties.getSystemProperty("MEMORY_CHECK_RESTART_PROMT_ENABLED", true);
      GENERATION_PROGRESS_UPDATE_INTERVALL = PDGFProperties.getSystemProperty("GENERATION_PROGRESS_UPDATE_INTERVALL", 1000);
      MAX_CACHABLE_FILE_SIZE = PDGFProperties.getSystemProperty("MAX_CACHABLE_FILE_SIZE", 20971520);
      IS_EULA_ACCEPTED = PDGFProperties.getSystemProperty("IS_EULA_ACCEPTED", false, false);
      LOG4J_CFG_FILE = PDGFProperties.getSystemProperty("LOG4J_CFG_FILE", "Log4j.xml");
      PDGF_LOG_FOLDER = new File(PDGFProperties.getSystemProperty("pdgf.log.folder", "logs"));
      PDGF_LOG_FILE_NAME = PDGFProperties.getSystemProperty("pdgf.log.file", "pdgf.log");
      CONFIG_FILE_DIR = PDGFProperties.getSystemProperty("CONFIG_FILE_DIR", "config");
      CLASSLOADING_DEFAULT_RESOURCE_LOCATIONS = new String[]{"extlib", "plugins"};
      CLASSLOADING_DEFAULT_EXCLUDES = PDGFProperties.getSystemProperty(
         "CLASSLOADING_DEFAULT_EXCLUDES", ".svn;src;lib_unused;logs;output;documents;svntask-1.0.8"
      );
      CLASSLOADING_CLASSFINDER_DEFAULT_INCLUDES = PDGFProperties.getSystemProperty(
         "CLASSLOADING_CLASSFINDER_DEFAULT_INCLUDES", makeClassfinderDefaultIncludes()
      );
      CLASSLOADING_EXCLUDE_FROM_PLUGINLOADER_REGEX = listToExcludeRegex(
         PDGFProperties.getSystemProperty("CLASSLOADING_EXCLUDE_FROM_CLASSFINDER", CLASSLOADING_DEFAULT_EXCLUDES)
      );
      CLASSLOADING_CLASSFINDER_INCLUDE_REGEX = listToExcludeRegex(
         PDGFProperties.getSystemProperty("CLASSLOADING_CLASSFINDER_INCLUDE_REGEX", CLASSLOADING_CLASSFINDER_DEFAULT_INCLUDES)
      );
      CLASSLOADING_DEBUG = PDGFProperties.getSystemProperty("CLASSLOADING_DEBUG", false) || DEBUG;
      CLASSLOADING_FEATURE_INCLUDE_FROM_CLASS_LOADER_URLS = PDGFProperties.getSystemProperty("CLASSLOADING_FEATURE_INCLUDE_FROM_CLASS_LOADER_URLS", true);
      CLASSLOADING_FEATURE_INCLUDE_FROM_JAVA_CLASS_PATH = PDGFProperties.getSystemProperty("CLASSLOADING_FEATURE_INCLUDE_FROM_JAVA_CLASS_PATH", true);
      CLASSLOADING_FILETYPES = new String[]{".jar", ".class"};
      if (DEBUG || CLASSLOADING_DEBUG) {
         System.out.println("Default excludes from PluginLoader:" + listToExcludeRegex(CLASSLOADING_DEFAULT_EXCLUDES));
         System.out.println("\t as Regex:" + CLASSLOADING_EXCLUDE_FROM_PLUGINLOADER_REGEX);
         System.out.println("Default excludes from ClassFinder:" + listToExcludeRegex(CLASSLOADING_CLASSFINDER_DEFAULT_INCLUDES));
         System.out.println("\t as Regex:" + CLASSLOADING_CLASSFINDER_INCLUDE_REGEX);
      }

      DEFAULT_LOCALE = new Locale(PDGFProperties.getSystemProperty("DEFAULT_LOCALE", "US"));
      Locale.setDefault(DEFAULT_LOCALE);
      DEFAULT_TIMEZONE = TimeZone.getTimeZone(PDGFProperties.getSystemProperty("DEFAULT_TIMEZONE", "UTC"));
      TimeZone.setDefault(DEFAULT_TIMEZONE);
      DEFAULT_LINESEPARATOR_PLAIN = PDGFProperties.getSystemProperty("DEFAULT_LINESEPARATOR", getStringForLineSeperators(System.getProperty("line.separator")));
      DEFAULT_LINESEPARATOR = getLineSeperatorsFromString(DEFAULT_LINESEPARATOR_PLAIN);
      DEFAULT_CHARSET = Charset.forName(PDGFProperties.getSystemProperty("DEFAULT_CHARSET", "UTF-8"));
      DATETIME_FORMAT_DEFAULT = PDGFProperties.getSystemProperty("DATETIME_FORMAT_DEFAULT", "yyyy-MM-dd HH:mm:ss");
      DATE_FORMAT_DEFAULT = PDGFProperties.getSystemProperty("DATETIME_FORMAT_DEFAULT", "yyyy-MM-dd");
      TIME_FORMAT_DEFAULT = PDGFProperties.getSystemProperty("DATETIME_FORMAT_DEFAULT", "HH:mm:ss");
      DOUBLE_EVALUATION_PRECISION = PDGFProperties.getSystemProperty("DOUBLE_EVALUATION_PRECISION", 100000);
      JARPACKAGED = Controller.class.getPackage().getImplementationVersion() != null;
      VERSION = JARPACKAGED ? Controller.class.getPackage().getImplementationVersion() : "PDGF 2.5 Dev - non Jar";
      HARD_CODED_SCHEMA_BUILD = false;
   }

   public static enum APPENDABLE_CACHE_TYPE {
      CustomEncodingAppendableCache,
      StringBuilderEncodingAppendableCache;

      public static final boolean useIsAppendableCacheAware = false;

      public static Constants.APPENDABLE_CACHE_TYPE getDefault() {
         return CustomEncodingAppendableCache;
      }
   }

   public static enum BLOCKING_QUEUES_STRATEGY {
      ArrayBlockingQueue,
      LinkedBlockingQueue,
      BoundedConcurrentLinkedQueuePark,
      BoundedConcurrentLinkedQueueYield,
      RingBufferBlockingQueuePark,
      RingBufferBlockingQueueSleep,
      RingBufferBlockingQueueLock,
      RingBufferBlockingQueueYield;

      public static final boolean fair = false;
      public static Constants.BLOCKING_QUEUES_STRATEGY defaultQueue = getQueueForString(
         PDGFProperties.getSystemProperty("CONCURRENT_BLOCKINGQUEUE", ArrayBlockingQueue.name())
      );

      public static <T> BlockingQueue<T> getDefaultInstance(int size, Class<T> type) {
         switch (defaultQueue) {
            case ArrayBlockingQueue:
               return new ArrayBlockingQueue<>(size);
            case BoundedConcurrentLinkedQueuePark:
               return new BoundedConcurrentLinkedQueue<>(size, new WaitStrategy.ParkWaitStrategy());
            case BoundedConcurrentLinkedQueueYield:
               return new BoundedConcurrentLinkedQueue<>(size, new WaitStrategy.ParkWaitStrategy());
            case LinkedBlockingQueue:
               return new LinkedBlockingQueue<>(size);
            case RingBufferBlockingQueuePark:
               return new RingBufferBlockingQueue<>(size, WaitStrategy.ParkWaitStrategy.class, Sequence.AtomicLongSequence.class, null);
            case RingBufferBlockingQueueSleep:
               return new RingBufferBlockingQueue<>(size, WaitStrategy.SleepingWaitStrategy.class, Sequence.AtomicLongSequence.class, null);
            case RingBufferBlockingQueueLock:
               return new RingBufferBlockingQueue<>(size, WaitStrategy.LockingWaitStrategy.class, Sequence.AtomicLongSequence.class, null);
            case RingBufferBlockingQueueYield:
               return new RingBufferBlockingQueue<>(size, WaitStrategy.YieldingWaitStrategy.class, Sequence.AtomicLongSequence.class, null);
            default:
               throw new IllegalArgumentException("Developer exception. Not handled switch case: " + defaultQueue);
         }
      }

      private static Constants.BLOCKING_QUEUES_STRATEGY getQueueForString(String string) {
         Constants.BLOCKING_QUEUES_STRATEGY[] vals = values();

         try {
            int ordinal = Integer.parseInt(string);
            if (ordinal < vals.length) {
               return vals[ordinal];
            }
         } catch (NumberFormatException var6) {
         }

         for (Constants.BLOCKING_QUEUES_STRATEGY strat : vals) {
            if (strat.name().equals(string)) {
               return strat;
            }
         }

         throw new IllegalArgumentException("BLOCKING_QUEUES_STRATEGY '" + string + "' is unknown");
      }
   }
}
