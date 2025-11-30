package net.citizensnpcs.trait;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import org.bukkit.entity.Pig;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerInteractEntityEvent;

@TraitName("saddle")
public class Saddle extends Trait implements Toggleable {
   private boolean pig;
   @Persist("")
   private boolean saddle;

   public Saddle() {
      super("saddle");
   }

   @EventHandler
   public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
      if (this.pig && this.npc.equals(CitizensAPI.getNPCRegistry().getNPC(event.getRightClicked()))) {
         event.setCancelled(true);
      }
   }

   @Override
   public void onSpawn() {
      if (this.npc.getEntity() instanceof Pig) {
         ((Pig)this.npc.getEntity()).setSaddle(this.saddle);
         this.pig = true;
      } else {
         this.pig = false;
      }
   }

   @Override
   public boolean toggle() {
      this.saddle = !this.saddle;
      if (this.pig) {
         ((Pig)this.npc.getEntity()).setSaddle(this.saddle);
      }

      return this.saddle;
   }

   @Override
   public String toString() {
      return "Saddle{" + this.saddle + "}";
   }

   public boolean useSaddle() {
      return this.saddle;
   }
}
