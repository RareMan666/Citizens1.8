package ch.ethz.globis.phtree.util;

import ch.ethz.globis.phtree.PhTreeHelper;
import ch.ethz.globis.phtree.util.unsynced.LongArrayOps;
import java.util.Arrays;

public class BitsLong extends LongArrayOps {
   public static final long[] EMPTY_LONG_ARRAY = new long[0];
   static final int UNIT_3 = 6;
   static final int UNIT_BITS = 64;
   private static final int UNIT_0x1F = 63;
   private static final long UNIT_0xFF = -1L;
   private static final long UNIT_0x8000 = Long.MIN_VALUE;
   private static final int BYTES_PER_UNIT = 8;
   static int statACreate = 0;
   static int statAExpand = 0;
   static int statATrim = 0;
   static int statOldRightShift = 0;
   static int statOldRightShiftTime = 0;
   public static final BitsLong.ArrayPool POOL = new BitsLong.ArrayPool(PhTreeHelper.ARRAY_POOLING_MAX_ARRAY_SIZE, PhTreeHelper.ARRAY_POOLING_POOL_SIZE);

   public static int calcArraySize(int nBits) {
      int arraySize = nBits + PhTreeHelper.ALLOC_BATCH_SIZE_LONG >>> 6;
      int size = PhTreeHelper.ALLOC_BATCH_SIZE;
      return arraySize / size * size;
   }

   public static long[] arrayExpand(long[] oldA, int newSizeBits) {
      long[] newA = POOL.getArray(calcArraySize(newSizeBits));
      if (newSizeBits > 0) {
         System.arraycopy(oldA, 0, newA, 0, oldA.length);
      }

      POOL.offer(oldA);
      statAExpand++;
      return newA;
   }

   public static long[] arrayCreate(int nBits) {
      long[] newA = POOL.getArray(calcArraySize(nBits));
      statACreate++;
      return newA;
   }

   public static long[] arrayReplace(long[] oldA, long[] newA) {
      POOL.offer(oldA);
      return newA;
   }

   public static long[] arrayClone(long[] oldA) {
      long[] newA = POOL.getArray(oldA.length);
      System.arraycopy(oldA, 0, newA, 0, oldA.length);
      statACreate++;
      return newA;
   }

   public static long[] arrayEnsureSize(long[] oldA, int requiredBits) {
      return isCapacitySufficient(oldA, requiredBits) ? oldA : arrayExpand(oldA, requiredBits);
   }

   public static boolean isCapacitySufficient(long[] a, int requiredBits) {
      return a.length * 64 >= requiredBits;
   }

   public static long[] arrayTrim(long[] oldA, int requiredBits) {
      int reqSize = calcArraySize(requiredBits);
      if (oldA.length == reqSize) {
         return oldA;
      } else if (reqSize == 0) {
         return EMPTY_LONG_ARRAY;
      } else {
         long[] newA = POOL.getArray(reqSize);
         System.arraycopy(oldA, 0, newA, 0, reqSize);
         POOL.offer(oldA);
         statATrim++;
         return newA;
      }
   }

   public static int arraySizeInByte(long[] ba) {
      return ba.length * 8;
   }

   public static int arraySizeInByte(int arrayLength) {
      return arrayLength * 8;
   }

   public static String toBinary(long l) {
      return toBinary(l, 64);
   }

   public static String toBinary(long l, int DEPTH) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < DEPTH; i++) {
         long mask = 1L << (int)(DEPTH - i - 1);
         if ((l & mask) != 0L) {
            sb.append("1");
         } else {
            sb.append("0");
         }

         if ((i + 1) % 8 == 0 && i + 1 < DEPTH) {
            sb.append('.');
         }

         mask >>>= 1;
      }

      return sb.toString();
   }

   public static String toBinary(long[] la, int DEPTH) {
      StringBuilder sb = new StringBuilder();

      for (long l : la) {
         sb.append(toBinary(l, DEPTH));
         sb.append(", ");
      }

      return sb.toString();
   }

   public static String toBinary(int[] la, int DEPTH) {
      StringBuilder sb = new StringBuilder();
      int[] var3 = la;
      int var4 = la.length;

      for (int var5 = 0; var5 < var4; var5++) {
         long l = var3[var5];
         sb.append(toBinary(l, DEPTH));
         sb.append(", ");
      }

      return sb.toString();
   }

   public static String toBinary(long[] ba) {
      StringBuilder sb = new StringBuilder();

      for (long l : ba) {
         sb.append(toBinary(l, 64));
         sb.append(", ");
      }

      return sb.toString();
   }

   public static String toBinary(double[] ba) {
      StringBuilder sb = new StringBuilder();

      for (double d : ba) {
         sb.append(toBinary(BitTools.toSortableLong(d), 64));
         sb.append(", ");
      }

      return sb.toString();
   }

   public static String getStats() {
      return "Array create: "
         + Bits.statACreate
         + "  exp:"
         + Bits.statAExpand
         + "  trm:"
         + Bits.statATrim
         + "  oldRS:"
         + Bits.statOldRightShift
         + " / "
         + Bits.statOldRightShiftTime;
   }

   public static class ArrayPool {
      private final int maxArraySize;
      private final int maxArrayCount;
      long[][][] pool;
      int[] poolSize;
      int[] poolStatsNew;

      ArrayPool(int maxArraySize, int maxArrayCount) {
         this.maxArraySize = maxArraySize;
         this.maxArrayCount = maxArrayCount;
         this.pool = new long[maxArraySize + 1][maxArrayCount][];
         this.poolSize = new int[maxArraySize + 1];
      }

      long[] getArray(int size) {
         if (size == 0) {
            return BitsLong.EMPTY_LONG_ARRAY;
         } else {
            if (PhTreeHelper.ARRAY_POOLING) {
               if (size > this.maxArraySize) {
                  return new long[size];
               }

               synchronized (this) {
                  int ps = this.poolSize[size];
                  if (ps > 0) {
                     this.poolSize[size]--;
                     long[] ret = this.pool[size][ps - 1];
                     Arrays.fill(ret, 0L);
                     return ret;
                  }
               }
            }

            return new long[size];
         }
      }

      void offer(long[] a) {
         if (PhTreeHelper.ARRAY_POOLING) {
            int size = a.length;
            if (size == 0 || size > this.maxArraySize) {
               return;
            }

            synchronized (this) {
               int ps = this.poolSize[size];
               if (ps < this.maxArrayCount) {
                  this.pool[size][ps] = a;
                  this.poolSize[size]++;
               }
            }
         }
      }

      public String print() {
         String r = "";
         int total = 0;

         for (int i = 0; i < this.poolSize.length; i++) {
            r = r + "" + i + ":" + this.poolSize[i] + " ";
            total += i * this.poolSize[i];
         }

         return r;
      }
   }
}
