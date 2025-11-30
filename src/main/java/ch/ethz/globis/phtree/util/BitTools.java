package ch.ethz.globis.phtree.util;

public class BitTools {
   public static long toSortableLong(double value) {
      long r = Double.doubleToRawLongBits(value);
      return r >= 0L ? r : r ^ Long.MAX_VALUE;
   }

   public static long toSortableLong(float value) {
      int r = Float.floatToRawIntBits(value);
      return r >= 0 ? r : r ^ Integer.MAX_VALUE;
   }

   public static double toDouble(long value) {
      return Double.longBitsToDouble(value >= 0.0 ? value : value ^ Long.MAX_VALUE);
   }

   public static float toFloat(long value) {
      int iVal = (int)value;
      return Float.intBitsToFloat(iVal >= 0.0 ? iVal : iVal ^ Integer.MAX_VALUE);
   }

   public static long[] toSortableLong(double[] value, long[] ret) {
      for (int i = 0; i < value.length; i++) {
         long r = Double.doubleToRawLongBits(value[i]);
         ret[i] = r >= 0L ? r : r ^ Long.MAX_VALUE;
      }

      return ret;
   }

   public static long[] toSortableLong(float[] value, long[] ret) {
      for (int i = 0; i < value.length; i++) {
         int r = Float.floatToRawIntBits(value[i]);
         ret[i] = r >= 0 ? r : r ^ Integer.MAX_VALUE;
      }

      return ret;
   }

   public static double[] toDouble(long[] value, double[] ret) {
      for (int i = 0; i < value.length; i++) {
         ret[i] = Double.longBitsToDouble(value[i] >= 0.0 ? value[i] : value[i] ^ Long.MAX_VALUE);
      }

      return ret;
   }

   public static float[] toFloat(long[] value, float[] ret) {
      for (int i = 0; i < value.length; i++) {
         int iVal = (int)value[i];
         ret[i] = Float.intBitsToFloat(iVal >= 0.0 ? iVal : iVal ^ Integer.MAX_VALUE);
      }

      return ret;
   }

   public static long toSortableLong(String s) {
      long n = 0L;

      int i;
      for (i = 0; i < 6 && i < s.length(); i++) {
         n |= (byte)s.charAt(i);
         n <<= 8;
      }

      while (i < 6) {
         n <<= 8;
         i++;
      }

      n <<= 8;
      return n | 65535 & s.hashCode();
   }

   public static long reverse(long l, int usedBits) {
      long r = Long.reverse(l);
      return r >>> 64 - usedBits;
   }

   public static void split(long toSplit, long[] trgV, int trg1, int trg2, int nBits) {
      long maskSrc = 1L << nBits - 1;
      long t1 = 0L;
      long t2 = 0L;

      for (int i = 0; i < nBits; i++) {
         if ((i & 1) == 0) {
            t1 <<= 1;
            if ((toSplit & maskSrc) != 0L) {
               t1 |= 1L;
            }
         } else {
            t2 <<= 1;
            if ((toSplit & maskSrc) != 0L) {
               t2 |= 1L;
            }
         }

         maskSrc >>>= 1;
      }

      trgV[trg1] = t1;
      trgV[trg2] = t2;
   }

   public static long merge(long[] srcV, int src1, int src2, int nBits) {
      long maskTrg = 1L;
      long v = 0L;
      long s1 = srcV[src1];
      long s2 = srcV[src2];

      for (int i = nBits - 1; i >= 0; i--) {
         if ((i & 1) == 0) {
            if ((s1 & 1L) == 1L) {
               v |= maskTrg;
            }

            s1 >>>= 1;
         } else {
            if ((s2 & 1L) == 1L) {
               v |= maskTrg;
            }

            s2 >>>= 1;
         }

         maskTrg <<= 1;
      }

      return v;
   }

   public static int[] merge(int nBitsPerValue, long[] src) {
      int intArrayLen = src.length * nBitsPerValue + 31 >>> 5;
      int[] trg = new int[intArrayLen];

      for (int j = 0; j < src.length; j++) {
         long maskSrc = 1L << nBitsPerValue - 1;

         for (int k = 0; k < nBitsPerValue; k++) {
            int posBit = k * src.length + j;
            boolean bit = (src[j] & maskSrc) != 0L;
            BitsInt.setBit(trg, posBit, bit);
            maskSrc >>>= 1;
         }
      }

      return trg;
   }

   public static long[] split(int dims, int nBitsPerValue, int[] toSplit) {
      long[] trg = new long[dims];
      long maskTrg = 1L << nBitsPerValue - 1;

      for (int k = 0; k < nBitsPerValue; k++) {
         for (int j = 0; j < trg.length; j++) {
            int posBit = k * trg.length + j;
            boolean bit = BitsInt.getBit(toSplit, posBit);
            if (bit) {
               trg[j] |= maskTrg;
            }
         }

         maskTrg >>>= 1;
      }

      return trg;
   }

   public static long[] mergeLong(int nBitsPerValue, long[] src) {
      int DIM = src.length;
      int intArrayLen = src.length * nBitsPerValue + 63 >>> 6;
      long[] trg = new long[intArrayLen];
      long maskSrc = 1L << nBitsPerValue - 1;
      long maskTrg = Long.MIN_VALUE;
      int srcPos = 0;
      int trgPos = 0;

      for (int j = 0; j < nBitsPerValue * DIM; j++) {
         if ((src[srcPos] & maskSrc) != 0L) {
            trg[trgPos] |= maskTrg;
         } else {
            trg[trgPos] &= ~maskTrg;
         }

         maskTrg >>>= 1;
         if (maskTrg == 0L) {
            maskTrg = Long.MIN_VALUE;
            trgPos++;
         }

         if (++srcPos == DIM) {
            srcPos = 0;
            maskSrc >>>= 1;
         }
      }

      return trg;
   }

   public static long[] splitLong(int dims, int nBitsPerValue, long[] toSplit) {
      long[] trg = new long[dims];
      long maskTrg = 1L << nBitsPerValue - 1;

      for (int k = 0; k < nBitsPerValue; k++) {
         for (int j = 0; j < trg.length; j++) {
            int posBit = k * trg.length + j;
            boolean bit = getBit(toSplit, posBit);
            if (bit) {
               trg[j] |= maskTrg;
            }
         }

         maskTrg >>>= 1;
      }

      return trg;
   }

   public static boolean getBit(long[] ba, int posBit) {
      int pA = posBit >>> 6;
      posBit &= 63;
      return (ba[pA] & Long.MIN_VALUE >>> posBit) != 0L;
   }

   public static void setBit(long[] ba, int posBit, boolean b) {
      int pA = posBit >>> 6;
      posBit &= 63;
      if (b) {
         ba[pA] |= Long.MIN_VALUE >>> posBit;
      } else {
         ba[pA] &= ~(Long.MIN_VALUE >>> posBit);
      }
   }

   public static boolean isBiggerZDominated(long[] v1, long[] v2, int startBit) {
      long domMask = 0L;

      for (int i = 0; i < v1.length; i++) {
         long diff = v1[i] ^ v2[i];
         if (diff != 0L) {
            if ((v2[i] & diff & ~domMask) != 0L) {
               return false;
            }

            domMask |= diff;
         }
      }

      return true;
   }
}
