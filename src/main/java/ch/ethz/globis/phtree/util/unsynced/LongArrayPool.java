package ch.ethz.globis.phtree.util.unsynced;

import ch.ethz.globis.phtree.PhTreeHelper;
import java.util.Arrays;

public class LongArrayPool {
   private static final long[] EMPTY_LONG_ARRAY = new long[0];
   private static final int UNIT_3 = 6;
   private static final int UNIT_BITS = 64;
   private final int maxArraySize;
   private final int maxArrayCount;
   private long[][][] pool;
   private int[] poolSize;
   private int[] poolStatsNew;

   public static LongArrayPool create() {
      return PhTreeHelper.ARRAY_POOLING
         ? new LongArrayPool(PhTreeHelper.ARRAY_POOLING_MAX_ARRAY_SIZE, PhTreeHelper.ARRAY_POOLING_POOL_SIZE)
         : new LongArrayPool(0, 0);
   }

   public static LongArrayPool create(int maxArraySize, int maxArrayCount) {
      return PhTreeHelper.ARRAY_POOLING ? new LongArrayPool(maxArraySize, maxArrayCount) : new LongArrayPool(0, 0);
   }

   private LongArrayPool(int maxArraySize, int maxArrayCount) {
      this.maxArraySize = maxArraySize;
      this.maxArrayCount = maxArrayCount;
      this.pool = new long[maxArraySize + 1][maxArrayCount][];
      this.poolSize = new int[maxArraySize + 1];
   }

   public long[] getArray(int size) {
      if (size == 0) {
         return EMPTY_LONG_ARRAY;
      } else if (size > this.maxArraySize) {
         return new long[size];
      } else {
         int ps = this.poolSize[size];
         if (ps > 0) {
            this.poolSize[size]--;
            long[] ret = this.pool[size][ps - 1];
            Arrays.fill(ret, 0L);
            return ret;
         } else {
            return new long[size];
         }
      }
   }

   public void offer(long[] a) {
      int size = a.length;
      if (size != 0 && size <= this.maxArraySize) {
         int ps = this.poolSize[size];
         if (ps < this.maxArrayCount) {
            this.pool[size][ps] = a;
            this.poolSize[size]++;
         }
      }
   }

   public static int calcArraySize(int nBits) {
      int arraySize = nBits + PhTreeHelper.ALLOC_BATCH_SIZE_LONG >>> 6;
      int size = PhTreeHelper.ALLOC_BATCH_SIZE;
      return arraySize / size * size;
   }

   public long[] arrayExpand(long[] oldA, int newSizeBits) {
      long[] newA = this.getArray(calcArraySize(newSizeBits));
      if (newSizeBits > 0) {
         System.arraycopy(oldA, 0, newA, 0, oldA.length);
      }

      this.offer(oldA);
      return newA;
   }

   public long[] arrayCreate(int nBits) {
      return this.getArray(calcArraySize(nBits));
   }

   public long[] arrayReplace(long[] oldA, long[] newA) {
      this.offer(oldA);
      return newA;
   }

   public long[] arrayClone(long[] oldA) {
      long[] newA = this.getArray(oldA.length);
      System.arraycopy(oldA, 0, newA, 0, oldA.length);
      return newA;
   }

   public long[] arrayEnsureSize(long[] oldA, int requiredBits) {
      return this.isCapacitySufficient(oldA, requiredBits) ? oldA : this.arrayExpand(oldA, requiredBits);
   }

   private boolean isCapacitySufficient(long[] a, int requiredBits) {
      return a.length * 64 >= requiredBits;
   }

   public long[] arrayTrim(long[] oldA, int requiredBits) {
      int reqSize = calcArraySize(requiredBits);
      if (oldA.length == reqSize) {
         return oldA;
      } else if (reqSize == 0) {
         return EMPTY_LONG_ARRAY;
      } else {
         long[] newA = this.getArray(reqSize);
         System.arraycopy(oldA, 0, newA, 0, reqSize);
         this.offer(oldA);
         return newA;
      }
   }
}
