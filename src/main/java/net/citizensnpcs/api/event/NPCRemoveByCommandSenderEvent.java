package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;

public class NPCRemoveByCommandSenderEvent extends NPCRemoveEvent {
   private final CommandSender source;
   private static final HandlerList handlers = new HandlerList();

   public NPCRemoveByCommandSenderEvent(NPC npc, CommandSender source) {
      super(npc);
      this.source = source;
   }

   @Override
   public HandlerList getHandlers() {
      return handlers;
   }

   public CommandSender getSource() {
      return this.source;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
