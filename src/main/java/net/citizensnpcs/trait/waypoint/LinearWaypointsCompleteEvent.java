package net.citizensnpcs.trait.waypoint;

import java.util.Iterator;
import net.citizensnpcs.api.event.CitizensEvent;
import org.bukkit.event.HandlerList;

public class LinearWaypointsCompleteEvent extends CitizensEvent {
   private Iterator<Waypoint> next;
   private final WaypointProvider provider;
   private static final HandlerList handlers = new HandlerList();

   public LinearWaypointsCompleteEvent(WaypointProvider provider, Iterator<Waypoint> next) {
      this.next = next;
      this.provider = provider;
   }

   public HandlerList getHandlers() {
      return handlers;
   }

   public Iterator<Waypoint> getNextWaypoints() {
      return this.next;
   }

   public WaypointProvider getWaypointProvider() {
      return this.provider;
   }

   public void setNextWaypoints(Iterator<Waypoint> waypoints) {
      this.next = waypoints;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }
}
