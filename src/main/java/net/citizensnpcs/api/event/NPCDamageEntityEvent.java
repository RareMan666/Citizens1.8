package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.entity.Entity;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class NPCDamageEntityEvent extends NPCDamageEvent {
   private final Entity damaged;
   private static final HandlerList handlers = new HandlerList();

   public NPCDamageEntityEvent(NPC npc, EntityDamageByEntityEvent event) {
      super(npc, event);
      this.damaged = event.getEntity();
   }

   public Entity getDamaged() {
      return this.damaged;
   }

   @Override
   public HandlerList getHandlers() {
      return handlers;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
