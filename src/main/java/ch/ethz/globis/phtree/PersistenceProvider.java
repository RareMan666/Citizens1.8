package ch.ethz.globis.phtree;

import java.io.Externalizable;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;

public interface PersistenceProvider {
   PersistenceProvider NONE = new PersistenceProvider.PersistenceProviderNone();

   Object loadNode(Object var1);

   Object registerNode(Externalizable var1);

   void updateNode(Externalizable var1);

   String getDescription();

   int statsGetPageReads();

   int statsGetPageWrites();

   void statsReset();

   void writeTree(PhTree<?> var1, int var2);

   void updateTree(PhTree<?> var1, int var2, int var3, Object var4);

   <T> PhTree<T> loadTree();

   void flush();

   static void write(Object[] values, ObjectOutput out) throws IOException {
      out.writeShort(values.length);

      for (int i = 0; i < values.length; i++) {
         Object v = values[i];
         int vi = v != null ? (Integer)v : -1;
         out.writeInt(vi);
      }
   }

   static Object[] read(ObjectInput in) throws IOException {
      int size = in.readShort();
      Object[] ret = new Object[size];

      for (int i = 0; i < size; i++) {
         int vi = in.readInt();
         ret[i] = vi == -1 ? null : vi;
      }

      return ret;
   }

   public static class PersistenceProviderNone implements PersistenceProvider {
      private PhTree<?> tree;

      @Override
      public Object registerNode(Externalizable o) {
         return o;
      }

      @Override
      public Object loadNode(Object o) {
         return o;
      }

      @Override
      public void updateNode(Externalizable o) {
      }

      @Override
      public String getDescription() {
         return "NONE";
      }

      @Override
      public int statsGetPageReads() {
         return -1;
      }

      @Override
      public int statsGetPageWrites() {
         return -1;
      }

      @Override
      public void statsReset() {
      }

      @Override
      public void writeTree(PhTree<?> tree, int dims) {
         this.tree = tree;
      }

      @Override
      public void updateTree(PhTree<?> tree, int dims, int nEntries, Object rootId) {
         this.tree = tree;
      }

      @Override
      public <T> PhTree<T> loadTree() {
         return (PhTree<T>)this.tree;
      }

      @Override
      public void flush() {
      }
   }
}
