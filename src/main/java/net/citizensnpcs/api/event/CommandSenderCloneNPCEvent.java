package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;

public class CommandSenderCloneNPCEvent extends CommandSenderCreateNPCEvent {
   private final NPC npc;
   private static final HandlerList handlers = new HandlerList();

   public CommandSenderCloneNPCEvent(CommandSender sender, NPC npc, NPC copy) {
      super(sender, copy);
      this.npc = npc;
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
