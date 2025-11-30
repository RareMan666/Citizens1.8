package net.citizensnpcs.api.util;

import java.io.InputStream;

public class ResourceTranslationProvider implements Translator.TranslationProvider {
   private final Class<?> clazz;
   private final String name;

   public ResourceTranslationProvider(String name, Class<?> clazz) {
      this.name = name;
      this.clazz = clazz;
   }

   @Override
   public InputStream createInputStream() {
      return this.clazz.getResourceAsStream('/' + this.name);
   }

   @Override
   public String getName() {
      return this.name;
   }
}
