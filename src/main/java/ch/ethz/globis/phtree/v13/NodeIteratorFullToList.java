package ch.ethz.globis.phtree.v13;

import ch.ethz.globis.phtree.PhEntryDist;

public class NodeIteratorFullToList<T> {
   private final int dims;
   private Node node;
   private long[] prefix;
   private final long maxPos;

   public NodeIteratorFullToList(int dims) {
      this.dims = dims;
      this.maxPos = (1L << dims) - 1L;
   }

   private void reinit(Node node, PhQueryKnnHS.KnnResultList<T> resultList, long[] prefix) {
      this.node = node;
      this.prefix = prefix;
      this.getAll(resultList);
   }

   private void readValue(int posInNode, long hcPos, PhQueryKnnHS.KnnResultList<T> resultList) {
      if (this.node.values()[posInNode] != null) {
         PhEntryDist<T> result = resultList.phGetTempEntry();
         long[] key = result.getKey();
         System.arraycopy(this.prefix, 0, key, 0, this.prefix.length);
         Object v = this.node.getEntryPIN(posInNode, hcPos, key, key);
         if (v == null) {
            throw new IllegalStateException();
         } else {
            if (v instanceof Node) {
               result.setNodeInternal(v);
            } else {
               result.setValueInternal((T)v);
            }

            resultList.phOffer(result);
         }
      }
   }

   private void readValue(long[] kdKey, Object value, PhQueryKnnHS.KnnResultList<T> resultList) {
      PhEntryDist<T> result = resultList.phGetTempEntry();
      if (value instanceof Node) {
         Node sub = (Node)value;
         System.arraycopy(kdKey, 0, result.getKey(), 0, kdKey.length);
         result.setNodeInternal(sub);
      } else {
         System.arraycopy(kdKey, 0, result.getKey(), 0, kdKey.length);
         result.setValueInternal((T)value);
      }

      resultList.phOffer(result);
   }

   private void getAll(PhQueryKnnHS.KnnResultList<T> resultList) {
      if (this.node.isAHC()) {
         this.getAllAHC(resultList);
      } else {
         this.getNextLHC(resultList);
      }
   }

   private void getAllAHC(PhQueryKnnHS.KnnResultList<T> resultList) {
      long currentPos = 0L;

      do {
         this.readValue((int)currentPos, currentPos, resultList);
      } while (++currentPos <= this.maxPos);
   }

   private void getNextLHC(PhQueryKnnHS.KnnResultList<T> resultList) {
      int currentOffsetKey = this.node.getBitPosIndex();
      int postEntryLenLHC = Node.IK_WIDTH(this.dims) + this.dims * this.node.postLenStored();
      int nEntriesFound = 0;
      int nMaxEntries = this.node.getEntryCount();

      while (nEntriesFound < nMaxEntries) {
         nEntriesFound++;
         long currentPos = Bits.readArray(this.node.ba(), currentOffsetKey, Node.IK_WIDTH(this.dims));
         currentOffsetKey += postEntryLenLHC;
         this.readValue(nEntriesFound - 1, currentPos, resultList);
      }
   }

   void init(Node node, PhQueryKnnHS.KnnResultList<T> resultList, long[] prefix) {
      this.reinit(node, resultList, prefix);
   }
}
