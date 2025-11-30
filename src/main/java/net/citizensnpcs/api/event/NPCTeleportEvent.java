package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Location;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

public class NPCTeleportEvent extends NPCEvent implements Cancellable {
   private boolean cancelled;
   private final Location to;
   private static final HandlerList handlers = new HandlerList();

   public NPCTeleportEvent(NPC npc, Location to) {
      super(npc);
      this.to = to;
   }

   public Location getFrom() {
      return this.npc.getStoredLocation();
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public Location getTo() {
      return this.to;
   }

   public boolean isCancelled() {
      return this.cancelled;
   }

   public void setCancelled(boolean cancel) {
      this.cancelled = cancel;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
