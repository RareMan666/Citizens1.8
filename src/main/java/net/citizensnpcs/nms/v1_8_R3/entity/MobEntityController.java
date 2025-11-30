package net.citizensnpcs.nms.v1_8_R3.entity;

import com.google.common.collect.Maps;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.npc.AbstractEntityController;
import net.citizensnpcs.util.NMS;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;

public abstract class MobEntityController extends AbstractEntityController {
   private final Constructor<?> constructor;
   private static final Map<Class<?>, Constructor<?>> CONSTRUCTOR_CACHE = Maps.newHashMap();
   private static final Field UUID_FIELD = NMS.getField(Entity.class, "uniqueID");

   protected MobEntityController(Class<?> clazz) {
      super(clazz);
      this.constructor = getConstructor(clazz);
   }

   @Override
   protected org.bukkit.entity.Entity createEntity(Location at, NPC npc) {
      Entity entity = this.createEntityFromClass(((CraftWorld)at.getWorld()).getHandle(), npc);
      entity.setPositionRotation(at.getX(), at.getY(), at.getZ(), at.getYaw(), at.getPitch());
      Material beneath = at.getBlock().getRelative(BlockFace.DOWN).getType();
      if (beneath.isSolid()) {
         entity.onGround = true;
      }

      try {
         UUID_FIELD.set(entity, npc.getUniqueId());
      } catch (Throwable var6) {
         var6.printStackTrace();
      }

      return entity.getBukkitEntity();
   }

   private Entity createEntityFromClass(Object... args) {
      try {
         return (Entity)this.constructor.newInstance(args);
      } catch (Exception var3) {
         var3.printStackTrace();
         return null;
      }
   }

   private static Constructor<?> getConstructor(Class<?> clazz) {
      Constructor<?> constructor = CONSTRUCTOR_CACHE.get(clazz);
      if (constructor != null) {
         return constructor;
      } else {
         try {
            return clazz.getConstructor(World.class, NPC.class);
         } catch (Exception var3) {
            throw new IllegalStateException("unable to find an entity constructor");
         }
      }
   }
}
