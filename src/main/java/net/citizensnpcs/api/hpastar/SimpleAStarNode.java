package net.citizensnpcs.api.hpastar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SimpleAStarNode implements Comparable<SimpleAStarNode> {
   float g;
   float h;
   SimpleAStarNode parent;

   public int compareTo(SimpleAStarNode o) {
      return Float.compare(this.g + this.h, o.g + o.h);
   }

   public List<SimpleAStarNode> reconstructSolution() {
      List<SimpleAStarNode> parents = new ArrayList<>();

      for (SimpleAStarNode start = this; start != null; start = start.parent) {
         parents.add(start);
      }

      Collections.reverse(parents);
      return parents;
   }
}
