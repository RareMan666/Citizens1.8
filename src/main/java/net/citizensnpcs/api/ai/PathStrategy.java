package net.citizensnpcs.api.ai;

import net.citizensnpcs.api.ai.event.CancelReason;
import org.bukkit.Location;
import org.bukkit.util.Vector;

public interface PathStrategy {
   void clearCancelReason();

   CancelReason getCancelReason();

   Iterable<Vector> getPath();

   Location getTargetAsLocation();

   TargetType getTargetType();

   void stop();

   boolean update();
}
