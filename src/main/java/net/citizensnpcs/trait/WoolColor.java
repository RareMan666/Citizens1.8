package net.citizensnpcs.trait;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import org.bukkit.DyeColor;
import org.bukkit.entity.Sheep;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.SheepDyeWoolEvent;

@TraitName("woolcolor")
public class WoolColor extends Trait {
   private DyeColor color = DyeColor.WHITE;
   boolean sheep = false;

   public WoolColor() {
      super("woolcolor");
   }

   public DyeColor getColor() {
      return this.color;
   }

   @Override
   public void load(DataKey key) throws NPCLoadException {
      try {
         this.color = DyeColor.valueOf(key.getString(""));
      } catch (Exception var3) {
         this.color = DyeColor.WHITE;
      }
   }

   @EventHandler
   private void onSheepDyeWool(SheepDyeWoolEvent event) {
      if (this.npc.equals(CitizensAPI.getNPCRegistry().getNPC(event.getEntity()))) {
         event.setCancelled(true);
      }
   }

   @Override
   public void onSpawn() {
      if (this.npc.getEntity() instanceof Sheep) {
         ((Sheep)this.npc.getEntity()).setColor(this.color);
         this.sheep = true;
      } else {
         this.sheep = false;
      }
   }

   @Override
   public void save(DataKey key) {
      key.setString("", this.color.name());
   }

   public void setColor(DyeColor color) {
      this.color = color;
      if (this.sheep) {
         ((Sheep)this.npc.getEntity()).setColor(color);
      }
   }

   @Override
   public String toString() {
      return "WoolColor{" + this.color.name() + "}";
   }
}
