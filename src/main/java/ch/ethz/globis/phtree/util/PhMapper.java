package ch.ethz.globis.phtree.util;

import ch.ethz.globis.phtree.PhEntry;
import java.io.Serializable;

@FunctionalInterface
public interface PhMapper<T, R> extends Serializable {
   long serialVersionUID = 1L;

   static <T> PhMapper<T, PhEntry<T>> PVENTRY() {
      return e -> e;
   }

   static <T, R> PhMapper<T, R> MAP(PhMapperKey<R> mapper) {
      return e -> mapper.map(e.getKey());
   }

   R map(PhEntry<T> var1);
}
