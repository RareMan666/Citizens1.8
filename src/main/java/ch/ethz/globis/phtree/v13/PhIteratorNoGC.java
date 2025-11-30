package ch.ethz.globis.phtree.v13;

import ch.ethz.globis.phtree.PhEntry;
import ch.ethz.globis.phtree.PhFilter;
import ch.ethz.globis.phtree.PhTree;
import ch.ethz.globis.phtree.PhTreeHelper;
import java.util.NoSuchElementException;

public final class PhIteratorNoGC<T> implements PhTree.PhQuery<T> {
   private final int dims;
   private final PhIteratorNoGC<T>.PhIteratorStack stack;
   private final long[] valTemplate;
   private long[] rangeMin;
   private long[] rangeMax;
   private PhFilter checker;
   private final PhTree13<T> pht;
   private PhEntry<T> resultFree;
   private PhEntry<T> resultToReturn;
   private boolean isFinished = false;

   public PhIteratorNoGC(PhTree13<T> pht, PhFilter checker) {
      this.dims = pht.getDim();
      this.checker = checker;
      this.stack = new PhIteratorNoGC.PhIteratorStack();
      this.valTemplate = new long[this.dims];
      this.pht = pht;
      this.resultFree = new PhEntry<>(new long[this.dims], null);
      this.resultToReturn = new PhEntry<>(new long[this.dims], null);
   }

   @Override
   public void reset(long[] rangeMin, long[] rangeMax) {
      this.rangeMin = rangeMin;
      this.rangeMax = rangeMax;
      this.stack.size = 0;
      this.isFinished = false;
      if (this.pht.getRoot() == null) {
         this.isFinished = true;
      } else {
         this.stack.prepareAndPush(this.pht.getRoot());
         this.findNextElement();
      }
   }

   private void findNextElement() {
      PhEntry<T> result = this.resultFree;

      while (!this.stack.isEmpty()) {
         for (NodeIteratorNoGC<T> p = this.stack.peek(); p.increment(result); p = this.stack.prepareAndPush((Node)result.getNodeInternal())) {
            if (!result.hasNodeInternal()) {
               this.resultFree = this.resultToReturn;
               this.resultToReturn = result;
               return;
            }
         }

         this.stack.pop();
      }

      this.isFinished = true;
   }

   @Override
   public long[] nextKey() {
      long[] key = this.nextEntryReuse().getKey();
      long[] ret = new long[key.length];
      if (this.dims > 10) {
         System.arraycopy(key, 0, ret, 0, key.length);
      } else {
         for (int i = 0; i < key.length; i++) {
            ret[i] = key[i];
         }
      }

      return ret;
   }

   @Override
   public T nextValue() {
      return this.nextEntryReuse().getValue();
   }

   @Override
   public boolean hasNext() {
      return !this.isFinished;
   }

   public PhEntry<T> nextEntry() {
      return new PhEntry<>(this.nextEntryReuse());
   }

   @Override
   public T next() {
      T v = this.nextEntryReuse().getValue();
      return v == PhTreeHelper.NULL ? null : v;
   }

   @Override
   public PhEntry<T> nextEntryReuse() {
      if (this.isFinished) {
         throw new NoSuchElementException();
      } else {
         PhEntry<T> ret = this.resultToReturn;
         this.findNextElement();
         return ret;
      }
   }

   @Override
   public void remove() {
      throw new UnsupportedOperationException();
   }

   public void adjustMinMax() {
      while (this.stack.size > 1 && !this.stack.peek().verifyMinMax()) {
         this.stack.pop();
      }

      if (this.checker != null) {
         while (!this.stack.isEmpty() && !this.checker.isValid(this.stack.peek().node().getPostLen() + 1, this.valTemplate)) {
            this.stack.pop();
         }
      }

      while (!this.stack.isEmpty() && !this.stack.peek().adjustMinMax(this.rangeMin, this.rangeMax)) {
         this.stack.pop();
      }
   }

   private class PhIteratorStack {
      private final NodeIteratorNoGC<T>[] stack;
      private int size = 0;

      PhIteratorStack() {
         this.stack = new NodeIteratorNoGC[64];
      }

      public boolean isEmpty() {
         return this.size == 0;
      }

      public NodeIteratorNoGC<T> prepareAndPush(Node node) {
         NodeIteratorNoGC<T> ni = this.stack[this.size++];
         if (ni == null) {
            ni = new NodeIteratorNoGC<>(PhIteratorNoGC.this.dims, PhIteratorNoGC.this.valTemplate);
            this.stack[this.size - 1] = ni;
         }

         ni.init(PhIteratorNoGC.this.rangeMin, PhIteratorNoGC.this.rangeMax, node, PhIteratorNoGC.this.checker);
         return ni;
      }

      public NodeIteratorNoGC<T> peek() {
         return this.stack[this.size - 1];
      }

      public NodeIteratorNoGC<T> pop() {
         return this.stack[--this.size];
      }
   }
}
