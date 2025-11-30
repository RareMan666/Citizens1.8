package net.citizensnpcs.api.util;

import me.clip.placeholderapi.PlaceholderAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Owner;
import org.apache.commons.lang.StringUtils;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;

public class Placeholders {
   private static final String[] CITIZENS_PLACEHOLDERS = new String[]{"<id>", "<npc>", "<owner>"};
   private static boolean PLACEHOLDERAPI_ENABLED = true;
   private static final String[] PLAYER_PLACEHOLDERS = new String[]{"<player>", "<p>", "@p", "%player%"};
   private static final String[] PLAYER_WORLD_PLACEHOLDERS = new String[]{"<player>", "<p>", "@p", "%player%", "<world>"};

   public static String replace(String text, CommandSender sender, NPC npc) {
      text = replace(text, sender instanceof OfflinePlayer ? (OfflinePlayer)sender : null);
      return npc == null
         ? text
         : StringUtils.replaceEach(
            text, CITIZENS_PLACEHOLDERS, new String[]{Integer.toString(npc.getId()), npc.getName(), npc.getOrAddTrait(Owner.class).getOwner()}
         );
   }

   public static String replace(String text, OfflinePlayer player) {
      if (player == null) {
         return setPlaceholderAPIPlaceholders(text, player);
      } else {
         if (player instanceof Entity && ((Entity)player).isValid()) {
            text = StringUtils.replaceEach(
               text,
               PLAYER_WORLD_PLACEHOLDERS,
               new String[]{player.getName(), player.getName(), player.getName(), player.getName(), ((Entity)player).getWorld().getName()}
            );
         } else {
            text = StringUtils.replaceEach(text, PLAYER_PLACEHOLDERS, new String[]{player.getName(), player.getName(), player.getName(), player.getName()});
         }

         return setPlaceholderAPIPlaceholders(text, player);
      }
   }

   private static String setPlaceholderAPIPlaceholders(String text, OfflinePlayer player) {
      if (!PLACEHOLDERAPI_ENABLED) {
         return text;
      } else {
         try {
            return PlaceholderAPI.setPlaceholders(player, text);
         } catch (Throwable var3) {
            PLACEHOLDERAPI_ENABLED = false;
            return text;
         }
      }
   }
}
