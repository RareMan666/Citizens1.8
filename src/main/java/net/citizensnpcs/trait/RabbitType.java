package net.citizensnpcs.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Rabbit.Type;

@TraitName("rabbittype")
public class RabbitType extends Trait {
   private Rabbit rabbit;
   @Persist
   private Type type = Type.BROWN;

   public RabbitType() {
      super("rabbittype");
   }

   public Type getRabbitType() {
      return this.type;
   }

   @Override
   public void onSpawn() {
      this.rabbit = this.npc.getEntity() instanceof Rabbit ? (Rabbit)this.npc.getEntity() : null;
      this.setType(this.type);
   }

   public void setType(Type type) {
      this.type = type;
      if (this.rabbit != null && this.rabbit.isValid()) {
         this.rabbit.setRabbitType(type);
      }
   }
}
