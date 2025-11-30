package net.citizensnpcs.api.event;

import net.citizensnpcs.api.util.DataKey;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.meta.ItemMeta;

public class CitizensSerialiseMetaEvent extends CitizensEvent {
   private final DataKey key;
   private final ItemMeta meta;
   private static final HandlerList handlers = new HandlerList();

   public CitizensSerialiseMetaEvent(DataKey key, ItemMeta meta) {
      this.key = key;
      this.meta = meta;
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public DataKey getKey() {
      return this.key;
   }

   public ItemMeta getMeta() {
      return this.meta;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
