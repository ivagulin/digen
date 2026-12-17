package pdgf.actions;

import java.text.ParseException;
import java.util.Map;
import java.util.Map.Entry;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.util.StaticHelper;

public class ListPropertiesAction extends Action {
   public ListPropertiesAction() {
      super(
         "listProperty",
         "lp",
         "<propertyName>",
         "displays content of specified <"
            + Project.CONFIG_FILE_SCHEMA
            + "> <"
            + Project.NODE_PARSER_property
            + " name=\"propertyName\"> nodes. If <propertyName> parameter is not specified, all avaliable properties are listet.",
         0,
         1,
         110
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException {
      if (tokens.length > 1) {
         StringBuilder sb = new StringBuilder();

         for (int i = 1; i < tokens.length; i++) {
            sb.append(tokens[i]);
         }

         tokens[1] = sb.toString();
      }

      Project p = Controller.getInstance().getProject();
      if (p != null && p.isSchemaConfigLoaded()) {
         Map<String, Double> props = p.getXMLProperties();
         if (tokens.length > 1) {
            if (props.containsKey(tokens[1])) {
               this.log.warn(tokens[1] + "=" + props.get(tokens[1]));
            } else {
               try {
                  this.log.warn(String.format(" result= %f\n", StaticHelper.parsePropertiesTerm(tokens[1], null, props)));
               } catch (ParseException var7) {
                  this.log.warn(var7.getMessage());
               }
            }
         } else {
            StringBuilder sb = new StringBuilder();

            for (Entry<String, Double> entry : props.entrySet()) {
               sb.append(entry.getKey()).append('=').append(String.format("%f", entry.getValue())).append('\n');
            }

            this.log.warn(sb.toString());
         }
      } else {
         throw new ActionRunPreconditionException(Project.CONFIG_FILE_SCHEMA + " configuration file must be loaded to be able to view the properties.");
      }
   }
}
