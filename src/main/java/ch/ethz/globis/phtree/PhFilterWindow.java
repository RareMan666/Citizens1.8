package ch.ethz.globis.phtree;

public class PhFilterWindow implements PhFilter {
   private static final long serialVersionUID = 1L;
   private long[] min;
   private long[] max;

   public void set(long[] min, long[] max) {
      this.min = min;
      this.max = max;
   }

   @Override
   public boolean isValid(long[] key) {
      for (int i = 0; i < key.length; i++) {
         if (key[i] < this.min[i] || key[i] > this.max[i]) {
            return false;
         }
      }

      return true;
   }

   @Override
   public boolean isValid(int bitsToIgnore, long[] key) {
      long compMask = bitsToIgnore == 64 ? 0L : -1L << bitsToIgnore;

      for (int dim = 0; dim < key.length; dim++) {
         long in = key[dim] & compMask;
         if (in > this.max[dim] || in < (this.min[dim] & compMask)) {
            return false;
         }
      }

      return true;
   }
}
