package ch.ethz.globis.phtree;

import java.io.Serializable;

public interface PhFilter extends Serializable {
   boolean isValid(long[] var1);

   boolean isValid(int var1, long[] var2);
}
