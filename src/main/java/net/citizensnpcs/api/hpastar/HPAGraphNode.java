package net.citizensnpcs.api.hpastar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HPAGraphNode {
   final List<List<HPAGraphEdge>> edges = new ArrayList<>();
   final int x;
   final int y;
   final int z;

   public HPAGraphNode(int x, int y, int z) {
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public void connect(int level, HPAGraphNode to, HPAGraphEdge.EdgeType type, float weight) {
      while (level >= this.edges.size()) {
         this.edges.add(new ArrayList<>());
      }

      while (level >= to.edges.size()) {
         to.edges.add(new ArrayList<>());
      }

      this.edges.get(level).add(new HPAGraphEdge(this, to, type, weight));
      to.edges.get(level).add(new HPAGraphEdge(to, this, type, weight));
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj == null) {
         return false;
      } else if (this.getClass() != obj.getClass()) {
         return false;
      } else {
         HPAGraphNode other = (HPAGraphNode)obj;
         return this.x == other.x && this.y == other.y && this.z == other.z;
      }
   }

   public List<HPAGraphEdge> getEdges(int level) {
      return level >= this.edges.size() ? Collections.emptyList() : this.edges.get(level);
   }

   @Override
   public int hashCode() {
      int prime = 31;
      int result = 31 + this.x;
      result = 31 * result + this.y;
      return 31 * result + this.z;
   }

   @Override
   public String toString() {
      return this.x + "," + this.y + "," + this.z;
   }
}
