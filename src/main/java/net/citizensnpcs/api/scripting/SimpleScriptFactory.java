package net.citizensnpcs.api.scripting;

import com.google.common.base.Throwables;
import javax.script.CompiledScript;
import javax.script.ScriptException;

public class SimpleScriptFactory implements ScriptFactory {
   private final ContextProvider[] providers;
   private final CompiledScript src;

   SimpleScriptFactory(CompiledScript src, ContextProvider... providers) {
      if (src == null) {
         throw new IllegalArgumentException("src cannot be null");
      } else {
         if (providers == null) {
            providers = new ContextProvider[0];
         }

         this.src = src;
         this.providers = providers;
      }
   }

   @Override
   public Script newInstance() {
      try {
         return new SimpleScript(this.src, this.providers);
      } catch (ScriptException var2) {
         Throwables.getRootCause(var2).printStackTrace();
         return null;
      }
   }
}
