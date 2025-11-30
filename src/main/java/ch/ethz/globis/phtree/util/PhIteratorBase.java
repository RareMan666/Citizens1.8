package ch.ethz.globis.phtree.util;

import java.util.Iterator;

public interface PhIteratorBase<V, E> extends Iterator<V> {
   V nextValue();

   E nextEntry();

   E nextEntryReuse();
}
