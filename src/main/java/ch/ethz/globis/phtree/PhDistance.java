package ch.ethz.globis.phtree;

public interface PhDistance {
   double dist(long[] var1, long[] var2);

   void toMBB(double var1, long[] var3, long[] var4, long[] var5);

   default void knnCalcDistances(long[] kNNCenter, long[] prefix, int bitsToIgnore, double[] outDistances) {
   }
}
