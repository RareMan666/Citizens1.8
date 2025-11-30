package net.citizensnpcs.api.command;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import net.citizensnpcs.api.util.Messaging;

public class Injector {
   private final Class<?>[] argClasses;
   private final Object[] args;

   public Injector(Object... args) {
      this.args = args;
      this.argClasses = new Class[args.length];

      for (int i = 0; i < args.length; i++) {
         this.argClasses[i] = args[i].getClass();
      }
   }

   public Object getInstance(Class<?> clazz) {
      try {
         Constructor<?> ctr = clazz.getConstructor(this.argClasses);
         ctr.setAccessible(true);
         return ctr.newInstance(this.args);
      } catch (NoSuchMethodException var5) {
         try {
            return clazz.newInstance();
         } catch (Exception var4) {
            Messaging.severe("Error initializing commands class " + clazz + ": ");
            var4.printStackTrace();
            return null;
         }
      } catch (InvocationTargetException var6) {
         Messaging.severe("Error initializing commands class " + clazz + ": ");
         var6.printStackTrace();
         return null;
      } catch (InstantiationException var7) {
         Messaging.severe("Error initializing commands class " + clazz + ": ");
         var7.printStackTrace();
         return null;
      } catch (IllegalAccessException var8) {
         Messaging.severe("Error initializing commands class " + clazz + ": ");
         var8.printStackTrace();
         return null;
      }
   }
}
