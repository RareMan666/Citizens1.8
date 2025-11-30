package net.citizensnpcs.api.trait;

import com.google.common.base.Preconditions;
import com.google.common.base.Supplier;

public final class TraitInfo {
   private boolean defaultTrait;
   private String name;
   private Supplier<? extends Trait> supplier;
   private final Class<? extends Trait> trait;
   private boolean triedAnnotation;

   private TraitInfo(Class<? extends Trait> trait) {
      this.trait = trait;
   }

   public TraitInfo asDefaultTrait() {
      this.defaultTrait = true;
      return this;
   }

   public Class<? extends Trait> getTraitClass() {
      return this.trait;
   }

   public String getTraitName() {
      if (this.name == null && !this.triedAnnotation) {
         TraitName anno = this.trait.getAnnotation(TraitName.class);
         if (anno != null) {
            this.name = anno.value();
         }

         this.triedAnnotation = true;
      }

      return this.name;
   }

   public boolean isDefaultTrait() {
      return this.defaultTrait;
   }

   public <T extends Trait> T tryCreateInstance() {
      if (this.supplier != null) {
         return (T)this.supplier.get();
      } else {
         try {
            return (T)this.trait.newInstance();
         } catch (Exception var2) {
            var2.printStackTrace();
            return null;
         }
      }
   }

   public TraitInfo withName(String name) {
      Preconditions.checkNotNull(name);
      this.name = name.toLowerCase();
      return this;
   }

   public TraitInfo withSupplier(Supplier<? extends Trait> supplier) {
      this.supplier = supplier;
      return this;
   }

   public static TraitInfo create(Class<? extends Trait> trait) {
      Preconditions.checkNotNull(trait);

      try {
         trait.getConstructor();
      } catch (NoSuchMethodException var2) {
         throw new IllegalArgumentException("Trait class must have a no-arguments constructor");
      }

      return new TraitInfo(trait);
   }
}
