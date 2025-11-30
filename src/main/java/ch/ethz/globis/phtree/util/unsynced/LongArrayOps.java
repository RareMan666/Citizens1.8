package ch.ethz.globis.phtree.util.unsynced;

import ch.ethz.globis.phtree.PhTreeHelper;
import ch.ethz.globis.phtree.util.BitTools;
import ch.ethz.globis.phtree.v16hd.BitsHD;

public class LongArrayOps {
   private static final int UNIT_3 = 6;
   private static final int UNIT_BITS = 64;
   private static final int UNIT_0x1F = 63;
   private static final long UNIT_0xFF = -1L;
   private static final long UNIT_0x8000 = Long.MIN_VALUE;
   private static final int BYTES_PER_UNIT = 8;

   public static long readArrayOLd(long[] ba, int offsetBit, int entryLen) {
      int pA = offsetBit >>> 6;
      long ret = ba[pA];
      int semiLocalEnd = (offsetBit & 63) + entryLen;
      if (semiLocalEnd <= 64) {
         ret >>>= 64 - semiLocalEnd;
      } else {
         semiLocalEnd -= 64;
         ret <<= semiLocalEnd;
         ret |= Long.rotateRight(ba[pA + 1], semiLocalEnd);
      }

      return entryLen == 64 ? ret : ret & ~(-1L << entryLen);
   }

   public static long readArray(long[] ba, int offsetBit, int entryLen) {
      if (entryLen == 0) {
         return 0L;
      } else {
         int pA = offsetBit >>> 6;
         int srcLocStart = offsetBit & 63;
         long mask1 = -1L >>> srcLocStart;
         long ret = ba[pA] & mask1;
         int srcLocalEnd = offsetBit + entryLen - 1 & 63;
         srcLocalEnd++;
         if (srcLocStart + entryLen > 64) {
            ret <<= srcLocalEnd;
            long mask2 = -1L >>> srcLocalEnd;
            ret |= Long.rotateLeft(ba[pA + 1] & ~mask2, srcLocalEnd);
         } else {
            ret >>>= 64 - srcLocalEnd;
         }

         return ret;
      }
   }

   public static void writeArray(long[] ba, int offsetBit, int entryLen, long val) {
      if (entryLen != 0) {
         int pA = offsetBit >>> 6;
         int startBit = offsetBit & 63;
         int endPos = offsetBit + entryLen - 1;
         int endBit = endPos & 63;
         endBit++;
         long mask1 = -1L >>> startBit;
         long mask2 = endBit == 64 ? 0L : -1L >>> endBit;
         if (endBit <= startBit) {
            ba[pA] &= ~mask1;
            ba[pA] |= val >>> offsetBit + entryLen & mask1;
            ba[pA + 1] = ba[pA + 1] & mask2;
            ba[pA + 1] = ba[pA + 1] | Long.rotateRight(val, endBit) & ~mask2;
         } else {
            long mask = mask1 & ~mask2;
            ba[pA] &= ~mask;
            ba[pA] |= val << 64 - endBit & mask;
         }
      }
   }

   public static void insertBits1(long[] ba, int start, int nBits) {
      if (nBits != 0) {
         long t1 = System.currentTimeMillis();
         int bitsToShift = ba.length * 64 - start - nBits;

         for (int i = 0; i < bitsToShift; i++) {
            int srcBit = ba.length * 64 - nBits - i - 1;
            int trgBit = ba.length * 64 - i - 1;
            setBit(ba, trgBit, getBit(ba, srcBit));
         }

         long t2 = System.currentTimeMillis();
      }
   }

   public static void insertBits(long[] ba, int start, int nBits) {
      if (nBits != 0 && start + nBits < ba.length * 64) {
         int srcByteStart = start >>> 6;
         int srcLocalStart = start & 63;
         int dstByteStart = start + nBits >>> 6;
         int dstLocalStart = start + nBits & 63;
         int localShift = nBits & 63;
         int nBytesShift = nBits >>> 6;
         if (localShift > 0) {
            for (int i = ba.length - 1; i > dstByteStart; i--) {
               ba[i] = ba[i - nBytesShift] >>> localShift | ba[i - nBytesShift - 1] << -localShift;
            }
         } else {
            for (int i = ba.length - 1; i > dstByteStart; i--) {
               ba[i] = ba[i - nBytesShift];
            }
         }

         long mask0 = -1L >>> dstLocalStart;
         if (dstLocalStart < srcLocalStart) {
            long buf1 = ba[srcByteStart + 1];
            ba[dstByteStart] = ba[dstByteStart] & ~mask0 | Long.rotateRight(ba[srcByteStart], localShift) & mask0;
            long mask1 = mask0 >>> -srcLocalStart;
            ba[dstByteStart] = ba[dstByteStart] & ~mask1 | buf1 >>> localShift & mask1;
         } else {
            ba[dstByteStart] = ba[dstByteStart] & ~mask0 | Long.rotateRight(ba[srcByteStart], localShift) & mask0;
         }
      }
   }

   public static void removeBits(long[] ba, int start, int nBits) {
      if (nBits != 0 && start + nBits < ba.length * 64) {
         int srcByteStart = start + nBits >>> 6;
         int srcLocalStart = start + nBits & 63;
         int dstByteStart = start >>> 6;
         int dstLocalStart = start & 63;
         int localShift = nBits & 63;
         long mask0 = -1L >>> dstLocalStart;
         if (dstLocalStart <= srcLocalStart) {
            ba[dstByteStart] = (ba[dstByteStart] & ~mask0 | Long.rotateLeft(ba[srcByteStart], localShift) & mask0) & -1L << localShift;
         } else {
            ba[dstByteStart] = ba[dstByteStart] & ~mask0 | Long.rotateLeft(ba[srcByteStart], localShift) & mask0;
            ba[++dstByteStart] = ba[srcByteStart] << localShift;
            ba[dstByteStart] &= -1L << 64 - dstLocalStart;
         }

         if (localShift > 0) {
            for (int i = srcByteStart + 1; i < ba.length; i++) {
               ba[dstByteStart] |= ba[i] >>> -localShift;
               ba[++dstByteStart] = ba[i] << localShift;
            }
         } else {
            for (int i = srcByteStart + 1; i < ba.length; i++) {
               ba[++dstByteStart] = ba[i];
            }
         }
      }
   }

   public static void copyBitsLeft(long[] src, int posSrc, long[] trg, int posTrg, int nBits) {
      if (nBits != 0) {
         int srcByteStart = posSrc >>> 6;
         int srcLocalStart = posSrc & 63;
         int dstByteStart = posTrg >>> 6;
         int dstLocalStart = posTrg & 63;
         if (srcLocalStart + nBits <= 64) {
            writeArray(trg, posTrg, nBits, src[srcByteStart] >>> 64 - nBits - srcLocalStart);
         } else if (dstLocalStart + nBits <= 64) {
            int lenSrc1 = 64 - srcLocalStart;
            writeArray(trg, posTrg, lenSrc1, src[srcByteStart]);
            writeArray(trg, posTrg + lenSrc1, nBits - lenSrc1, src[srcByteStart + 1] >>> 64 - nBits + lenSrc1);
         } else if (posSrc == posTrg) {
            if (srcLocalStart != 0) {
               long mask = -1L >>> srcLocalStart;
               trg[dstByteStart] = trg[dstByteStart] & ~mask | src[srcByteStart] & mask;
               dstByteStart++;
               srcByteStart++;
               nBits = nBits - 64 + srcLocalStart;
            }

            int byteLen = nBits >>> 6;
            System.arraycopy(src, srcByteStart, trg, dstByteStart, byteLen);
            int len2 = nBits & 63;
            if (len2 > 0) {
               long mask = -1L >>> len2;
               dstByteStart += byteLen;
               srcByteStart += byteLen;
               trg[dstByteStart] = trg[dstByteStart] & mask | src[srcByteStart] & ~mask;
            }
         } else {
            long mask0 = -1L >>> dstLocalStart;
            if (dstLocalStart < srcLocalStart) {
               int rotLeft = srcLocalStart - dstLocalStart;
               trg[dstByteStart] = trg[dstByteStart] & ~mask0 | Long.rotateLeft(src[srcByteStart], rotLeft) & mask0;
               srcByteStart++;
               int move = 64 - srcLocalStart;
               dstLocalStart += move;
               srcLocalStart = 0;
               posSrc += move;
               posTrg += move;
               nBits -= move;
               mask0 = -1L >>> dstLocalStart;
            }

            int rotRight = dstLocalStart - srcLocalStart;
            trg[dstByteStart] = trg[dstByteStart] & ~mask0 | Long.rotateRight(src[srcByteStart], rotRight) & mask0;
            dstByteStart++;
            int lastFullSrcByte = (posSrc + nBits >>> 6) - 1;

            long maskRotRight;
            for (maskRotRight = -1L >>> rotRight; srcByteStart < lastFullSrcByte; dstByteStart++) {
               trg[dstByteStart] = trg[dstByteStart] & maskRotRight | Long.rotateRight(src[srcByteStart], rotRight) & ~maskRotRight;
               trg[dstByteStart] = trg[dstByteStart] & ~maskRotRight | Long.rotateRight(src[++srcByteStart], rotRight) & maskRotRight;
            }

            if (dstByteStart < trg.length) {
               int dstLocalEnd = posTrg + nBits;
               if (srcByteStart > lastFullSrcByte) {
                  long maskEnd = -1L >>> (dstLocalEnd & 63);
                  trg[dstByteStart] = trg[dstByteStart] & maskEnd | Long.rotateRight(src[srcByteStart], rotRight) & ~maskEnd;
               } else {
                  trg[dstByteStart] = trg[dstByteStart] & maskRotRight | Long.rotateRight(src[srcByteStart], rotRight) & ~maskRotRight;
                  if (++srcByteStart * 64 <= posSrc + nBits - 1) {
                     long maskEnd = -1L >>> (dstLocalEnd & 63);
                     if (dstByteStart < dstLocalEnd - 1 >>> 6) {
                        trg[dstByteStart] = trg[dstByteStart] & ~maskRotRight | Long.rotateRight(src[srcByteStart], rotRight) & maskRotRight;
                        trg[++dstByteStart] = trg[dstByteStart] & maskEnd | Long.rotateRight(src[srcByteStart], rotRight) & ~maskEnd;
                     } else if (maskEnd != -1L) {
                        long maskEnd2 = ~maskEnd & maskRotRight;
                        trg[dstByteStart] = trg[dstByteStart] & ~maskEnd2 | Long.rotateRight(src[srcByteStart], rotRight) & maskEnd2;
                     } else {
                        trg[dstByteStart] = trg[dstByteStart] & ~maskRotRight | Long.rotateRight(src[srcByteStart], rotRight) & maskRotRight;
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean getBit(long[] ba, int posBit) {
      int pA = posBit >>> 6;
      posBit &= 63;
      return (ba[pA] & Long.MIN_VALUE >>> posBit) != 0L;
   }

   public static long getBit01(long[] ba, int posBit) {
      int pA = posBit >>> 6;
      posBit &= 63;
      return (ba[pA] & Long.MIN_VALUE >>> posBit) != 0L ? 1L : 0L;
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

   public static int findNext1Bit(long[] ba, int posBitStart, int posBitMax) {
      int pA = posBitStart >>> 6;
      int posInSlot = posBitStart & 63;
      long x = ba[pA] << posInSlot;
      if (x != 0L) {
         return Long.numberOfLeadingZeros(x) + posInSlot;
      } else {
         int pAMax = posBitMax >>> 6;

         do {
            pA++;
         } while (ba[pA] == 0L && pA < pAMax);

         int lz = Long.numberOfLeadingZeros(ba[pA]);
         int newPos = pA * 64 + lz;
         return newPos <= posBitMax ? newPos : -1;
      }
   }

   public static int binarySearch(long[] ba, int startBit, int nEntries, long key, int keyWidth, int valueWidth) {
      int entryWidth = keyWidth + valueWidth;
      int min = 0;
      int max = nEntries - 1;

      while (min <= max) {
         int mid = min + max >>> 1;
         long midKey = readArray(ba, mid * entryWidth + startBit, keyWidth);
         if (midKey < key) {
            min = mid + 1;
         } else {
            if (midKey <= key) {
               return mid;
            }

            max = mid - 1;
         }
      }

      return -(min + 1);
   }

   public static boolean hasConflictingBits(long v1, long v2, int rangeMax) {
      int rmMod64 = BitsHD.mod64(rangeMax);
      long mask = rmMod64 == 63 ? -1L : ~(-1L << rmMod64 + 1);
      long x = (v1 ^ v2) & mask;
      return x != 0L;
   }

   public static int getMaxConflictingBits(long v1, long v2, int rangeMax) {
      int rmMod64 = BitsHD.mod64(rangeMax);
      long mask = rmMod64 == 63 ? -1L : ~(-1L << rmMod64 + 1);
      long x = (v1 ^ v2) & mask;
      return 64 - Long.numberOfLeadingZeros(x);
   }

   public static int getMaxConflictingBits(long v1, long v2, int rangeMin, int rangeMax) {
      int rmMod64 = BitsHD.mod64(rangeMax);
      long mask = rmMod64 == 63 ? -1L : ~(-1L << rmMod64 + 1);
      long x = (v1 ^ v2) & mask;
      int cb = 64 - Long.numberOfLeadingZeros(x);
      return cb > rangeMin ? cb : 0;
   }

   public static boolean hasConflictingBits(long v1, long v2, int rangeMin, int rangeMax) {
      int rmMod64 = BitsHD.mod64(rangeMax);
      long mask = rmMod64 == 63 ? -1L : ~(-1L << rmMod64 + 1);
      long x = (v1 ^ v2) & mask;
      int cb = 64 - Long.numberOfLeadingZeros(x);
      return cb > rangeMin;
   }

   public static boolean checkRange(long[] candidate, long[] rangeMin, long[] rangeMax) {
      for (int i = 0; i < candidate.length; i++) {
         long k = candidate[i];
         if (k < rangeMin[i] || k > rangeMax[i]) {
            return false;
         }
      }

      return true;
   }

   public static boolean checkPrefix(long[] v1, long[] v2, int bitsToIgnore) {
      if (bitsToIgnore == 64) {
         return true;
      } else {
         long mask = -1L << bitsToIgnore;

         for (int i = 0; i < v1.length; i++) {
            if (((v1[i] ^ v2[i]) & mask) != 0L) {
               return false;
            }
         }

         return true;
      }
   }

   public static int calcArraySize(int nBits) {
      int arraySize = nBits + PhTreeHelper.ALLOC_BATCH_SIZE_LONG >>> 6;
      int size = PhTreeHelper.ALLOC_BATCH_SIZE;
      return arraySize / size * size;
   }

   public static int arraySizeInByte(long[] ba) {
      return ba.length * 8;
   }

   public static int arraySizeInByte(int arrayLength) {
      return arrayLength * 8;
   }

   public static void arraycopy(long[] src, int srcPos, long[] dst, int dstPos, int len) {
      if (len < 10) {
         for (int i = 0; i < len; i++) {
            dst[dstPos + i] = src[srcPos + i];
         }
      } else {
         System.arraycopy(src, srcPos, dst, dstPos, len);
      }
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
}
