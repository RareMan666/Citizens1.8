package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

public class NPCEnderTeleportEvent extends NPCEvent implements Cancellable {
   private boolean cancelled;
   private static final HandlerList handlers = new HandlerList();

   public NPCEnderTeleportEvent(NPC npc) {
      super(npc);
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public boolean isCancelled() {
      return this.cancelled;
   }

   public void setCancelled(boolean arg0) {
      this.cancelled = arg0;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
