package net.citizensnpcs.api.ai.tree;

import com.google.common.base.Function;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Random;

public class Selector extends Composite {
   private Behavior executing;
   private boolean retryChildren = false;
   private final Function<List<Behavior>, Behavior> selectionFunction;
   private static final Random RANDOM = new Random();
   private static final Function<List<Behavior>, Behavior> RANDOM_SELECTION = new Function<List<Behavior>, Behavior>() {
      public Behavior apply(List<Behavior> behaviors) {
         return behaviors.get(Selector.RANDOM.nextInt(behaviors.size()));
      }
   };

   private Selector(Function<List<Behavior>, Behavior> selectionFunction, boolean retryChildren, Collection<Behavior> behaviors) {
      super(behaviors);
      this.selectionFunction = selectionFunction;
      this.retryChildren = retryChildren;
   }

   public Behavior getNextBehavior() {
      return (Behavior)this.selectionFunction.apply(this.getBehaviors());
   }

   public Function<List<Behavior>, Behavior> getSelectionFunction() {
      return this.selectionFunction;
   }

   @Override
   public void reset() {
      super.reset();
      if (this.executing != null) {
         this.stopExecution(this.executing);
      }

      this.executing = null;
   }

   public boolean retryChildren() {
      return this.retryChildren;
   }

   @Override
   public BehaviorStatus run() {
      this.tickParallel();
      BehaviorStatus status = null;
      if (this.executing == null) {
         if ((this.executing = this.getNextBehavior()) == null) {
            return BehaviorStatus.FAILURE;
         }

         if (!this.executing.shouldExecute()) {
            status = BehaviorStatus.FAILURE;
         }
      }

      if (status == null) {
         status = this.executing.run();
      }

      if (status == BehaviorStatus.FAILURE) {
         if (this.retryChildren) {
            this.stopExecution(this.executing);
            this.executing = null;
            return BehaviorStatus.RUNNING;
         }
      } else if (status == BehaviorStatus.RESET_AND_REMOVE) {
         this.getBehaviors().remove(this.executing);
         this.stopExecution(this.executing);
         this.executing = null;
         return BehaviorStatus.SUCCESS;
      }

      return status;
   }

   @Override
   public String toString() {
      return "Selector [executing="
         + this.executing
         + ", retryChildren="
         + this.retryChildren
         + ", selectionFunction="
         + this.selectionFunction
         + ", getBehaviors()="
         + this.getBehaviors()
         + "]";
   }

   public static Selector.Builder selecting(Behavior... behaviors) {
      return selecting(Arrays.asList(behaviors));
   }

   public static Selector.Builder selecting(Collection<Behavior> behaviors) {
      return new Selector.Builder(behaviors);
   }

   public static class Builder {
      private final Collection<Behavior> behaviors;
      private boolean retryChildren;
      private Function<List<Behavior>, Behavior> selectionFunction = Selector.RANDOM_SELECTION;

      private Builder(Collection<Behavior> behaviors) {
         this.behaviors = behaviors;
      }

      public Selector build() {
         return new Selector(this.selectionFunction, this.retryChildren, this.behaviors);
      }

      public Selector.Builder retryChildren() {
         this.retryChildren = true;
         return this;
      }

      public Selector.Builder retryChildren(boolean b) {
         this.retryChildren = b;
         return this;
      }

      public Selector.Builder selectionFunction(Function<List<Behavior>, Behavior> function) {
         this.selectionFunction = function;
         return this;
      }
   }
}
