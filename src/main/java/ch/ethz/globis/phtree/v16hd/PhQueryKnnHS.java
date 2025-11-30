package ch.ethz.globis.phtree.v16hd;

import ch.ethz.globis.phtree.PhDistance;
import ch.ethz.globis.phtree.PhEntryDist;
import ch.ethz.globis.phtree.PhTree;
import ch.ethz.globis.phtree.v16hd.bst.BSTIteratorAll;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.PriorityQueue;

public class PhQueryKnnHS<T> implements PhTree.PhKnnQuery<T> {
   private static final PhQueryKnnHS.PhDEComp COMP = new PhQueryKnnHS.PhDEComp();
   private final int dims;
   private PhTree16HD<T> pht;
   private PhDistance distance;
   private long[] center;
   private final ArrayList<PhEntryDist<T>> results = new ArrayList<>();
   private final ArrayList<PhEntryDist<Object>> pool = new ArrayList<>();
   private final PriorityQueue<PhEntryDist<Object>> queue = new PriorityQueue<>(COMP);
   private final BSTIteratorAll iterNode = new BSTIteratorAll();
   private Iterator<PhEntryDist<T>> iterResult;

   public PhQueryKnnHS(PhTree16HD<T> pht) {
      this.dims = pht.getDim();
      this.pht = pht;
   }

   @Override
   public long[] nextKey() {
      return this.nextEntryReuse().getKey();
   }

   @Override
   public T nextValue() {
      return this.nextEntryReuse().getValue();
   }

   public PhEntryDist<T> nextEntry() {
      return this.iterResult.next();
   }

   public PhEntryDist<T> nextEntryReuse() {
      return this.iterResult.next();
   }

   @Override
   public boolean hasNext() {
      return this.iterResult.hasNext();
   }

   @Override
   public T next() {
      return this.nextValue();
   }

   @Override
   public PhTree.PhKnnQuery<T> reset(int nMin, PhDistance dist, long... center) {
      this.distance = dist == null ? this.distance : dist;
      this.center = center;
      this.queue.clear();
      this.results.clear();
      if (nMin > 0 && this.pht.size() != 0) {
         PhEntryDist<Object> rootE = this.createEntry(new long[this.dims], this.pht.getRoot(), 0.0);
         this.queue.add(rootE);
         this.search(nMin);
         this.iterResult = this.results.iterator();
         return this;
      } else {
         this.iterResult = Collections.<PhEntryDist<T>>emptyList().iterator();
         return this;
      }
   }

   private void search(int k) {
      while (!this.queue.isEmpty()) {
         PhEntryDist<Object> candidate = this.queue.poll();
         Object o = candidate.getValue();
         if (!(o instanceof Node)) {
            this.results.add((PhEntryDist<T>)candidate);
            if (this.results.size() >= k) {
               return;
            }
         } else {
            Node node = (Node)o;
            this.iterNode.reset(node.getRoot());

            while (this.iterNode.hasNextEntry()) {
               Node.BSTEntry e2 = this.iterNode.nextEntry();
               if (e2.getValue() instanceof Node) {
                  Node sub = (Node)e2.getValue();
                  double d = this.distToNode(e2.getKdKey(), sub.getPostLen() + 1);
                  this.queue.add(this.createEntry(e2.getKdKey(), e2.getValue(), d));
               } else {
                  double d = this.distance.dist(this.center, e2.getKdKey());
                  this.queue.add(this.createEntry(e2.getKdKey(), e2.getValue(), d));
               }
            }

            this.pool.add(candidate);
         }
      }
   }

   private PhEntryDist<Object> createEntry(long[] key, Object val, double dist) {
      if (this.pool.isEmpty()) {
         return new PhEntryDist<>(key, val, dist);
      } else {
         PhEntryDist<Object> e = this.pool.remove(this.pool.size() - 1);
         e.setKeyInternal(key);
         e.set(val, dist);
         return e;
      }
   }

   private double distToNode(long[] prefix, int bitsToIgnore) {
      long maskMin = -1L << bitsToIgnore;
      long maskMax = ~maskMin;
      long[] buf = new long[prefix.length];

      for (int i = 0; i < buf.length; i++) {
         long min = prefix[i] & maskMin;
         long max = prefix[i] | maskMax;
         buf[i] = min > this.center[i] ? min : (max < this.center[i] ? max : this.center[i]);
      }

      return this.distance.dist(this.center, buf);
   }

   private static class PhDEComp implements Comparator<PhEntryDist<?>> {
      private PhDEComp() {
      }

      public int compare(PhEntryDist<?> a, PhEntryDist<?> b) {
         double d1 = a.dist();
         double d2 = b.dist();
         return d1 < d2 ? -1 : (d1 > d2 ? 1 : 0);
      }
   }
}
