package net.citizensnpcs.api.hpastar;

public class WorldAStarNode extends SimpleAStarNode {
   int x;
   int z;

   public WorldAStarNode(int x, int z) {
      this.x = x;
      this.z = z;
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj != null && this.getClass() == obj.getClass()) {
         WorldAStarNode other = (WorldAStarNode)obj;
         return this.x == other.x && this.z == other.z;
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int prime = 31;
      int result = 31 + this.x;
      return 31 * result + this.z;
   }
}
