package net.citizensnpcs.api.astar;

import com.google.common.collect.Lists;
import java.util.Collections;
import java.util.List;

public abstract class AStarNode implements Comparable<AStarNode> {
   float f;
   float g;
   float h;
   AStarNode parent;
   List<AStarNode> parents;

   protected AStarNode(AStarNode parent) {
      this.parent = parent;
   }

   public abstract Plan buildPlan();

   public int compareTo(AStarNode other) {
      return Float.compare(this.f, other.f);
   }

   @Override
   public abstract boolean equals(Object var1);

   public abstract Iterable<AStarNode> getNeighbours();

   protected AStarNode getParent() {
      return this.parent;
   }

   protected <T extends AStarNode> Iterable<T> getParents() {
      if (this.parents != null) {
         return (Iterable<T>)this.parents;
      } else {
         this.parents = Lists.newArrayList();

         for (AStarNode start = this; start != null; start = start.parent) {
            this.parents.add(start);
         }

         Collections.reverse(this.parents);
         return (Iterable<T>)this.parents;
      }
   }

   protected float getPathCost() {
      return this.f;
   }

   @Override
   public abstract int hashCode();
}
