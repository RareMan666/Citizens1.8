package ch.ethz.globis.phtree;

import java.util.Arrays;

public class PhDistanceL implements PhDistance {
   public static final PhDistanceL THIS = new PhDistanceL();

   @Override
   public double dist(long[] v1, long[] v2) {
      double d = 0.0;

      for (int i = 0; i < v1.length; i++) {
         long dl = Math.subtractExact(v1[i], v2[i]);
         d += Math.multiplyExact(dl, dl);
      }

      return Math.sqrt(d);
   }

   @Override
   public void toMBB(double distance, long[] center, long[] outMin, long[] outMax) {
      for (int i = 0; i < center.length; i++) {
         outMin[i] = (long)(center[i] - distance);
         outMax[i] = (long)(center[i] + distance + 1.0);
      }
   }

   @Override
   public void knnCalcDistances(long[] kNNCenter, long[] prefix, int bitsToIgnore, double[] outDistances) {
      long maskSingleBit = 1L << bitsToIgnore - 1;
      if (maskSingleBit >= 0L) {
         long maskPrefix = -1L << bitsToIgnore;
         long maskPostFix = ~maskPrefix >> 1;

         for (int i = 0; i < prefix.length; i++) {
            long nodeCenter = prefix[i] & maskPrefix;
            boolean isLarger = kNNCenter[i] > (nodeCenter | maskPostFix);
            nodeCenter |= isLarger ? maskPostFix : maskSingleBit;
            double dist = nodeCenter - kNNCenter[i];
            outDistances[i] = dist * dist;
         }

         Arrays.sort(outDistances);

         for (int i = 1; i < outDistances.length; i++) {
            outDistances[i] += outDistances[i - 1];
         }

         for (int i = 0; i < outDistances.length; i++) {
            outDistances[i] = Math.sqrt(outDistances[i]);
         }
      }
   }
}
