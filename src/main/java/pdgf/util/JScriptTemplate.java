package pdgf.util;

import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import javax.script.SimpleBindings;

public class JScriptTemplate {
   private Object tempObj = null;
   private String source;
   private CompiledScript cscript;
   private ScriptEngine engine;
   private SimpleBindings bindings;

   public JScriptTemplate(String source) throws ScriptException {
      this.source = source;
      ScriptEngineManager factory = new ScriptEngineManager();
      this.engine = factory.getEngineByName("JavaScript");
      Compilable compilable = (Compilable)this.engine;
      this.cscript = compilable.compile(source);
      this.bindings = new SimpleBindings();
   }

   public void setVariable(String key, Object value) {
      this.bindings.put(key, value);
   }

   public String eval() {
      try {
         this.tempObj = this.cscript.eval(this.bindings);
      } catch (ScriptException var2) {
         var2.printStackTrace();
      }

      return this.tempObj == null ? "" : this.tempObj.toString();
   }
}
