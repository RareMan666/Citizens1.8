package ch.ethz.globis.phtree.v16;

import ch.ethz.globis.phtree.PhDistance;
import ch.ethz.globis.phtree.PhDistanceL;
import ch.ethz.globis.phtree.PhEntry;
import ch.ethz.globis.phtree.PhFilter;
import ch.ethz.globis.phtree.PhFilterDistance;
import ch.ethz.globis.phtree.PhFilterWindow;
import ch.ethz.globis.phtree.PhRangeQuery;
import ch.ethz.globis.phtree.PhTree;
import ch.ethz.globis.phtree.PhTreeConfig;
import ch.ethz.globis.phtree.PhTreeHelper;
import ch.ethz.globis.phtree.util.PhMapper;
import ch.ethz.globis.phtree.util.PhTreeStats;
import ch.ethz.globis.phtree.util.StringBuilderLn;
import ch.ethz.globis.phtree.util.unsynced.LongArrayPool;
import ch.ethz.globis.phtree.util.unsynced.ObjectPool;
import ch.ethz.globis.phtree.v16.bst.BSTIteratorAll;
import ch.ethz.globis.phtree.v16.bst.BSTPool;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

public class PhTree16<T> implements PhTree<T> {
   public static final boolean HCI_ENABLED = true;
   static final int DEPTH_64 = 64;
   private static final int NO_INSERT_REQUIRED = Integer.MAX_VALUE;
   private final int maxLeafN;
   private final int maxInnerN;
   private final int dims;
   private int nEntries = 0;
   private Node root = null;
   private final ObjectPool<Node> nodePool;
   private final ObjectPool<PhTree16.UpdateInfo> uiPool;
   private final LongArrayPool bitPool;
   private final BSTPool bstPool;

   Node getRoot() {
      return this.root;
   }

   public PhTree16(int dim) {
      this.dims = dim;
      this.nodePool = ObjectPool.create(Node::new);
      this.uiPool = ObjectPool.create(PhTree16.UpdateInfo::new);
      this.bitPool = LongArrayPool.create();
      this.bstPool = BSTPool.create();
      PhTreeHelper.debugCheck();
      switch (this.dims) {
         case 1:
            this.maxLeafN = 2;
            this.maxInnerN = 2;
            break;
         case 2:
            this.maxLeafN = 4;
            this.maxInnerN = 2;
            break;
         case 3:
            this.maxLeafN = 8;
            this.maxInnerN = 2;
            break;
         case 4:
            this.maxLeafN = 16;
            this.maxInnerN = 2;
            break;
         case 5:
            this.maxLeafN = 16;
            this.maxInnerN = 3;
            break;
         case 6:
            this.maxLeafN = 16;
            this.maxInnerN = 5;
            break;
         case 7:
            this.maxLeafN = 16;
            this.maxInnerN = 9;
            break;
         case 8:
            this.maxLeafN = 16;
            this.maxInnerN = 17;
            break;
         case 9:
            this.maxLeafN = 32;
            this.maxInnerN = 17;
            break;
         case 10:
            this.maxLeafN = 32;
            this.maxInnerN = 33;
            break;
         case 11:
            this.maxLeafN = 32;
            this.maxInnerN = 65;
            break;
         case 12:
            this.maxLeafN = 64;
            this.maxInnerN = 65;
            break;
         default:
            this.maxLeafN = 100;
            this.maxInnerN = 100;
      }
   }

   public PhTree16(PhTreeConfig cnf) {
      this(cnf.getDimActual());
      if (cnf.getConcurrencyType() != 0) {
         throw new UnsupportedOperationException("type= " + cnf.getConcurrencyType());
      }
   }

   void increaseNrEntries() {
      this.nEntries++;
   }

   void decreaseNrEntries() {
      this.nEntries--;
   }

   @Override
   public int size() {
      return this.nEntries;
   }

   @Override
   public PhTreeStats getStats() {
      return this.getStats(0, this.getRoot(), new PhTreeStats(64));
   }

   private PhTreeStats getStats(int currentDepth, Node node, PhTreeStats stats) {
      stats.nNodes++;
      stats.infixHist[node.getInfixLen()]++;
      stats.nodeDepthHist[currentDepth]++;
      int size = node.getEntryCount();
      stats.nodeSizeLogHist[32 - Integer.numberOfLeadingZeros(size)]++;
      currentDepth += node.getInfixLen();
      stats.q_totalDepth += currentDepth;
      List<Node.BSTEntry> entries = new ArrayList<>();
      node.getStats(stats, entries);

      for (Node.BSTEntry child : entries) {
         if (child.getValue() instanceof Node) {
            Node sub = (Node)child.getValue();
            if (sub.getInfixLen() + 1 + sub.getPostLen() != node.getPostLen()) {
               throw new IllegalStateException();
            }

            this.getStats(currentDepth + 1, sub, stats);
         } else {
            stats.q_nPostFixN[currentDepth]++;
         }
      }

      if (entries.size() != node.getEntryCount()) {
         System.err.println("WARNING: entry count mismatch: a-found/ec=" + entries.size() + "/" + node.getEntryCount());
      }

      int REF = 4;
      stats.size = stats.size + PhTreeHelper.align8(31);
      int nChildren = node.getEntryCount();
      stats.size += 16L;
      if (nChildren == 1 && node != this.getRoot() && this.nEntries > 1) {
         System.err.println("WARNING: found lonely node...");
      }

      if (nChildren == 0 && node != this.getRoot()) {
         System.err.println("WARNING: found ZOMBIE node...");
      }

      if (this.dims <= 31 && node.getEntryCount() > 1L << this.dims) {
         System.err.println("WARNING: Over-populated node found: ec=" + node.getEntryCount());
      }

      stats.nTotalChildren += nChildren;
      return stats;
   }

   @Override
   public T put(long[] key, T value) {
      Object nonNullValue = PhTreeHelper.maskNull(value);
      if (this.getRoot() == null) {
         this.insertRoot(key, nonNullValue);
         return null;
      } else {
         Object o = this.getRoot();

         while (o instanceof Node) {
            Node currentNode = (Node)o;
            o = currentNode.doInsertIfMatching(key, nonNullValue, this);
         }

         return (T)o;
      }
   }

   private void insertRoot(long[] key, Object value) {
      this.root = Node.createNode(this.dims, 0, 63, this);
      long pos = PhTreeHelper.posInArray(key, this.root.getPostLen());
      this.root.addEntry(pos, key, value, this);
      this.increaseNrEntries();
   }

   @Override
   public boolean contains(long... key) {
      Object o = this.getRoot();

      while (o instanceof Node) {
         Node currentNode = (Node)o;
         o = currentNode.doIfMatching(key, true, null, null, this);
      }

      return o != null;
   }

   @Override
   public T get(long... key) {
      Object o = this.getRoot();

      while (o instanceof Node) {
         Node currentNode = (Node)o;
         o = currentNode.doIfMatching(key, true, null, null, this);
      }

      return (T)(o == PhTreeHelper.NULL ? null : o);
   }

   @Override
   public T remove(long... key) {
      Object o = this.getRoot();
      Node parentNode = null;

      while (o instanceof Node) {
         Node currentNode = (Node)o;
         o = currentNode.doIfMatching(key, false, parentNode, null, this);
         parentNode = currentNode;
      }

      return (T)o;
   }

   @Override
   public T update(long[] oldKey, long[] newKey) {
      Node[] stack = new Node[64];
      int stackSize = 0;
      Object o = this.getRoot();
      Node parentNode = null;
      PhTree16.UpdateInfo ui = this.uiPool.get().init(newKey);

      while (o instanceof Node) {
         Node currentNode = (Node)o;
         stack[stackSize++] = currentNode;
         o = currentNode.doIfMatching(oldKey, false, parentNode, ui, this);
         parentNode = currentNode;
      }

      Object value = o == PhTreeHelper.NULL ? null : o;
      if (ui.insertRequired != Integer.MAX_VALUE) {
         if (stack[stackSize - 1].getEntryCount() == 0 && stackSize > 1) {
            stackSize--;
         }

         while (stackSize > 0) {
            if (stack[--stackSize].getPostLen() + 1 >= ui.insertRequired) {
               o = stack[stackSize];

               while (o instanceof Node) {
                  Node currentNode = (Node)o;
                  o = currentNode.doInsertIfMatching(newKey, value, this);
               }

               ui.insertRequired = Integer.MAX_VALUE;
               break;
            }
         }
      }

      this.uiPool.offer(ui);
      return (T)value;
   }

   @Override
   public T getOrDefault(long[] key, T defaultValue) {
      T e = this.get(key);
      return e == null ? defaultValue : e;
   }

   @Override
   public T putIfAbsent(long[] key, T value) {
      if (this.getRoot() == null) {
         this.insertRoot(key, PhTreeHelper.maskNull(value));
         return null;
      } else {
         Object o = this.getRoot();

         do {
            Node currentNode = (Node)o;
            long hcPos = PhTreeHelper.posInArray(key, currentNode.getPostLen());
            Node.BSTEntry e = currentNode.getEntry(hcPos, key);
            if (e == null) {
               this.increaseNrEntries();
               currentNode.addEntry(hcPos, key, PhTreeHelper.maskNull(value), this);
               return null;
            }

            o = e.getValue();
         } while (o instanceof Node);

         return PhTreeHelper.unmaskNull(o);
      }
   }

   @Override
   public boolean remove(long[] key, T value) {
      boolean[] o = new boolean[1];
      this.computeIfPresent(key, (longs, t) -> (T)((o[0] = Objects.equals(t, value)) ? null : t));
      return o[0];
   }

   @Override
   public boolean replace(long[] key, T oldValue, T newValue) {
      if (this.getRoot() == null) {
         return false;
      } else {
         Object o = this.getRoot();

         Node.BSTEntry e;
         do {
            Node currentNode = (Node)o;
            long hcPos = PhTreeHelper.posInArray(key, currentNode.getPostLen());
            e = currentNode.getEntry(hcPos, key);
            if (e == null) {
               return false;
            }

            o = e.getValue();
         } while (o instanceof Node);

         if (Objects.equals(PhTreeHelper.maskNull(oldValue), o)) {
            e.setValue(PhTreeHelper.maskNull(newValue));
            return true;
         } else {
            return false;
         }
      }
   }

   @Override
   public T replace(long[] key, T value) {
      if (this.getRoot() == null) {
         return null;
      } else {
         Object o = this.getRoot();

         Node.BSTEntry e;
         do {
            Node currentNode = (Node)o;
            long hcPos = PhTreeHelper.posInArray(key, currentNode.getPostLen());
            e = currentNode.getEntry(hcPos, key);
            if (e == null) {
               return null;
            }

            o = e.getValue();
         } while (o instanceof Node);

         e.setValue(PhTreeHelper.maskNull(value));
         return PhTreeHelper.unmaskNull(o);
      }
   }

   @Override
   public T computeIfAbsent(long[] key, Function<long[], ? extends T> mappingFunction) {
      if (this.getRoot() == null) {
         T newValue = (T)mappingFunction.apply(key);
         if (newValue != null) {
            this.insertRoot(key, PhTreeHelper.maskNull(newValue));
         }

         return newValue;
      } else {
         Object o = this.getRoot();

         do {
            Node currentNode = (Node)o;
            long hcPos = PhTreeHelper.posInArray(key, currentNode.getPostLen());
            Node.BSTEntry e = currentNode.getEntry(hcPos, key);
            if (e == null) {
               T newValue = (T)mappingFunction.apply(key);
               if (newValue != null) {
                  this.increaseNrEntries();
                  currentNode.addEntry(hcPos, key, PhTreeHelper.maskNull(newValue), this);
               }

               return newValue;
            }

            o = e.getValue();
         } while (o instanceof Node);

         return PhTreeHelper.unmaskNull(o);
      }
   }

   @Override
   public T computeIfPresent(long[] key, BiFunction<long[], ? super T, ? extends T> remappingFunction) {
      if (this.getRoot() == null) {
         return null;
      } else {
         Object o = this.getRoot();
         Node parentNode = null;

         while (o instanceof Node) {
            Node currentNode = (Node)o;
            long hcPos = PhTreeHelper.posInArray(key, currentNode.getPostLen());
            o = currentNode.computeEntry(hcPos, key, parentNode, this, false, remappingFunction);
            parentNode = currentNode;
         }

         return (T)o;
      }
   }

   @Override
   public T compute(long[] key, BiFunction<long[], ? super T, ? extends T> remappingFunction) {
      if (this.getRoot() == null) {
         T newValue = (T)remappingFunction.apply(key, null);
         if (newValue != null) {
            this.insertRoot(key, PhTreeHelper.maskNull(newValue));
         }

         return newValue;
      } else {
         Object o = this.getRoot();
         Node parentNode = null;

         while (o instanceof Node) {
            Node currentNode = (Node)o;
            long hcPos = PhTreeHelper.posInArray(key, currentNode.getPostLen());
            o = currentNode.computeEntry(hcPos, key, parentNode, this, true, remappingFunction);
            parentNode = currentNode;
         }

         return (T)o;
      }
   }

   @Override
   public String toString() {
      return this.getClass().getSimpleName() + " HCI-on=" + true + " BstSize=" + this.maxInnerN + "/" + this.maxLeafN + " DEBUG=" + false;
   }

   @Override
   public String toStringPlain() {
      StringBuilderLn sb = new StringBuilderLn();
      if (this.getRoot() != null) {
         this.toStringPlain(sb, this.getRoot());
      }

      return sb.toString();
   }

   private void toStringPlain(StringBuilderLn sb, Node node) {
      BSTIteratorAll iter = node.iterator();

      while (iter.hasNextEntry()) {
         Node.BSTEntry o = iter.nextEntry();
         if (o.getValue() instanceof Node) {
            this.toStringPlain(sb, (Node)o.getValue());
         } else {
            sb.append(Bits.toBinary(o.getKdKey(), 64));
            sb.appendLn("  v=" + o.getValue());
         }
      }
   }

   @Override
   public String toStringTree() {
      StringBuilderLn sb = new StringBuilderLn();
      if (this.getRoot() != null) {
         this.toStringTree(sb, 0, this.getRoot(), new long[this.dims], true);
      }

      return sb.toString();
   }

   private void toStringTree(StringBuilderLn sb, int currentDepth, Node node, long[] prefix, boolean printValue) {
      String ind = "*";

      for (int i = 0; i < currentDepth; i++) {
         ind = ind + "-";
      }

      sb.append(ind + "il=" + node.getInfixLen() + " pl=" + node.getPostLen() + " ec=" + node.getEntryCount() + " inf=[");
      if (node.getInfixLen() > 0) {
         long mask = -1L << node.getInfixLen();
         mask = ~mask;
         mask <<= node.getPostLen() + 1;

         for (int i = 0; i < this.dims; i++) {
            sb.append(Bits.toBinary(prefix[i] & mask) + ",");
         }
      }

      currentDepth += node.getInfixLen();
      sb.appendLn("]  " + node);
      BSTIteratorAll iter = node.iterator();

      while (iter.hasNextEntry()) {
         Node.BSTEntry o = iter.nextEntry();
         if (o.getValue() instanceof Node) {
            sb.appendLn(ind + "# " + o.getKey() + "  +");
            this.toStringTree(sb, currentDepth + 1, (Node)o.getValue(), o.getKdKey(), printValue);
         } else {
            sb.append(ind + Bits.toBinary(o.getKdKey(), 64));
            sb.append("  hcPos=" + o.getKey());
            if (printValue) {
               sb.append("  v=" + o.getValue());
            }

            sb.appendLn("");
         }
      }
   }

   @Override
   public PhTree.PhExtent<T> queryExtent() {
      return new PhIteratorFullNoGC<>(this, null).reset();
   }

   @Override
   public PhTree.PhQuery<T> query(long[] min, long[] max) {
      if (min.length == this.dims && max.length == this.dims) {
         PhTree.PhQuery<T> q = new PhIteratorNoGC<>(this, null);
         q.reset(min, max);
         return q;
      } else {
         throw new IllegalArgumentException("Invalid number of arguments: " + min.length + " / " + max.length + "  DIM=" + this.dims);
      }
   }

   @Override
   public List<PhEntry<T>> queryAll(long[] min, long[] max) {
      return this.queryAll(min, max, Integer.MAX_VALUE, null, PhMapper.PVENTRY());
   }

   @Override
   public <R> List<R> queryAll(long[] min, long[] max, int maxResults, PhFilter filter, PhMapper<T, R> mapper) {
      if (min.length != this.dims || max.length != this.dims) {
         throw new IllegalArgumentException("Invalid number of arguments: " + min.length + " / " + max.length + "  DIM=" + this.dims);
      } else if (this.getRoot() == null) {
         return new ArrayList<>();
      } else {
         if (filter == null) {
            PhFilterWindow wf = new PhFilterWindow();
            wf.set(min, max);
            filter = wf;
         }

         PhResultList<T, R> list = new PhResultList.MappingResultList<>(filter, mapper, () -> new PhEntry<>(new long[this.dims], null));
         NodeIteratorListReuse<T, R> it = new NodeIteratorListReuse<>(list);
         return it.resetAndRun(this.getRoot(), min, max, maxResults);
      }
   }

   @Override
   public int getDim() {
      return this.dims;
   }

   @Override
   public int getBitDepth() {
      return 64;
   }

   @Override
   public PhTree.PhKnnQuery<T> nearestNeighbour(int nMin, long... v) {
      return new PhQueryKnnHS<>(this).reset(nMin, PhDistanceL.THIS, v);
   }

   @Override
   public PhTree.PhKnnQuery<T> nearestNeighbour(int nMin, PhDistance dist, PhFilter dimsFilter, long... center) {
      return new PhQueryKnnHS<>(this).reset(nMin, dist, center);
   }

   @Override
   public PhRangeQuery<T> rangeQuery(double dist, long... center) {
      return this.rangeQuery(dist, null, center);
   }

   @Override
   public PhRangeQuery<T> rangeQuery(double dist, PhDistance optionalDist, long... center) {
      PhFilterDistance filter = new PhFilterDistance();
      if (optionalDist == null) {
         optionalDist = PhDistanceL.THIS;
      }

      filter.set(center, optionalDist, dist);
      PhTree.PhQuery<T> q = new PhIteratorNoGC<>(this, filter);
      PhRangeQuery<T> qr = new PhRangeQuery<>(q, this, optionalDist, filter);
      qr.reset(dist, center);
      return qr;
   }

   @Override
   public void clear() {
      this.root = null;
      this.nEntries = 0;
   }

   ObjectPool<Node> nodePool() {
      return this.nodePool;
   }

   public LongArrayPool longPool() {
      return this.bitPool;
   }

   public BSTPool bstPool() {
      return this.bstPool;
   }

   public static class UpdateInfo {
      long[] newKey;
      int insertRequired = Integer.MAX_VALUE;

      PhTree16.UpdateInfo init(long[] newKey) {
         this.newKey = newKey;
         return this;
      }
   }
}
