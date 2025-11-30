package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.block.Block;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

public class NPCOpenGateEvent extends NPCEvent implements Cancellable {
   private final Block block;
   private boolean cancelled;
   private static final HandlerList handlers = new HandlerList();

   public NPCOpenGateEvent(NPC npc, Block block) {
      super(npc);
      this.block = block;
   }

   public Block getGate() {
      return this.block;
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
