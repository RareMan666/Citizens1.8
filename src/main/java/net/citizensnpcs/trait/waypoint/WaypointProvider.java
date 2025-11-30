package net.citizensnpcs.trait.waypoint;

import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.persistence.Persistable;
import org.bukkit.command.CommandSender;

public interface WaypointProvider extends Persistable {
   WaypointEditor createEditor(CommandSender var1, CommandContext var2);

   boolean isPaused();

   void onRemove();

   void onSpawn(NPC var1);

   void setPaused(boolean var1);

   public interface EnumerableWaypointProvider extends WaypointProvider {
      Iterable<Waypoint> waypoints();
   }
}
