package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.event.HandlerList;

public class NPCCloneEvent extends NPCEvent {
   private final NPC clone;
   private static final HandlerList handlers = new HandlerList();

   public NPCCloneEvent(NPC npc, NPC clone) {
      super(npc);
      this.clone = clone;
   }

   public NPC getClone() {
      return this.clone;
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
