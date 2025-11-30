package net.citizensnpcs.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.util.NMS;

@TraitName("gravity")
public class Gravity extends Trait implements Toggleable {
   @Persist
   private boolean enabled;

   public Gravity() {
      super("gravity");
   }

   public void gravitate(boolean gravitate) {
      this.enabled = gravitate;
   }

   public boolean hasGravity() {
      return !this.enabled;
   }

   @Override
   public void run() {
      if (this.npc.isSpawned()) {
         NMS.setNoGravity(this.npc.getEntity(), this.enabled);
      }
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   @Override
   public boolean toggle() {
      return this.enabled = !this.enabled;
   }
}
