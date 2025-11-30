package net.citizensnpcs.trait.waypoint;

import com.google.common.collect.Lists;
import java.util.Collections;
import java.util.List;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.persistence.PersistenceLoader;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.trait.waypoint.triggers.DelayTrigger;
import net.citizensnpcs.trait.waypoint.triggers.WaypointTrigger;
import net.citizensnpcs.trait.waypoint.triggers.WaypointTriggerRegistry;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;

public class Waypoint implements Locatable {
   @Persist(required = true)
   private Location location;
   @Persist
   private List<WaypointTrigger> triggers;

   public Waypoint() {
   }

   public Waypoint(Location at) {
      this.location = at;
   }

   public void addTrigger(WaypointTrigger trigger) {
      if (this.triggers == null) {
         this.triggers = Lists.newArrayList();
      }

      this.triggers.add(trigger);
   }

   public void describeTriggers(CommandSender sender) {
      String base = "";

      for (WaypointTrigger trigger : this.getTriggers()) {
         base = base + "\n    - " + trigger.description();
      }

      Messaging.sendTr(sender, "citizens.editors.waypoints.triggers.list", base);
   }

   public double distance(Waypoint dest) {
      return this.location.distance(dest.location);
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj != null && this.getClass() == obj.getClass()) {
         Waypoint other = (Waypoint)obj;
         if (this.location == null) {
            if (other.location != null) {
               return false;
            }
         } else if (!this.location.equals(other.location)) {
            return false;
         }

         if (this.triggers == null) {
            if (other.triggers != null) {
               return false;
            }
         } else if (!this.triggers.equals(other.triggers)) {
            return false;
         }

         return true;
      } else {
         return false;
      }
   }

   @Override
   public Location getLocation() {
      return this.location.clone();
   }

   public List<WaypointTrigger> getTriggers() {
      return this.triggers == null ? Collections.emptyList() : this.triggers;
   }

   @Override
   public int hashCode() {
      int prime = 31;
      int result = 31 + (this.location == null ? 0 : this.location.hashCode());
      return 31 * result + (this.triggers == null ? 0 : this.triggers.hashCode());
   }

   public void onReach(NPC npc) {
      if (this.triggers != null) {
         this.runTriggers(npc, 0);
      }
   }

   private void runTriggers(final NPC npc, int start) {
      for (int i = start; i < this.triggers.size(); i++) {
         WaypointTrigger trigger = this.triggers.get(i);
         trigger.onWaypointReached(npc, this.location);
         if (trigger instanceof DelayTrigger) {
            int delay = ((DelayTrigger)trigger).getDelay();
            if (delay > 0) {
               final int newStart = i + 1;
               Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                  @Override
                  public void run() {
                     Waypoint.this.runTriggers(npc, newStart);
                  }
               }, delay);
               break;
            }
         }
      }
   }

   static {
      PersistenceLoader.registerPersistDelegate(WaypointTrigger.class, WaypointTriggerRegistry.class);
   }
}
