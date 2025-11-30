package lib.trove.iterator;

public interface TIntObjectIterator<V> extends TAdvancingIterator {
   int key();

   V value();

   V setValue(V var1);
}
