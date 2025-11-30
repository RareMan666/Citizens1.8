package net.citizensnpcs.api.trait.trait;

import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import org.bukkit.entity.EntityType;

@TraitName("type")
public class MobType extends Trait {
   private EntityType type = EntityType.PLAYER;

   public MobType() {
      super("type");
   }

   public EntityType getType() {
      return this.type;
   }

   @Override
   public void load(DataKey key) {
      try {
          this.type = EntityType.valueOf(key.getString(""));
      } catch (IllegalArgumentException var3) {
         this.type = EntityType.fromName(key.getString(""));
      }

      if (this.type == null) {
         this.type = EntityType.PLAYER;
      }
   }

   @Override
   public void onSpawn() {
      this.type = this.npc.getEntity().getType();
   }

   @Override
   public void save(DataKey key) {
      key.setString("", this.type.name());
   }

   public void setType(EntityType type) {
      this.type = type;
   }

   @Override
   public String toString() {
      return "MobType{" + this.type + "}";
   }
}
