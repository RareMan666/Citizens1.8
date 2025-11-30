package net.citizensnpcs.npc;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.util.NMS;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

public abstract class AbstractEntityController implements EntityController {
   private Entity bukkitEntity;

   public AbstractEntityController() {
   }

   public AbstractEntityController(Class<?> clazz) {
      NMS.registerEntityClass(clazz);
   }

   protected abstract Entity createEntity(Location var1, NPC var2);

   @Override
   public Entity getBukkitEntity() {
      return this.bukkitEntity;
   }

   @Override
   public void remove() {
      if (this.bukkitEntity != null) {
         this.bukkitEntity.remove();
         this.bukkitEntity = null;
      }
   }

   @Override
   public void setEntity(Entity entity) {
      this.bukkitEntity = entity;
   }

   @Override
   public void spawn(Location at, NPC npc) {
      this.bukkitEntity = this.createEntity(at, npc);
   }
}
