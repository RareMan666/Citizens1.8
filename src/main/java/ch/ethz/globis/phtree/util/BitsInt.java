package ch.ethz.globis.phtree.util;

public class BitsInt {
   static final int UNIT_3 = 5;
   static final int UNIT_BITS = 32;
   private static final int UNIT_0x1F = 31;
   private static final long UNIT_0xFF = 4294967295L;
   private static final long UNIT_0xFF00 = -4294967296L;
   private static final int BYTES_PER_UNIT = 4;
   static int statACreate = 0;
   static int statAExpand = 0;
   static int statATrim = 0;
   static int statOldRightShift = 0;
   static int statOldRightShiftTime = 0;

   public static long readArray(int[] ba, int offsetBit, int entryLen) {
      int pA = offsetBit >>> 5;
      long ret = ba[pA] & 4294967295L;
      int semiLocalEnd = (offsetBit & 31) + entryLen;
      if (semiLocalEnd <= 32) {
         ret >>>= 32 - semiLocalEnd;
      } else {
         semiLocalEnd -= 32;
         ret <<= 32;
         ret |= ba[pA + 1] & 4294967295L;
         if (semiLocalEnd <= 32) {
            ret >>>= 32 - semiLocalEnd;
         } else {
            semiLocalEnd -= 32;
            int buf = ba[pA + 2] >>> 32 - semiLocalEnd;
            ret <<= semiLocalEnd;
            ret |= buf & 4294967295L;
         }
      }

      return ret & ~(-1L << entryLen);
   }

   public static void writeArray(int[] ba, int offsetBit, int entryLen, long val) {
      int pA = offsetBit >>> 5;
      int startBit = 32 - (offsetBit & 31);

      for (int bitsWritten = 0; bitsWritten < entryLen; pA++) {
         long eraseMask = (1L << startBit) - 1L;
         int bitsToWrite = startBit;
         if (bitsWritten + startBit > entryLen) {
            int bitsToIgnore = bitsWritten + startBit - entryLen;
            long mask2 = (1L << bitsToIgnore) - 1L;
            eraseMask &= ~mask2;
            bitsToWrite = startBit - bitsToIgnore;
         }

         ba[pA] = (int)(ba[pA] & ~eraseMask);
         int toShift = entryLen - (bitsWritten + startBit);
         long infTemp = toShift > 0 ? val >>> toShift : val << -toShift;
         long maskToCutOfHeadingBits = (1L << startBit) - 1L;
         infTemp &= maskToCutOfHeadingBits;
         ba[pA] = (int)(ba[pA] | infTemp);
         bitsWritten += bitsToWrite;
         startBit = 32;
      }
   }

   public static void insertBits1(int[] ba, int start, int nBits) {
      if (nBits != 0) {
         statOldRightShift++;
         long t1 = System.currentTimeMillis();
         int bitsToShift = ba.length * 32 - start - nBits;

         for (int i = 0; i < bitsToShift; i++) {
            int srcBit = ba.length * 32 - nBits - i - 1;
            int trgBit = ba.length * 32 - i - 1;
            setBit(ba, trgBit, getBit(ba, srcBit));
         }

         long t2 = System.currentTimeMillis();
         statOldRightShiftTime = (int)(statOldRightShiftTime + (t2 - t1));
      }
   }

   public static void insertBits(int[] ba, int start, int nBits) {
      if (nBits != 0 && start + nBits < ba.length * 32) {
         int srcByteStart = start >>> 5;
         int srcLocalStart = start & 31;
         int dstByteStart = start + nBits >>> 5;
         int dstLocalStart = start + nBits & 31;
         int localShift = nBits & 31;
         int nBytesShift = nBits >>> 5;
         if (localShift > 0) {
            for (int i = ba.length - 1; i > dstByteStart; i--) {
               ba[i] = ba[i - nBytesShift] >>> localShift | ba[i - nBytesShift - 1] << -localShift;
            }
         } else {
            for (int i = ba.length - 1; i > dstByteStart; i--) {
               ba[i] = ba[i - nBytesShift];
            }
         }

         int mask0 = (int)(4294967295L >>> dstLocalStart);
         if (dstLocalStart < srcLocalStart) {
            int buf1 = ba[srcByteStart + 1];
            ba[dstByteStart] = ba[dstByteStart] & ~mask0 | Integer.rotateRight(ba[srcByteStart], localShift) & mask0;
            int mask1 = mask0 >>> -srcLocalStart;
            ba[dstByteStart] = ba[dstByteStart] & ~mask1 | buf1 >>> localShift & mask1;
         } else {
            ba[dstByteStart] = ba[dstByteStart] & ~mask0 | Integer.rotateRight(ba[srcByteStart], localShift) & mask0;
         }
      }
   }

   public static void insertBits0(int[] ba, int start, int nBits) {
      if (nBits != 0) {
         statOldRightShift++;
         long t1 = System.currentTimeMillis();
         int nBytes = (int)Math.ceil(nBits / 32.0);
         int startByte = start >> 5;
         int bytesToCopy = ba.length - (startByte + nBytes);
         int tmp = ba[ba.length - nBytes];
         if (bytesToCopy != 0) {
            System.arraycopy(ba, startByte, ba, startByte + nBytes, bytesToCopy);
            int nBitsToMoveLeft = nBytes * 32 - nBits;
            removeBits(ba, start + nBits, nBitsToMoveLeft);
            int offs = 32 - nBitsToMoveLeft;
            copyBitsLeft(new int[]{tmp}, 0, ba, (ba.length - 1) * 32 + offs, nBitsToMoveLeft);
         } else {
            int offsTmp = start & 31;
            if (start + nBits < ba.length * 32) {
               int offsTrg = start + nBits & 31;
               int len = 32 - offsTrg;
               copyBitsLeft(new int[]{tmp}, offsTmp, ba, (ba.length - 1) * 32 + offsTrg, len);
            }
         }

         long t2 = System.currentTimeMillis();
         statOldRightShiftTime = (int)(statOldRightShiftTime + (t2 - t1));
      }
   }

   public static void removeBits0(int[] ba, int start, int nBits) {
      if (nBits != 0) {
         copyBitsLeft(ba, start + nBits, ba, start, ba.length * 32 - start - nBits);
      }
   }

   public static void removeBits(int[] ba, int start, int nBits) {
      if (nBits != 0 && start + nBits < ba.length * 32) {
         int srcByteStart = start + nBits >>> 5;
         int srcLocalStart = start + nBits & 31;
         int dstByteStart = start >>> 5;
         int dstLocalStart = start & 31;
         int localShift = nBits & 31;
         int mask0 = (int)(4294967295L >>> dstLocalStart);
         if (dstLocalStart <= srcLocalStart) {
            ba[dstByteStart] = (ba[dstByteStart] & ~mask0 | Integer.rotateLeft(ba[srcByteStart], localShift) & mask0) & (int)(4294967295L << localShift);
         } else {
            ba[dstByteStart] = ba[dstByteStart] & ~mask0 | Integer.rotateLeft(ba[srcByteStart], localShift) & mask0;
            ba[++dstByteStart] = ba[srcByteStart] << localShift;
            ba[dstByteStart] = (int)(ba[dstByteStart] & 4294967295L << 32 - dstLocalStart);
         }

         if (localShift > 0) {
            for (int i = srcByteStart + 1; i < ba.length; i++) {
               ba[dstByteStart] |= ba[i] >>> -localShift;
               ba[++dstByteStart] = ba[i] << localShift;
            }
         } else {
            for (int i = srcByteStart + 1; i < ba.length; i++) {
               ba[++dstByteStart] = ba[i] << localShift;
            }
         }
      }
   }

   public static void copyBitsLeft1(int[] src, int posSrc, int[] dst, int posDst, int len) {
      if (len != 0) {
         if (posSrc < posDst) {
            copyBitsLeft1(src, posSrc, dst, posDst, len);
         } else {
            int srcByteStart = posSrc >>> 5;
            int srcByteEnd = posSrc + len - 1 >>> 5;
            int srcLocalStart = posSrc & 31;
            int dstByteStart = posDst >>> 5;
            int dstLocalStart = posDst & 31;
            int localShift = posSrc - posDst & 31;
            int mask0 = (int)(4294967295L >>> dstLocalStart);
            int buf0 = src[srcByteStart];
            if (dstLocalStart <= srcLocalStart) {
               if (dstLocalStart + len < 32) {
                  throw new UnsupportedOperationException();
               }

               dst[dstByteStart] &= ~mask0;
               dst[dstByteStart] |= Integer.rotateLeft(buf0, localShift) & mask0;
               dst[dstByteStart] = (int)(dst[dstByteStart] & 4294967295L << localShift);
            } else {
               dst[dstByteStart] &= ~mask0;
               dst[dstByteStart] |= Integer.rotateLeft(buf0, localShift) & mask0;
               dst[++dstByteStart] = buf0 << localShift;
               dst[dstByteStart] = (int)(dst[dstByteStart] & 4294967295L << 32 - dstLocalStart);
            }

            if (srcByteEnd > srcByteStart) {
               int rMask = (int)(4294967295L << localShift);

               for (int i = srcByteStart + 1; i < srcByteEnd; i++) {
                  dst[dstByteStart] |= Integer.rotateLeft(src[i], localShift) & ~rMask;
                  dst[++dstByteStart] = src[i] << localShift & rMask;
               }

               int srcLocalEnd = srcLocalStart + len & 31;
               int dstLocalEnd = dstLocalStart + len & 31;
               int buf1 = src[srcByteEnd];
               if (srcLocalEnd <= dstLocalEnd) {
                  int leftMask = (int)(dstLocalEnd == 0 ? 4294967295L : ~(4294967295L >>> dstLocalEnd));
                  int rightMask = (int)(4294967295L >>> dstLocalEnd - srcLocalEnd);
                  int maskPost = leftMask & rightMask;
                  if (localShift == 0) {
                     dstByteStart++;
                  }

                  dst[dstByteStart] &= ~maskPost;
                  dst[dstByteStart] |= Integer.rotateLeft(buf1, localShift) & maskPost;
                  dst[dstByteStart] = (int)(dst[dstByteStart] & 4294967295L << localShift);
               } else {
                  int leftMask = (int)(~(4294967295L >>> dstLocalEnd));
                  int rightMask = (int)(4294967295L >>> dstLocalEnd - srcLocalEnd + 32);
                  int shifted = Integer.rotateLeft(buf1, localShift);
                  dst[dstByteStart] &= ~rightMask;
                  dst[dstByteStart] |= shifted & rightMask;
                  dst[++dstByteStart] = dst[dstByteStart] & ~leftMask;
                  dst[dstByteStart] |= shifted & leftMask;
               }
            }
         }
      }
   }

   public static void copyBitsLeft(int[] param0, int param1, int[] param2, int param3, int param4) {
      // $VF: Couldn't be decompiled
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      // java.lang.IllegalStateException: No common supertype for ternary expression
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.FunctionExprent.getExprType(FunctionExprent.java:223)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.FunctionExprent.checkExprTypeBounds(FunctionExprent.java:371)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.checkTypeExpr(VarTypeProcessor.java:140)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.checkTypeExprent(VarTypeProcessor.java:121)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.lambda$processVarTypes$2(VarTypeProcessor.java:114)
      //   at org.jetbrains.java.decompiler.modules.decompiler.flow.DirectGraph.iterateExprents(DirectGraph.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.processVarTypes(VarTypeProcessor.java:114)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.calculateVarTypes(VarTypeProcessor.java:44)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarVersionsProcessor.setVarVersions(VarVersionsProcessor.java:68)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarProcessor.setVarVersions(VarProcessor.java:47)
      //   at org.jetbrains.java.decompiler.main.rels.MethodProcessor.codeToJava(MethodProcessor.java:302)
      //
      // Bytecode:
      // 000: iload 4
      // 002: ifne 006
      // 005: return
      // 006: lconst_0
      // 007: lstore 5
      // 009: iload 1
      // 00a: bipush 5
      // 00b: iushr
      // 00c: istore 7
      // 00e: bipush 32
      // 010: iload 1
      // 011: bipush 31
      // 013: iand
      // 014: isub
      // 015: istore 8
      // 017: iload 3
      // 018: bipush 5
      // 019: iushr
      // 01a: istore 9
      // 01c: iload 3
      // 01d: bipush 31
      // 01f: iand
      // 020: istore 10
      // 022: bipush 32
      // 024: iload 3
      // 025: bipush 31
      // 027: iand
      // 028: isub
      // 029: istore 11
      // 02b: bipush 0
      // 02c: istore 12
      // 02e: iload 4
      // 030: istore 13
      // 032: bipush 0
      // 033: istore 14
      // 035: bipush 0
      // 036: istore 15
      // 038: iload 8
      // 03a: bipush 32
      // 03c: if_icmpeq 078
      // 03f: lconst_1
      // 040: iload 8
      // 042: lshl
      // 043: lconst_1
      // 044: lsub
      // 045: lstore 16
      // 047: lload 5
      // 049: aload 0
      // 04a: iload 7
      // 04c: iaload
      // 04d: i2l
      // 04e: lload 16
      // 050: land
      // 051: lor
      // 052: lstore 5
      // 054: iload 8
      // 056: istore 12
      // 058: iload 8
      // 05a: istore 14
      // 05c: iinc 7 1
      // 05f: iload 14
      // 061: iload 13
      // 063: if_icmple 078
      // 066: lload 5
      // 068: iload 14
      // 06a: iload 13
      // 06c: isub
      // 06d: lushr
      // 06e: lstore 5
      // 070: iload 13
      // 072: istore 14
      // 074: iload 13
      // 076: istore 12
      // 078: lconst_1
      // 079: iload 11
      // 07b: lshl
      // 07c: lconst_1
      // 07d: lsub
      // 07e: lstore 16
      // 080: lload 16
      // 082: ldc2_w -1
      // 085: lxor
      // 086: lstore 16
      // 088: iload 11
      // 08a: iload 4
      // 08c: if_icmpge 094
      // 08f: iload 11
      // 091: goto 096
      // 094: iload 4
      // 096: istore 18
      // 098: bipush 0
      // 099: istore 19
      // 09b: bipush 0
      // 09c: istore 20
      // 09e: iload 19
      // 0a0: ifeq 0a8
      // 0a3: iload 20
      // 0a5: ifne 1c6
      // 0a8: iload 14
      // 0aa: iload 13
      // 0ac: if_icmpge 0fa
      // 0af: lload 5
      // 0b1: bipush 32
      // 0b3: lshl
      // 0b4: lstore 5
      // 0b6: lload 5
      // 0b8: aload 0
      // 0b9: iload 7
      // 0bb: iaload
      // 0bc: i2l
      // 0bd: ldc2_w 4294967295
      // 0c0: land
      // 0c1: lor
      // 0c2: lstore 5
      // 0c4: iinc 14 32
      // 0c7: iinc 12 32
      // 0ca: iload 14
      // 0cc: iload 13
      // 0ce: if_icmplt 0fd
      // 0d1: bipush 1
      // 0d2: istore 19
      // 0d4: iload 14
      // 0d6: iload 13
      // 0d8: if_icmple 0fd
      // 0db: iload 14
      // 0dd: iload 13
      // 0df: isub
      // 0e0: istore 21
      // 0e2: lload 5
      // 0e4: iload 21
      // 0e6: lushr
      // 0e7: lstore 5
      // 0e9: iload 14
      // 0eb: iload 21
      // 0ed: isub
      // 0ee: istore 14
      // 0f0: iload 12
      // 0f2: iload 21
      // 0f4: isub
      // 0f5: istore 12
      // 0f7: goto 0fd
      // 0fa: bipush 1
      // 0fb: istore 19
      // 0fd: iload 10
      // 0ff: iload 12
      // 101: iadd
      // 102: bipush 32
      // 104: if_icmpge 10a
      // 107: goto 1c6
      // 10a: lload 5
      // 10c: lstore 21
      // 10e: lload 21
      // 110: iload 12
      // 112: iload 18
      // 114: isub
      // 115: lushr
      // 116: lstore 21
      // 118: iload 18
      // 11a: iload 12
      // 11c: if_icmple 135
      // 11f: lload 5
      // 121: iload 18
      // 123: iload 12
      // 125: isub
      // 126: lshl
      // 127: lstore 21
      // 129: bipush -1
      // 12a: iload 18
      // 12c: iload 12
      // 12e: isub
      // 12f: ishl
      // 130: bipush -1
      // 131: ixor
      // 132: i2l
      // 133: lstore 16
      // 135: aload 2
      // 136: iload 9
      // 138: dup2
      // 139: iaload
      // 13a: i2l
      // 13b: lload 16
      // 13d: land
      // 13e: l2i
      // 13f: iastore
      // 140: lload 21
      // 142: ldc2_w 4294967295
      // 145: land
      // 146: lstore 21
      // 148: bipush 32
      // 14a: istore 11
      // 14c: aload 2
      // 14d: iload 9
      // 14f: dup2
      // 150: iaload
      // 151: i2l
      // 152: lload 21
      // 154: lor
      // 155: l2i
      // 156: iastore
      // 157: lconst_0
      // 158: lstore 16
      // 15a: iload 15
      // 15c: iload 18
      // 15e: iadd
      // 15f: istore 15
      // 161: iload 12
      // 163: iload 18
      // 165: isub
      // 166: istore 12
      // 168: bipush 32
      // 16a: istore 18
      // 16c: iload 12
      // 16e: bipush 32
      // 170: if_icmple 1b0
      // 173: iinc 9 1
      // 176: lload 5
      // 178: lstore 21
      // 17a: lload 21
      // 17c: iload 12
      // 17e: iload 18
      // 180: isub
      // 181: lushr
      // 182: lstore 21
      // 184: aload 2
      // 185: iload 9
      // 187: dup2
      // 188: iaload
      // 189: i2l
      // 18a: lload 16
      // 18c: land
      // 18d: l2i
      // 18e: iastore
      // 18f: lload 21
      // 191: ldc2_w 4294967295
      // 194: land
      // 195: lstore 21
      // 197: aload 2
      // 198: iload 9
      // 19a: dup2
      // 19b: iaload
      // 19c: i2l
      // 19d: lload 21
      // 19f: lor
      // 1a0: l2i
      // 1a1: iastore
      // 1a2: iload 15
      // 1a4: iload 18
      // 1a6: iadd
      // 1a7: istore 15
      // 1a9: iload 12
      // 1ab: iload 18
      // 1ad: isub
      // 1ae: istore 12
      // 1b0: iinc 7 1
      // 1b3: iinc 9 1
      // 1b6: iload 13
      // 1b8: iload 15
      // 1ba: isub
      // 1bb: bipush 32
      // 1bd: if_icmpgt 1c3
      // 1c0: bipush 1
      // 1c1: istore 20
      // 1c3: goto 09e
      // 1c6: iload 15
      // 1c8: iload 13
      // 1ca: if_icmpge 224
      // 1cd: iload 13
      // 1cf: iload 15
      // 1d1: isub
      // 1d2: istore 21
      // 1d4: iload 15
      // 1d6: ifne 1fc
      // 1d9: ldc2_w 4294967295
      // 1dc: iload 21
      // 1de: lushr
      // 1df: ldc2_w -4294967296
      // 1e2: lor
      // 1e3: lstore 16
      // 1e5: lload 16
      // 1e7: bipush 32
      // 1e9: iload 11
      // 1eb: isub
      // 1ec: lushr
      // 1ed: lstore 16
      // 1ef: lload 5
      // 1f1: iload 11
      // 1f3: iload 21
      // 1f5: isub
      // 1f6: lshl
      // 1f7: lstore 5
      // 1f9: goto 20e
      // 1fc: ldc2_w 4294967295
      // 1ff: iload 21
      // 201: lushr
      // 202: lstore 16
      // 204: lload 5
      // 206: bipush 32
      // 208: iload 21
      // 20a: isub
      // 20b: lshl
      // 20c: lstore 5
      // 20e: aload 2
      // 20f: iload 9
      // 211: dup2
      // 212: iaload
      // 213: i2l
      // 214: lload 16
      // 216: land
      // 217: l2i
      // 218: iastore
      // 219: aload 2
      // 21a: iload 9
      // 21c: dup2
      // 21d: iaload
      // 21e: i2l
      // 21f: lload 5
      // 221: lor
      // 222: l2i
      // 223: iastore
      // 224: return
   }

   public static boolean getBit(int[] ba, int posBit) {
      int pA = posBit >>> 5;
      posBit &= 31;
      return (ba[pA] & 1L << 31 - posBit) != 0L;
   }

   public static void setBit(int[] ba, int posBit, boolean b) {
      int pA = posBit >>> 5;
      posBit &= 31;
      if (b) {
         ba[pA] = (int)(ba[pA] | 1L << 31 - posBit);
      } else {
         ba[pA] = (int)(ba[pA] & ~(1L << 31 - posBit));
      }
   }

   public static int binarySearch(int[] ba, int startBit, int nEntries, long key, int keyWidth, int valueWidth) {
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

   public static int calcArraySize(int nBits) {
      int arraySize = nBits + 63 >>> 6;
      return arraySize << 1;
   }

   public static int[] arrayExpand(int[] oldA, int newSizeBits) {
      int[] newA = new int[calcArraySize(newSizeBits)];
      System.arraycopy(oldA, 0, newA, 0, oldA.length);
      return newA;
   }

   public static int[] arrayCreate(int nBits) {
      return new int[calcArraySize(nBits)];
   }

   public static int[] arrayEnsureSize(int[] oldA, int requiredBits) {
      return isCapacitySufficient(oldA, requiredBits) ? oldA : arrayExpand(oldA, requiredBits);
   }

   public static boolean isCapacitySufficient(int[] a, int requiredBits) {
      return a.length * 32 >= requiredBits;
   }

   public static int[] arrayTrim(int[] oldA, int requiredBits) {
      int reqSize = calcArraySize(requiredBits);
      if (oldA.length == reqSize) {
         return oldA;
      } else {
         int[] newA = new int[reqSize];
         System.arraycopy(oldA, 0, newA, 0, reqSize);
         return newA;
      }
   }

   public static int arraySizeInByte(int[] ba) {
      return ba.length * 4;
   }

   public static int arraySizeInByte(int arrayLength) {
      return arrayLength * 4;
   }

   public static String toBinary(long l) {
      return toBinary(l, 32);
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

   public static String toBinary(long[] la) {
      return toBinary(la, 64);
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

   public static String toBinary(int[] ba) {
      StringBuilder sb = new StringBuilder();

      for (int l : ba) {
         sb.append(toBinary(l, 32));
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
}
