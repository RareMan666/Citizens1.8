package net.citizensnpcs.api.astar.pathfinder;

import net.citizensnpcs.api.astar.AStarGoal;
import org.bukkit.Location;
import org.bukkit.util.Vector;

public class VectorGoal implements AStarGoal<VectorNode> {
   final Vector goal;
   private final float leeway;

   public VectorGoal(Location dest, float range) {
      if (!MinecraftBlockExaminer.canStandIn(dest.getBlock().getType())) {
         dest = MinecraftBlockExaminer.findValidLocation(dest, 1);
      }

      this.leeway = range;
      this.goal = dest.toVector();
      this.goal.setX(this.goal.getBlockX()).setY(this.goal.getBlockY()).setZ(this.goal.getBlockZ());
   }

   public float g(VectorNode from, VectorNode to) {
      return from.distance(to);
   }

   public float getInitialCost(VectorNode node) {
      return (float)node.getVector().distance(this.goal);
   }

   public float h(VectorNode from) {
      return from.heuristicDistance(this.goal);
   }

   public boolean isFinished(VectorNode node) {
      double distanceSquared = node.location.distanceSquared(this.goal);
      return this.goal.equals(node.location) || distanceSquared <= this.leeway;
   }
}
