package pdgf.actions;

import pdgf.Controller;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.output.FileOutputSkeleton;

public class SetOutputPathAction extends Action {
   public SetOutputPathAction() {
      super(
         "output",
         "o",
         "<outputPath>",
         "String literals must be enclosed in ticks: 'foo'. If your path contains whitespace, enclose it in \"\". Example 1: -o \"'/home/foo bar/'\" to set path to: /home/foo bar/. You can access certain variables. Available: "
            + FileOutputSkeleton.TemplateVars.getAllVariableNames()
            + " Example 2: -o \"'/home/foo/Batch' + updateID + '/'\" to set path to: /home/foo/BatchX/ and X=updateID  ",
         1,
         1
      );
   }

   @Override
   public void execute(String[] tokens) throws ActionRunPreconditionException, Exception {
      this.checkParamQuantity(tokens);
      Project project = Controller.getInstance().getProject();
      String outpath = tokens[1];
      outpath = outpath.replace("'", "\"");
      outpath = outpath.replace("\\", "\\\\");
      project.setDefaultOutputPath(outpath);
      this.log.warn("Set default output path to:" + outpath);
   }
}
