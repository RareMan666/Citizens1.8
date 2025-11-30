package net.citizensnpcs.api.util;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;

public class SpigotUtil {
   private static Boolean using1_13API;

   public static int getMaxNameLength(EntityType type) {
      return isUsing1_13API() ? 256 : 64;
   }

   public static boolean isUsing1_13API() {
      if (using1_13API == null) {
          using1_13API = false;
      }

      return using1_13API;
   }
}
