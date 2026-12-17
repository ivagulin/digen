package pdgf.core.dataGenerator.scheduler;

import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Scheduler;
import pdgf.util.StaticHelper;

@Deprecated
public final class SchedulerFactory {
   private static final SchedulerFactory of = new SchedulerFactory();
   private static final String superClass = Scheduler.class.getName();

   private SchedulerFactory() {
   }

   public Scheduler getScheduler(Node node, Project p) throws XmlException, ConfigurationException {
      Scheduler sched = null;

      try {
         sched = this.getScheduler(XMLUtil.getXmlNodeNameAttr(node));
      } catch (ClassNotFoundException var5) {
         throw new XmlException(p.getNodeInfo() + var5.getMessage());
      }

      sched.setParent(p);
      sched.initStage1_parseConfig(node);
      return sched;
   }

   public Scheduler getScheduler(String className) throws ClassNotFoundException {
      if (className == null | className.isEmpty()) {
         throw new ClassNotFoundException(
            "" + StaticHelper.d("lXVTKR4Vk3VPy5UnmqlQ4X6MRncBCh/QjvRcE5jRwuUTxbmqTBfPMBldTVS0w33yO/hHBGaKGlYVI8Kiu0IMOA6iM9kxWw==") + ""
         );
      } else {
         ClassLoader classLoader = SchedulerFactory.class.getClassLoader();
         Class<?> aclass = null;

         try {
            aclass = classLoader.loadClass(className);
         } catch (ClassNotFoundException var10) {
            if (!className.contains("" + StaticHelper.d("zmAEL9GDiZbk") + "")) {
               return this.getScheduler(this.getClass().getPackage().getName() + '.' + className);
            }

            throw new ClassNotFoundException(
               "" + StaticHelper.d("D+EAMdaPhLUUDpp0A9wpxxpTAtOArbs=") + "" + className + "" + StaticHelper.d("XakV5GjuOWZkQQjjF0/0kMzOZSbf62c=") + ""
            );
         }

         boolean isSubClass = false;

         for (Class superclass = aclass.getSuperclass(); superclass != null; superclass = superclass.getSuperclass()) {
            if (superclass.getName().equals(superClass)) {
               isSubClass = true;
               break;
            }
         }

         if (!isSubClass) {
            throw new ClassNotFoundException(
               ""
                  + StaticHelper.d("+tDpy1B00x1DFn+HNnIt")
                  + ""
                  + aclass
                  + ""
                  + StaticHelper.d("lnr2ZGYNxATvF1orgccvsf4YtYOwtJsEdFtS7vg8i4Ih")
                  + ""
                  + superClass
            );
         } else {
            try {
               return (Scheduler)aclass.newInstance();
            } catch (InstantiationException var8) {
               throw new ClassNotFoundException(
                  ""
                     + StaticHelper.d("uRpWb8CblrAwvMWAbNC3")
                     + ""
                     + aclass
                     + ""
                     + StaticHelper.d("ElU8M8rn/uJ6NbYUoNE4YEU7JjdgNJUc1jeTN0QG1lKi49W+")
                     + ""
                     + var8.getMessage()
               );
            } catch (IllegalAccessException var9) {
               throw new ClassNotFoundException(
                  ""
                     + StaticHelper.d("ks0hdtXgoJT4yBEctb8Rgy4Zb+6jLQ==")
                     + ""
                     + aclass
                     + ""
                     + StaticHelper.d("l1TUA9L7nbbw0K8tSb/pbxcaSPHhtvw4anGWNXTSVv9Ks34Pzl8cx088yQ==")
                     + ""
                     + var9.getMessage()
               );
            }
         }
      }
   }

   public static SchedulerFactory instance2() {
      return of;
   }
}
