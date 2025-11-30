package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;

public class CitizensGetSelectedNPCEvent extends CitizensEvent {
   private NPC selected;
   private final CommandSender sender;
   private static final HandlerList handlers = new HandlerList();

   public CitizensGetSelectedNPCEvent(CommandSender sender) {
      this.sender = sender;
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public NPC getSelected() {
      return this.selected;
   }

   public CommandSender getSender() {
      return this.sender;
   }

   public void setSelected(NPC npc) {
      this.selected = npc;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
