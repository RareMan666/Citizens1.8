package net.citizensnpcs.npc;

import com.google.common.base.Throwables;
import com.google.common.collect.Maps;
import java.util.Map;
import org.bukkit.entity.EntityType;

public class EntityControllers {
   private static final Map<EntityType, Class<? extends EntityController>> TYPES = Maps.newEnumMap(EntityType.class);

   public static boolean controllerExistsForType(EntityType type) {
      return TYPES.containsKey(type);
   }

   public static EntityController createForType(EntityType type) {
      Class<? extends EntityController> controllerClass = TYPES.get(type);
      if (controllerClass == null) {
         throw new IllegalArgumentException("Unknown EntityType: " + type);
      } else {
         try {
            return controllerClass.newInstance();
         } catch (Throwable var3) {
            Throwables.getRootCause(var3).printStackTrace();
            return null;
         }
      }
   }

   public static void setEntityControllerForType(EntityType type, Class<? extends EntityController> controller) {
      TYPES.put(type, controller);
   }
}
