package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

public class NPCCommandDispatchEvent extends NPCEvent implements Cancellable {
   private boolean cancelled;
   private final Player player;
   private static final HandlerList handlers = new HandlerList();

   public NPCCommandDispatchEvent(NPC npc, Player player) {
      super(npc);
      this.player = player;
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public Player getPlayer() {
      return this.player;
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
