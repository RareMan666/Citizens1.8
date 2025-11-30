package ch.ethz.globis.phtree.v16hd;

import ch.ethz.globis.phtree.PhEntry;
import ch.ethz.globis.phtree.PhFilter;
import ch.ethz.globis.phtree.PhTree;
import ch.ethz.globis.phtree.util.unsynced.LongArrayOps;
import java.util.NoSuchElementException;

public final class PhIteratorFullNoGC<T> implements PhTree.PhExtent<T> {
   private final PhIteratorFullNoGC<T>.PhIteratorStack stack;
   private PhFilter checker;
   private final PhTree16HD<T> pht;
   private PhEntry<T> resultFree;
   private PhEntry<T> resultToReturn;
   private boolean isFinished = false;

   public PhIteratorFullNoGC(PhTree16HD<T> pht, PhFilter checker) {
      int dims = pht.getDim();
      this.checker = checker;
      this.stack = new PhIteratorFullNoGC.PhIteratorStack();
      this.pht = pht;
      this.resultFree = new PhEntry<>(new long[dims], null);
      this.resultToReturn = new PhEntry<>(new long[dims], null);
   }

   public PhIteratorFullNoGC<T> reset() {
      this.stack.size = 0;
      this.isFinished = false;
      if (this.pht.getRoot() == null) {
         this.isFinished = true;
         return this;
      } else {
         this.stack.prepareAndPush(this.pht.getRoot());
         this.findNextElement();
         return this;
      }
   }

   private void findNextElement() {
      PhEntry<T> result = this.resultFree;

      while (!this.stack.isEmpty()) {
         for (NodeIteratorFullNoGC<T> p = this.stack.peek(); p.increment(result); p = this.stack.prepareAndPush((Node)result.getNodeInternal())) {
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
      LongArrayOps.arraycopy(key, 0, ret, 0, key.length);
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
      return this.nextEntryReuse().getValue();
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

   private class PhIteratorStack {
      private final NodeIteratorFullNoGC<T>[] stack;
      private int size = 0;

      PhIteratorStack() {
         this.stack = new NodeIteratorFullNoGC[64];
      }

      public boolean isEmpty() {
         return this.size == 0;
      }

      public NodeIteratorFullNoGC<T> prepareAndPush(Node node) {
         NodeIteratorFullNoGC<T> ni = this.stack[this.size++];
         if (ni == null) {
            ni = new NodeIteratorFullNoGC<>();
            this.stack[this.size - 1] = ni;
         }

         ni.init(node, PhIteratorFullNoGC.this.checker);
         return ni;
      }

      public NodeIteratorFullNoGC<T> peek() {
         return this.stack[this.size - 1];
      }

      public NodeIteratorFullNoGC<T> pop() {
         return this.stack[--this.size];
      }
   }
}
