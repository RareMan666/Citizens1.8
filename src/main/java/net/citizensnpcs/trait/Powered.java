package net.citizensnpcs.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import org.bukkit.entity.Creeper;

@TraitName("powered")
public class Powered extends Trait implements Toggleable {
   @Persist("")
   private boolean powered;

   public Powered() {
      super("powered");
   }

   @Override
   public void onSpawn() {
      if (this.npc.getEntity() instanceof Creeper) {
         ((Creeper)this.npc.getEntity()).setPowered(this.powered);
      }
   }

   public boolean isPowered() {
      return this.powered;
   }

   @Override
   public boolean toggle() {
      this.powered = !this.powered;
      if (this.npc.getEntity() instanceof Creeper) {
         ((Creeper)this.npc.getEntity()).setPowered(this.powered);
      }

      return this.powered;
   }

   @Override
   public String toString() {
      return "Powered{" + this.powered + "}";
   }
}
