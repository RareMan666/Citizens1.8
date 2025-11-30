package net.citizensnpcs.api.ai;

import java.util.function.Function;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

public interface Navigator {
   void cancelNavigation();

   NavigatorParameters getDefaultParameters();

   EntityTarget getEntityTarget();

   NavigatorParameters getLocalParameters();

   NPC getNPC();

   PathStrategy getPathStrategy();

   Location getTargetAsLocation();

   TargetType getTargetType();

   boolean isNavigating();

   boolean isPaused();

   void setPaused(boolean var1);

   void setTarget(Entity var1, boolean var2);

   void setTarget(Entity var1, boolean var2, Function<NavigatorParameters, PathStrategy> var3);

   void setTarget(Iterable<Vector> var1);

   void setTarget(Iterable<Vector> var1, Function<NavigatorParameters, PathStrategy> var2);

   void setTarget(Location var1);

   void setTarget(Location var1, Function<NavigatorParameters, PathStrategy> var2);
}
