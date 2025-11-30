package net.citizensnpcs.api.astar.pathfinder;

import com.google.common.collect.Lists;
import java.util.List;
import net.citizensnpcs.api.astar.AStarNode;
import net.citizensnpcs.api.astar.Plan;
import org.bukkit.Location;
import org.bukkit.util.Vector;

public class VectorNode extends AStarNode implements PathPoint {
   private float blockCost = -1.0F;
   List<PathPoint.PathCallback> callbacks;
   private final VectorNode.PathInfo info;
   Vector location;
   Vector locationClone;
   private static final BlockExaminer[] EMPTY_BLOCK_EXAMINER = new BlockExaminer[0];
   private static final float TIEBREAKER = 1.001F;

   public VectorNode(VectorGoal goal, Location location, BlockSource source, BlockExaminer... examiners) {
      this(null, goal, location.toVector(), source, examiners);
   }

   public VectorNode(VectorNode parent, Vector location, VectorNode.PathInfo info) {
      super(parent);
      this.location = new Vector(location.getBlockX(), location.getBlockY(), location.getBlockZ());
      this.info = info;
   }

   public VectorNode(VectorNode parent, VectorGoal goal, Vector location, BlockSource source, BlockExaminer... examiners) {
      this(parent, location, new VectorNode.PathInfo(source, examiners == null ? EMPTY_BLOCK_EXAMINER : examiners, goal));
   }

   @Override
   public void addCallback(PathPoint.PathCallback callback) {
      if (this.callbacks == null) {
         this.callbacks = Lists.newArrayList();
      }

      this.callbacks.add(callback);
   }

   @Override
   public Plan buildPlan() {
      return new Path(this.getParents());
   }

   public VectorNode createAtOffset(Vector mod) {
      return new VectorNode(this, mod, this.info);
   }

   public float distance(VectorNode to) {
      return (float)this.location.distance(to.location);
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj != null && this.getClass() == obj.getClass()) {
         VectorNode other = (VectorNode)obj;
         if (this.location == null) {
            if (other.location != null) {
               return false;
            }
         } else if (!this.location.equals(other.location)) {
            return false;
         }

         return true;
      } else {
         return false;
      }
   }

   private float getBlockCost() {
      if (this.blockCost == -1.0F) {
         this.blockCost = 0.0F;

         for (BlockExaminer examiner : this.info.examiners) {
            this.blockCost = this.blockCost + examiner.getCost(this.info.blockSource, this);
         }
      }

      return this.blockCost;
   }

   @Override
   public Vector getGoal() {
      return this.info.goal.goal;
   }

   @Override
   public Iterable<AStarNode> getNeighbours() {
      List<PathPoint> neighbours = null;

      for (BlockExaminer examiner : this.info.examiners) {
         if (examiner instanceof NeighbourGeneratorBlockExaminer) {
            neighbours = ((NeighbourGeneratorBlockExaminer)examiner).getNeighbours(this.info.blockSource, this);
            break;
         }
      }

      if (neighbours == null) {
         neighbours = this.getNeighbours(this.info.blockSource, this);
      }

      List<AStarNode> nodes = Lists.newArrayList();

      for (PathPoint sub : neighbours) {
         if (this.isPassable(sub)) {
            nodes.add((AStarNode)sub);
         }
      }

      return nodes;
   }

   public List<PathPoint> getNeighbours(BlockSource source, PathPoint point) {
      List<PathPoint> neighbours = Lists.newArrayList();

      for (int x = -1; x <= 1; x++) {
         for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
               if (x != 0 || y != 0 || z != 0) {
                  int modY = this.location.getBlockY() + y;
                  if (modY >= 0 && modY <= 255) {
                     Vector mod = this.location.clone().add(new Vector(x, y, z));
                     if (!mod.equals(this.location)
                        && (
                           x == 0
                              || z == 0
                              || this.isPassable(point.createAtOffset(this.location.clone().add(new Vector(x, y, 0))))
                                 && this.isPassable(point.createAtOffset(this.location.clone().add(new Vector(0, y, z))))
                        )) {
                        neighbours.add(point.createAtOffset(mod));
                     }
                  }
               }
            }
         }
      }

      return neighbours;
   }

   @Override
   public PathPoint getParentPoint() {
      return (PathPoint)this.getParent();
   }

   @Override
   public Vector getVector() {
      if (this.locationClone == null) {
         this.locationClone = this.location.clone();
      }

      return this.locationClone.setX(this.location.getBlockX()).setY(this.location.getBlockY()).setZ(this.location.getBlockZ());
   }

   @Override
   public int hashCode() {
      int prime = 31;
      return 31 + (this.location == null ? 0 : this.location.hashCode());
   }

   public float heuristicDistance(Vector goal) {
      return (float)(this.location.distance(goal) + this.getBlockCost()) * 1.001F;
   }

   private boolean isPassable(PathPoint mod) {
      boolean passable = false;

      for (BlockExaminer examiner : this.info.examiners) {
         BlockExaminer.PassableState state = examiner.isPassable(this.info.blockSource, mod);
         if (state != BlockExaminer.PassableState.IGNORE) {
            passable |= state == BlockExaminer.PassableState.PASSABLE;
         }
      }

      return passable;
   }

   @Override
   public void setVector(Vector vector) {
      this.location = vector;
   }

   private static class PathInfo {
      private final BlockSource blockSource;
      private final BlockExaminer[] examiners;
      private final VectorGoal goal;

      private PathInfo(BlockSource source, BlockExaminer[] examiners, VectorGoal goal) {
         this.blockSource = source;
         this.examiners = examiners;
         this.goal = goal;
      }
   }
}
