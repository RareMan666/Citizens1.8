package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public class NPCLookCloseChangeTargetEvent extends NPCEvent {
   private Player next;
   private final Player old;
   private static final HandlerList handlers = new HandlerList();

   public NPCLookCloseChangeTargetEvent(NPC npc, Player old, Player next) {
      super(npc);
      this.old = old;
      this.next = next;
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public Player getNewTarget() {
      return this.next;
   }

   public Player getPreviousTarget() {
      return this.old;
   }

   public void setNewTarget(Player target) {
      this.next = target;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
