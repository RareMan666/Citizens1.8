package ch.ethz.globis.phtree;

import ch.ethz.globis.phtree.util.PhIteratorBase;
import ch.ethz.globis.phtree.util.PhMapper;
import ch.ethz.globis.phtree.util.PhTreeStats;
import ch.ethz.globis.phtree.v13.PhTree13;
import ch.ethz.globis.phtree.v16.PhTree16;
import ch.ethz.globis.phtree.v16hd.PhTree16HD;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public interface PhTree<T> {
   int size();

   PhTreeStats getStats();

   T put(long[] var1, T var2);

   boolean contains(long... var1);

   T get(long... var1);

   T remove(long... var1);

   String toStringPlain();

   String toStringTree();

   PhTree.PhExtent<T> queryExtent();

   PhTree.PhQuery<T> query(long[] var1, long[] var2);

   int getDim();

   int getBitDepth();

   PhTree.PhKnnQuery<T> nearestNeighbour(int var1, long... var2);

   PhTree.PhKnnQuery<T> nearestNeighbour(int var1, PhDistance var2, PhFilter var3, long... var4);

   PhRangeQuery<T> rangeQuery(double var1, long... var3);

   PhRangeQuery<T> rangeQuery(double var1, PhDistance var3, long... var4);

   T update(long[] var1, long[] var2);

   List<PhEntry<T>> queryAll(long[] var1, long[] var2);

   <R> List<R> queryAll(long[] var1, long[] var2, int var3, PhFilter var4, PhMapper<T, R> var5);

   static <T> PhTree<T> create(int dim) {
      if (dim > 60) {
         return new PhTree16HD<>(dim);
      } else {
         return (PhTree<T>)(dim >= 8 ? new PhTree16<>(dim) : new PhTree13<>(dim));
      }
   }

   static <T> PhTree<T> create(PhTreeConfig cfg) {
      if (cfg.getDim() > 60) {
         return new PhTree16HD<>(cfg);
      } else {
         return (PhTree<T>)(cfg.getDim() >= 8 ? new PhTree16<>(cfg) : new PhTree13<>(cfg));
      }
   }

   void clear();

   default T getOrDefault(long[] key, T defaultValue) {
      T t = this.get(key);
      return t == null ? defaultValue : t;
   }

   default T putIfAbsent(long[] key, T value) {
      throw new UnsupportedOperationException();
   }

   default boolean remove(long[] key, T value) {
      throw new UnsupportedOperationException();
   }

   default boolean replace(long[] key, T oldValue, T newValue) {
      throw new UnsupportedOperationException();
   }

   default T replace(long[] key, T value) {
      throw new UnsupportedOperationException();
   }

   default T computeIfAbsent(long[] key, Function<long[], ? extends T> mappingFunction) {
      throw new UnsupportedOperationException();
   }

   default T computeIfPresent(long[] key, BiFunction<long[], ? super T, ? extends T> remappingFunction) {
      throw new UnsupportedOperationException();
   }

   default T compute(long[] key, BiFunction<long[], ? super T, ? extends T> remappingFunction) {
      throw new UnsupportedOperationException();
   }

   public interface PhExtent<T> extends PhTree.PhIterator<T> {
      PhTree.PhExtent<T> reset();
   }

   public interface PhIterator<T> extends PhIteratorBase<T, PhEntry<T>> {
      long[] nextKey();

      PhEntry<T> nextEntryReuse();
   }

   public interface PhKnnQuery<T> extends PhIteratorBase<T, PhEntryDist<T>> {
      long[] nextKey();

      PhTree.PhKnnQuery<T> reset(int var1, PhDistance var2, long... var3);
   }

   public interface PhQuery<T> extends PhTree.PhIterator<T> {
      void reset(long[] var1, long[] var2);
   }
}
