package ch.ethz.globis.phtree.v16hd;

import ch.ethz.globis.phtree.PhEntry;
import ch.ethz.globis.phtree.PhTreeHelperHD;
import ch.ethz.globis.phtree.util.PhTreeStats;
import ch.ethz.globis.phtree.util.StringBuilderLn;
import ch.ethz.globis.phtree.util.unsynced.LongArrayOps;
import ch.ethz.globis.phtree.v16hd.bst.BSTIteratorAll;
import ch.ethz.globis.phtree.v16hd.bst.BSTreePage;
import java.util.Arrays;
import java.util.List;

public class Node {
   public byte maxLeafN;
   public byte maxInnerN;
   private int entryCnt = 0;
   private byte postLenStored = 0;
   private byte infixLenStored = 0;
   private BSTreePage root;
   private static int N_GOOD = 0;
   private static int N = 0;
   public static int statNLeaves = 0;
   public static int statNInner = 0;

   Node() {
   }

   static Node createEmpty() {
      return new Node();
   }

   private void initNode(int infixLenClassic, int postLenClassic, int dims, PhTree16HD<?> tree) {
      this.infixLenStored = (byte)(infixLenClassic + 1);
      this.postLenStored = (byte)(postLenClassic + 1);
      this.entryCnt = 0;
      switch (dims) {
         case 1:
            this.maxLeafN = 2;
            this.maxInnerN = 3;
            break;
         case 2:
            this.maxLeafN = 4;
            this.maxInnerN = 3;
            break;
         case 3:
            this.maxLeafN = 8;
            this.maxInnerN = 3;
            break;
         case 4:
            this.maxLeafN = 16;
            this.maxInnerN = 3;
            break;
         case 5:
            this.maxLeafN = 16;
            this.maxInnerN = 5;
            break;
         case 6:
            this.maxLeafN = 16;
            this.maxInnerN = 7;
            break;
         case 7:
            this.maxLeafN = 16;
            this.maxInnerN = 11;
            break;
         case 8:
            this.maxLeafN = 16;
            this.maxInnerN = 21;
            break;
         case 9:
            this.maxLeafN = 32;
            this.maxInnerN = 21;
            break;
         case 10:
            this.maxLeafN = 32;
            this.maxInnerN = 36;
            break;
         case 11:
            this.maxLeafN = 32;
            this.maxInnerN = 71;
            break;
         case 12:
            this.maxLeafN = 64;
            this.maxInnerN = 71;
            break;
         default:
            this.maxLeafN = 100;
            this.maxInnerN = 100;
      }

      this.root = this.bstCreateRoot(tree);
   }

   public static Node createNode(int dims, int infixLenClassic, int postLenClassic, PhTree16HD<?> tree) {
      Node n = tree.nodePool().get();
      n.initNode(infixLenClassic, postLenClassic, dims, tree);
      return n;
   }

   private void discardNode(PhTree16HD<?> tree) {
      this.entryCnt = 0;
      this.getRoot().clear();
      tree.bstPool().reportFreeNode(this.root);
      this.root = null;
      tree.nodePool().offer(this);
   }

   Object doInsertIfMatching(long[] keyToMatch, Object newValueToInsert, PhTree16HD<?> tree, long[] hcBuf) {
      PhTreeHelperHD.posInArrayHD(keyToMatch, this.getPostLen(), hcBuf);
      Object v = this.addEntry(hcBuf, keyToMatch, newValueToInsert, tree);
      if (v == null) {
         tree.increaseNrEntries();
      }

      return v;
   }

   Object doIfMatching(long[] keyToMatch, boolean getOnly, Node parent, PhTree16HD.UpdateInfo insertRequired, PhTree16HD<?> tree, long[] hcBuf) {
      PhTreeHelperHD.posInArrayHD(keyToMatch, this.getPostLen(), hcBuf);
      if (getOnly) {
         Node.BSTEntry e = this.getEntry(hcBuf, keyToMatch);
         return e != null ? e.getValue() : null;
      } else {
         Object v = this.removeEntry(hcBuf, keyToMatch, insertRequired, tree);
         if (v != null && !(v instanceof Node)) {
            tree.decreaseNrEntries();
            if (this.getEntryCount() == 1) {
               this.mergeIntoParentNt(keyToMatch, parent, tree);
            }
         }

         return v;
      }
   }

   private long calcInfixMask(int subPostLen) {
      return -1L << subPostLen + 1;
   }

   public Node createNode(long[] key1, Object val1, long[] key2, Object val2, int mcb, PhTree16HD<?> tree) {
      int newLocalInfLen = this.getPostLen() - mcb;
      int newPostLen = mcb - 1;
      Node newNode = createNode(key1.length, newLocalInfLen, newPostLen, tree);
      long[] posSub1 = BitsHD.newArray(key1.length);
      PhTreeHelperHD.posInArrayHD(key1, newPostLen, posSub1);
      long[] posSub2 = BitsHD.newArray(key2.length);
      PhTreeHelperHD.posInArrayHD(key2, newPostLen, posSub2);
      if (BitsHD.isLess(posSub1, posSub2)) {
         newNode.writeEntry(0, posSub1, key1, val1, tree);
         newNode.writeEntry(1, posSub2, key2, val2, tree);
      } else {
         newNode.writeEntry(0, posSub2, key2, val2, tree);
         newNode.writeEntry(1, posSub1, key1, val1, tree);
      }

      return newNode;
   }

   private static int calcConflictingBits(long[] v1, long[] v2, long mask) {
      long diff = 0L;

      for (int i = 0; i < v1.length; i++) {
         diff |= v1[i] ^ v2[i];
      }

      return 64 - Long.numberOfLeadingZeros(diff & mask);
   }

   private void mergeIntoParentNt(long[] key, Node parent, PhTree16HD<?> tree) {
      if (parent != null && this.getEntryCount() <= 2) {
         Node.BSTEntry nte = this.root.getFirstValue();
         long[] posInParent = BitsHD.newArray(key.length);
         PhTreeHelperHD.posInArrayHD(key, parent.getPostLen(), posInParent);
         if (nte.getValue() instanceof Node) {
            long[] newPost = nte.getKdKey();
            Node sub2 = (Node)nte.getValue();
            int newInfixLen = this.getInfixLen() + 1 + sub2.getInfixLen();
            sub2.setInfixLen(newInfixLen);
            parent.replaceEntry(posInParent, newPost, sub2);
         } else {
            parent.replaceEntry(posInParent, nte.getKdKey(), nte.getValue());
         }

         this.discardNode(tree);
      }
   }

   private void writeEntry(int pin, long[] hcPos, long[] newKey, Object value, PhTree16HD<?> tree) {
      if (value instanceof Node) {
         Node node = (Node)value;
         int newSubInfixLen = this.postLenStored() - node.postLenStored() - 1;
         node.setInfixLen(newSubInfixLen);
      }

      this.addEntry(hcPos, newKey, value, tree);
   }

   private boolean checkInfix(int infixLen, long[] keyToTest, long[] rangeMin, long[] rangeMax) {
      if (infixLen == 0) {
         return true;
      } else {
         long compMask = mask1100(this.postLenStored() - infixLen);

         for (int dim = 0; dim < keyToTest.length; dim++) {
            long in = keyToTest[dim] & compMask;
            if (in > rangeMax[dim] || in < (rangeMin[dim] & compMask)) {
               return false;
            }
         }

         return true;
      }
   }

   private static long mask1100(int zeroBits) {
      return zeroBits == 64 ? 0L : -1L << zeroBits;
   }

   <T> boolean checkAndGetEntry(Node.BSTEntry candidate, PhEntry<T> result, long[] rangeMin, long[] rangeMax) {
      Object value = candidate.getValue();
      if (value instanceof Node) {
         Node sub = (Node)value;
         if (!this.checkInfix(sub.getInfixLen(), candidate.getKdKey(), rangeMin, rangeMax)) {
            return false;
         } else {
            result.setKeyInternal(candidate.getKdKey());
            result.setNodeInternal(sub);
            return true;
         }
      } else if (LongArrayOps.checkRange(candidate.getKdKey(), rangeMin, rangeMax)) {
         result.setKeyInternal(candidate.getKdKey());
         result.setValueInternal((T)value);
         return true;
      } else {
         return false;
      }
   }

   public int getEntryCount() {
      return this.entryCnt;
   }

   public void decEntryCount() {
      this.entryCnt--;
   }

   public void incEntryCount() {
      this.entryCnt++;
   }

   int getInfixLen() {
      return this.infixLenStored() - 1;
   }

   private int infixLenStored() {
      return this.infixLenStored;
   }

   void setInfixLen(int newInfLen) {
      this.infixLenStored = (byte)(newInfLen + 1);
   }

   public int getPostLen() {
      return this.postLenStored - 1;
   }

   int postLenStored() {
      return this.postLenStored;
   }

   private BSTreePage bstCreateRoot(PhTree16HD<?> tree) {
      return this.bstCreatePage(null, true, null, tree);
   }

   public final Node.BSTEntry bstGetOrCreate(long[] key, PhTree16HD<?> tree) {
      BSTreePage page = this.getRoot();
      if (page.isLeaf()) {
         Node.BSTEntry e = page.getOrCreate(key, null, -1, this);
         if (e.getKdKey() == null && e.getValue() instanceof BSTreePage) {
            BSTreePage newPage = (BSTreePage)e.getValue();
            this.root = BSTreePage.create(this, null, page, newPage, tree);
            e.setValue(null);
         }

         return e;
      } else {
         Object o = page;

         while (o instanceof BSTreePage && !((BSTreePage)o).isLeaf()) {
            o = ((BSTreePage)o).getOrCreate(key, this);
         }

         return (Node.BSTEntry)o;
      }
   }

   public Node.BSTEntry bstRemove(long[] key, long[] kdKey, PhTree16HD.UpdateInfo ui, PhTree16HD<?> tree) {
      BSTreePage rootPage = this.getRoot();
      if (rootPage.isLeaf()) {
         return rootPage.remove(key, kdKey, this, ui);
      } else {
         Node.BSTEntry result = rootPage.findAndRemove(key, kdKey, this, ui);
         if (rootPage.getNKeys() == 0) {
            this.root = rootPage.getFirstSubPage();
            tree.bstPool().reportFreeNode(rootPage);
         }

         return result;
      }
   }

   public Node.BSTEntry bstGet(long[] key) {
      BSTreePage page = this.getRoot();

      while (page != null && !page.isLeaf()) {
         page = page.findSubPage(key);
      }

      return page == null ? null : page.getValueFromLeaf(key);
   }

   public BSTreePage bstCreatePage(BSTreePage parent, boolean isLeaf, BSTreePage leftPredecessor, PhTree16HD<?> tree) {
      return BSTreePage.create(this, parent, isLeaf, leftPredecessor, tree);
   }

   public BSTreePage getRoot() {
      return this.root;
   }

   public void bstUpdateRoot(BSTreePage newRoot) {
      this.root = newRoot;
   }

   public String toStringTree() {
      StringBuilderLn sb = new StringBuilderLn();
      if (this.root != null) {
         this.root.toStringTree(sb, "");
      }

      return sb.toString();
   }

   public BSTIteratorAll iterator() {
      return new BSTIteratorAll().reset(this.getRoot());
   }

   public Node.BSTStats getStats() {
      Node.BSTStats stats = new Node.BSTStats();
      if (this.root != null) {
         this.root.getStats(stats);
      }

      return stats;
   }

   public int maxLeafN() {
      return this.maxLeafN;
   }

   public int maxInnerN() {
      return this.maxInnerN;
   }

   Object addEntry(long[] hcPos, long[] kdKey, Object value, PhTree16HD<?> tree) {
      Node.BSTEntry be = this.bstGetOrCreate(hcPos, tree);
      if (be.getKdKey() == null) {
         be.set(hcPos, kdKey, value);
         return null;
      } else {
         return this.handleCollision(be, kdKey, value, tree);
      }
   }

   private Object handleCollision(Node.BSTEntry existingE, long[] kdKey, Object value, PhTree16HD<?> tree) {
      Object localVal = existingE.getValue();
      if (localVal instanceof Node) {
         Node subNode = (Node)localVal;
         if (subNode.getInfixLen() > 0) {
            long mask = this.calcInfixMask(subNode.getPostLen());
            return this.insertSplit(existingE, kdKey, value, mask, tree);
         } else {
            return localVal;
         }
      } else if (this.getPostLen() > 0) {
         return this.insertSplit(existingE, kdKey, value, -1L, tree);
      } else {
         existingE.set(existingE.getKey(), kdKey, value);
         return localVal;
      }
   }

   private Object insertSplit(Node.BSTEntry currentEntry, long[] newKey, Object newValue, long mask, PhTree16HD<?> tree) {
      if (mask == 0L) {
         return currentEntry.getValue();
      } else {
         long[] localKdKey = currentEntry.getKdKey();
         Object currentValue = currentEntry.getValue();
         int maxConflictingBits = calcConflictingBits(newKey, localKdKey, mask);
         if (maxConflictingBits == 0) {
            if (!(currentValue instanceof Node)) {
               currentEntry.set(currentEntry.getKey(), newKey, newValue);
            }

            return currentValue;
         } else {
            Node newNode = this.createNode(newKey, newValue, localKdKey, currentValue, maxConflictingBits, tree);
            currentEntry.set(currentEntry.getKey(), tree.longPool().arrayClone(localKdKey), newNode);
            return null;
         }
      }
   }

   private void replaceEntry(long[] hcPos, long[] kdKey, Object value) {
      Node.BSTEntry be = this.bstGet(hcPos);
      be.set(hcPos, kdKey, value);
   }

   private Object removeEntry(long[] hcPos, long[] key, PhTree16HD.UpdateInfo ui, PhTree16HD<?> tree) {
      Node.BSTEntry prev = this.bstRemove(hcPos, key, ui, tree);
      return prev == null ? null : prev.getValue();
   }

   public Node.REMOVE_OP bstInternalRemoveCallback(Node.BSTEntry currentEntry, long[] key, PhTree16HD.UpdateInfo ui) {
      if (this.matches(currentEntry, key)) {
         if (currentEntry.getValue() instanceof Node) {
            return Node.REMOVE_OP.KEEP_RETURN;
         } else {
            if (ui != null) {
               int bitPosOfDiff = calcConflictingBits(key, ui.newKey, -1L);
               if (bitPosOfDiff <= this.getPostLen()) {
                  currentEntry.set(currentEntry.getKey(), ui.newKey, currentEntry.getValue());
                  return Node.REMOVE_OP.KEEP_RETURN;
               }

               ui.insertRequired = bitPosOfDiff;
            }

            return Node.REMOVE_OP.REMOVE_RETURN;
         }
      } else {
         return Node.REMOVE_OP.KEEP_RETURN_NULL;
      }
   }

   private Node.BSTEntry getEntry(long[] hcPos, long[] keyToMatch) {
      Node.BSTEntry be = this.bstGet(hcPos);
      if (be == null) {
         return null;
      } else {
         return keyToMatch != null && !this.matches(be, keyToMatch) ? null : be;
      }
   }

   private boolean matches(Node.BSTEntry be, long[] keyToMatch) {
      if (be.getValue() instanceof Node) {
         Node sub = (Node)be.getValue();
         if (sub.getInfixLen() > 0) {
            long mask = this.calcInfixMask(sub.getPostLen());
            return checkKdKey(be.getKdKey(), keyToMatch, mask);
         } else {
            return true;
         }
      } else {
         return checkKdKey(be.getKdKey(), keyToMatch);
      }
   }

   private static boolean checkKdKey(long[] allKeys, long[] keyToMatch, long mask) {
      for (int i = 0; i < keyToMatch.length; i++) {
         if (((allKeys[i] ^ keyToMatch[i]) & mask) != 0L) {
            return false;
         }
      }

      return true;
   }

   private static boolean checkKdKey(long[] allKeys, long[] keyToMatch) {
      for (int i = 0; i < keyToMatch.length; i++) {
         if ((allKeys[i] ^ keyToMatch[i]) != 0L) {
            return false;
         }
      }

      return true;
   }

   void getStats(PhTreeStats stats, List<Node.BSTEntry> entries) {
      BSTIteratorAll iter = this.iterator();

      while (iter.hasNextEntry()) {
         entries.add(iter.nextEntry());
      }

      Node.BSTStats bstStats = this.getStats();
      stats.nAHC = stats.nAHC + bstStats.nNodesInner;
      stats.nNT = stats.nNT + bstStats.nNodesLeaf;
      stats.nNtNodes = stats.nNtNodes + bstStats.capacityLeaf;
   }

   public static class BSTEntry {
      private long[] key;
      private long[] kdKey;
      private Object value;

      public BSTEntry(long[] key, long[] k, Object v) {
         this.key = key;
         this.kdKey = k;
         this.value = v;
      }

      public long[] getKey() {
         return this.key;
      }

      public long[] getKdKey() {
         return this.kdKey;
      }

      public Object getValue() {
         return this.value;
      }

      public void set(long[] key, long[] kdKey, Object value) {
         this.key = key;
         this.kdKey = kdKey;
         this.value = value;
      }

      @Override
      public String toString() {
         return (this.kdKey == null ? null : Arrays.toString(this.kdKey)) + "->" + this.value;
      }

      public void setValue(Object value) {
         this.value = value;
      }
   }

   public static class BSTStats {
      public int nNodesInner = 0;
      public int nNodesLeaf = 0;
      public int capacityInner = 0;
      public int capacityLeaf = 0;
      public int nEntriesInner = 0;
      public int nEntriesLeaf = 0;

      @Override
      public String toString() {
         return "nNodesI="
            + this.nNodesInner
            + ";nNodesL="
            + this.nNodesLeaf
            + ";capacityI="
            + this.capacityInner
            + ";capacityL="
            + this.capacityLeaf
            + ";nEntriesI="
            + this.nEntriesInner
            + ";nEntriesL="
            + this.nEntriesLeaf
            + ";fillRatioI="
            + round((double)this.nEntriesInner / this.capacityInner)
            + ";fillRatioL="
            + round((double)this.nEntriesLeaf / this.capacityLeaf)
            + ";fillRatio="
            + round((double)(this.nEntriesInner + this.nEntriesLeaf) / (this.capacityInner + this.capacityLeaf));
      }

      private static double round(double d) {
         return (int)(d * 100.0 + 0.5) / 100.0;
      }
   }

   public static enum REMOVE_OP {
      REMOVE_RETURN,
      KEEP_RETURN,
      KEEP_RETURN_NULL;
   }
}
