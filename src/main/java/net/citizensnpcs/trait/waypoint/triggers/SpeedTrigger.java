package net.citizensnpcs.trait.waypoint.triggers;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.persistence.Persist;
import org.bukkit.Location;

public class SpeedTrigger implements WaypointTrigger {
   @Persist
   private float speed = 1.0F;

   public SpeedTrigger() {
   }

   public SpeedTrigger(float speed) {
      this.speed = speed;
   }

   @Override
   public String description() {
      return String.format("[[Speed]] change to %f", this.speed);
   }

   public float getSpeed() {
      return this.speed;
   }

   @Override
   public void onWaypointReached(NPC npc, Location waypoint) {
      npc.getNavigator().getDefaultParameters().speedModifier(this.speed);
   }
}
