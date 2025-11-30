package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

public class PlayerCloneNPCEvent extends PlayerCreateNPCEvent implements Cancellable {
   private final NPC npc;
   private static final HandlerList handlers = new HandlerList();

   public PlayerCloneNPCEvent(Player player, NPC npc, NPC copy) {
      super(player, copy);
      this.npc = npc;
   }

   @Override
   public Player getCreator() {
      return super.getCreator();
   }

   @Override
   public HandlerList getHandlers() {
      return handlers;
   }

   public NPC getOriginal() {
      return this.npc;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
