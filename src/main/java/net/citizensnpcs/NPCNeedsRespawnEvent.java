package net.citizensnpcs;

import net.citizensnpcs.api.event.NPCEvent;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Location;
import org.bukkit.event.HandlerList;

public class NPCNeedsRespawnEvent extends NPCEvent {
   private final Location spawn;
   private static final HandlerList handlers = new HandlerList();

   public NPCNeedsRespawnEvent(NPC npc, Location at) {
      super(npc);
      this.spawn = at;
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public Location getSpawnLocation() {
      return this.spawn.clone();
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
