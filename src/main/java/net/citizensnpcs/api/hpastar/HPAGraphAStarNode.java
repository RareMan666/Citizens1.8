package net.citizensnpcs.api.hpastar;

public class HPAGraphAStarNode extends SimpleAStarNode {
   private final HPAGraphEdge edge;
   final HPAGraphNode node;

   public HPAGraphAStarNode(HPAGraphNode node, HPAGraphEdge edge) {
      this.node = node;
      this.edge = edge;
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj != null && this.getClass() == obj.getClass()) {
         HPAGraphAStarNode other = (HPAGraphAStarNode)obj;
         return this.node.x == other.node.x && this.node.z == other.node.z;
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int prime = 31;
      int result = 31 + this.node.x;
      return 31 * result + this.node.z;
   }

   @Override
   public String toString() {
      return (this.edge != null ? this.edge.from.toString() : "") + "->" + this.node.toString();
   }
}
