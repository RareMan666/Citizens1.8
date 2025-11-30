package net.citizensnpcs.api.ai.tree;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public class Sequence extends Composite {
   private final boolean continueRunning;
   private Behavior executing;
   private int executingIndex = -1;

   private Sequence(boolean retryChildren, Behavior... behaviors) {
      this(retryChildren, Arrays.asList(behaviors));
   }

   private Sequence(boolean retryChildren, Collection<Behavior> behaviors) {
      super(behaviors);
      this.continueRunning = retryChildren;
   }

   private BehaviorStatus getContinuationStatus() {
      this.resetCurrent();
      if (this.continueRunning) {
         return ++this.executingIndex >= this.getBehaviors().size() ? BehaviorStatus.FAILURE : BehaviorStatus.RUNNING;
      } else {
         return BehaviorStatus.FAILURE;
      }
   }

   @Override
   public void reset() {
      super.reset();
      this.resetCurrent();
      this.executingIndex = -1;
   }

   private void resetCurrent() {
      this.stopExecution(this.executing);
      this.executing = null;
   }

   public boolean retryChildren() {
      return this.continueRunning;
   }

   @Override
   public BehaviorStatus run() {
      this.tickParallel();
      List<Behavior> behaviors = this.getBehaviors();
      if (this.executing == null) {
         BehaviorStatus next = this.selectNext(behaviors);
         if (next != BehaviorStatus.RUNNING) {
            this.resetCurrent();
            return next;
         }
      }

      BehaviorStatus status = this.executing.run();
      switch (status) {
         case RUNNING:
            return BehaviorStatus.RUNNING;
         case FAILURE:
            return this.getContinuationStatus();
         case RESET_AND_REMOVE:
            behaviors.remove(this.executingIndex--);
            return this.selectNext(behaviors);
         case SUCCESS:
            this.resetCurrent();
            return this.selectNext(behaviors);
         default:
            throw new IllegalStateException();
      }
   }

   private BehaviorStatus selectNext(List<Behavior> behaviors) {
      if (++this.executingIndex >= behaviors.size()) {
         return BehaviorStatus.SUCCESS;
      } else {
         this.executing = behaviors.get(this.executingIndex);
         return !this.executing.shouldExecute() ? this.getContinuationStatus() : BehaviorStatus.RUNNING;
      }
   }

   @Override
   public String toString() {
      return "Sequence [executing="
         + this.executing
         + ", executingIndex="
         + this.executingIndex
         + ", retryChildren="
         + this.continueRunning
         + ", getBehaviors()="
         + this.getBehaviors()
         + "]";
   }

   public static Sequence createRetryingSequence(Behavior... behaviors) {
      return createRetryingSequence(Arrays.asList(behaviors));
   }

   public static Sequence createRetryingSequence(Collection<Behavior> behaviors) {
      return new Sequence(true, behaviors);
   }

   public static Sequence createSequence(Behavior... behaviors) {
      return createSequence(Arrays.asList(behaviors));
   }

   public static Sequence createSequence(Collection<Behavior> behaviors) {
      return new Sequence(false, behaviors);
   }
}
