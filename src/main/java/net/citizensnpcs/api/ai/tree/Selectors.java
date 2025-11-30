package net.citizensnpcs.api.ai.tree;

import com.google.common.base.Function;
import com.google.common.base.Preconditions;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class Selectors {
   private static final Comparator<Behavior> BEHAVIOR_COMPARATOR = new Comparator<Behavior>() {
      public int compare(Behavior o1, Behavior o2) {
         return ((Comparable)o1).compareTo(o2);
      }
   };

   private Selectors() {
   }

   public static Function<List<Behavior>, Behavior> prioritySelectionFunction() {
      return new Selectors.PrioritySelection(BEHAVIOR_COMPARATOR);
   }

   public static Selector.Builder prioritySelector(Comparator<Behavior> comparator, Behavior... behaviors) {
      return prioritySelector(comparator, Arrays.asList(behaviors));
   }

   public static Selector.Builder prioritySelector(Comparator<Behavior> comparator, Collection<Behavior> behaviors) {
      Preconditions.checkArgument(behaviors.size() > 0, "must have at least one behavior for comparison");
      return Selector.selecting(behaviors).selectionFunction(new Selectors.PrioritySelection(comparator));
   }

   public static final class PrioritySelection implements Function<List<Behavior>, Behavior> {
      private final Comparator<Behavior> comparator;

      private PrioritySelection(Comparator<Behavior> comparator) {
         this.comparator = comparator;
      }

      public Behavior apply(List<Behavior> input) {
         Collections.sort(input, this.comparator);
         return input.get(input.size() - 1);
      }
   }
}
