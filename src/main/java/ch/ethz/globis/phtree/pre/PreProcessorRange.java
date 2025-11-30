package ch.ethz.globis.phtree.pre;

public interface PreProcessorRange {
   void pre(long[] var1, long[] var2, long[] var3);

   void post(long[] var1, long[] var2, long[] var3);

   public static class Simple implements PreProcessorRange {
      @Override
      public void pre(long[] raw1, long[] raw2, long[] pre) {
         int pDIM = raw1.length;

         for (int d = 0; d < pDIM; d++) {
            pre[d] = raw1[d];
            pre[d + pDIM] = raw2[d];
         }
      }

      @Override
      public void post(long[] pre, long[] post1, long[] post2) {
         int pDIM = post1.length;

         for (int d = 0; d < pDIM; d++) {
            post1[d] = pre[d];
            post2[d] = pre[d + pDIM];
         }
      }
   }
}
