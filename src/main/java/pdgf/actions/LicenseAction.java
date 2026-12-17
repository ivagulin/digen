package pdgf.actions;

import java.io.InputStream;
import pdgf.Controller;
import pdgf.common.io.IOUtil;
import pdgf.common.io.resources.ResourceManager;
import pdgf.core.exceptions.ActionRunPreconditionException;

public final class LicenseAction extends Action {
   public LicenseAction() {
      super("license", null, "", "show the end user license agreement", 0, 0, 0);
   }

   @Override
   public final void execute(String[] tokens) throws ActionRunPreconditionException, Exception {
      showLicense(Controller.getInstance().getResourceManager());
   }

   public static final boolean showLicense(ResourceManager rm) {
      InputStream is = null;

      try {
         is = rm.getResource("LICENSE.txt");
         if (is != null) {
            System.out.println(IOUtil.toString(is));
            return true;
         }
      } catch (Exception var3) {
         var3.printStackTrace();
      }

      System.out.println("Missing license file: LICENSE.txt");
      return false;
   }
}
