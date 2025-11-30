package net.citizensnpcs.api.event;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.vehicle.VehicleDamageEvent;

public class NPCVehicleDamageEvent extends NPCEvent implements Cancellable {
   private final Entity damager;
   private final VehicleDamageEvent event;
   private static final HandlerList handlers = new HandlerList();

   public NPCVehicleDamageEvent(NPC npc, VehicleDamageEvent event) {
      super(npc);
      this.event = event;
      this.damager = event.getAttacker();
   }

   public Entity getDamager() {
      return this.damager;
   }

   public VehicleDamageEvent getEvent() {
      return this.event;
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public boolean isCancelled() {
      return this.event.isCancelled();
   }

   public void setCancelled(boolean cancelled) {
      this.event.setCancelled(cancelled);
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
