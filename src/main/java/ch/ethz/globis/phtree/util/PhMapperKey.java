package ch.ethz.globis.phtree.util;

import java.io.Serializable;

@FunctionalInterface
public interface PhMapperKey<R> extends Serializable {
   long serialVersionUID = 1L;

   static PhMapperKey<long[]> LONG_ARRAY() {
      return point -> point;
   }

   static PhMapperKey<double[]> DOUBLE_ARRAY() {
      return point -> toDouble(point);
   }

   R map(long[] var1);

   static double[] toDouble(long[] point) {
      double[] d = new double[point.length];

      for (int i = 0; i < d.length; i++) {
         d[i] = BitTools.toDouble(point[i]);
      }

      return d;
   }
}
