package net.citizensnpcs.npc.ai;

import com.google.common.collect.Lists;
import java.util.List;
import net.citizensnpcs.api.ai.AbstractPathStrategy;
import net.citizensnpcs.api.ai.NavigatorParameters;
import net.citizensnpcs.api.ai.TargetType;
import net.citizensnpcs.api.ai.event.CancelReason;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.util.NMS;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

public class MCNavigationStrategy extends AbstractPathStrategy {
   private final Entity handle;
   private final MCNavigationStrategy.MCNavigator navigator;
   private final NavigatorParameters parameters;
   private final Location target;
   private static final Location HANDLE_LOCATION = new Location(null, 0.0, 0.0, 0.0);

   MCNavigationStrategy(NPC npc, Iterable<Vector> path, NavigatorParameters params) {
      super(TargetType.LOCATION);
      List<Vector> list = Lists.newArrayList(path);
      this.target = list.get(list.size() - 1).toLocation(npc.getStoredLocation().getWorld());
      this.parameters = params;
      this.handle = npc.getEntity();
      this.navigator = NMS.getTargetNavigator(npc.getEntity(), list, params);
   }

   MCNavigationStrategy(NPC npc, Location dest, NavigatorParameters params) {
      super(TargetType.LOCATION);
      this.target = dest;
      this.parameters = params;
      this.handle = npc.getEntity();
      this.navigator = NMS.getTargetNavigator(npc.getEntity(), dest, params);
   }

   @Override
   public Iterable<Vector> getPath() {
      return this.navigator.getPath();
   }

   @Override
   public Location getTargetAsLocation() {
      return this.target;
   }

   @Override
   public TargetType getTargetType() {
      return TargetType.LOCATION;
   }

   @Override
   public void stop() {
      this.navigator.stop();
   }

   @Override
   public String toString() {
      return "MCNavigationStrategy [target=" + this.target + "]";
   }

   @Override
   public boolean update() {
      if (this.navigator.getCancelReason() != null) {
         this.setCancelReason(this.navigator.getCancelReason());
      }

      if (this.getCancelReason() != null) {
         return true;
      } else {
         boolean wasFinished = this.navigator.update();
         this.parameters.run();
         Location loc = this.handle.getLocation(HANDLE_LOCATION);
         double dX = this.target.getBlockX() + 0.5 - loc.getX();
         double dZ = this.target.getBlockZ() + 0.5 - loc.getZ();
         double dY = this.target.getY() - loc.getY();
         double xzDistance = dX * dX + dZ * dZ;
         if (dY * dY < 1.0 && xzDistance <= this.parameters.distanceMargin()) {
            this.stop();
            return true;
         } else if (this.navigator.getCancelReason() != null) {
            this.setCancelReason(this.navigator.getCancelReason());
            return true;
         } else {
            return wasFinished;
         }
      }
   }

   public interface MCNavigator {
      CancelReason getCancelReason();

      Iterable<Vector> getPath();

      void stop();

      boolean update();
   }
}
