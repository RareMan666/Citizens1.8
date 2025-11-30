package net.citizensnpcs.api.ai.tree;

import com.google.common.base.Function;
import com.google.common.base.Predicate;
import com.google.common.collect.Lists;
import java.util.Collection;
import java.util.Collections;

public class Decorator extends BehaviorGoalAdapter {
   private final Collection<Runnable> resetCallbacks;
   private final Collection<Runnable> runCallbacks;
   private final Collection<Predicate<Boolean>> shouldExecutePredicates;
   private final Collection<Function<BehaviorStatus, BehaviorStatus>> statusTransformers;
   private final Behavior wrapping;

   private Decorator(
      Behavior toWrap,
      Collection<Runnable> runCallbacks,
      Collection<Function<BehaviorStatus, BehaviorStatus>> statusTransformers,
      Collection<Predicate<Boolean>> shouldExecutePredicates,
      Collection<Runnable> resetCallbacks
   ) {
      this.wrapping = toWrap;
      this.runCallbacks = runCallbacks;
      this.statusTransformers = statusTransformers;
      this.shouldExecutePredicates = shouldExecutePredicates;
      this.resetCallbacks = resetCallbacks;
   }

   @Override
   public void reset() {
      for (Runnable runnable : this.resetCallbacks) {
         runnable.run();
      }

      this.wrapping.reset();
   }

   @Override
   public BehaviorStatus run() {
      for (Runnable runnable : this.runCallbacks) {
         runnable.run();
      }

      BehaviorStatus status = this.wrapping.run();

      for (Function<BehaviorStatus, BehaviorStatus> transformer : this.statusTransformers) {
         status = (BehaviorStatus)transformer.apply(status);
      }

      return status;
   }

   @Override
   public boolean shouldExecute() {
      boolean shouldExecute = this.wrapping.shouldExecute();

      for (Predicate<Boolean> transformer : this.shouldExecutePredicates) {
         shouldExecute = transformer.apply(shouldExecute);
      }

      return shouldExecute;
   }

   public static Decorator.Builder wrapping(Behavior toWrap) {
      return new Decorator.Builder(toWrap);
   }

   public static class Builder {
      private Collection<Runnable> resetCallbacks = Collections.emptyList();
      private Collection<Runnable> runCallbacks = Collections.emptyList();
      private Collection<Predicate<Boolean>> shouldExecutePredicates = Collections.emptyList();
      private Collection<Function<BehaviorStatus, BehaviorStatus>> statusTransformers = Collections.emptyList();
      private final Behavior toWrap;

      private Builder(Behavior toWrap) {
         this.toWrap = toWrap;
      }

      public Decorator build() {
         return new Decorator(this.toWrap, this.runCallbacks, this.statusTransformers, this.shouldExecutePredicates, this.resetCallbacks);
      }

      public Decorator.Builder withPreRunCallback(Runnable callback) {
         if (this.runCallbacks == Collections.EMPTY_LIST) {
            this.runCallbacks = Lists.newArrayList();
         }

         this.runCallbacks.add(callback);
         return this;
      }

      public Decorator.Builder withResetCallback(Runnable callback) {
         if (this.resetCallbacks == Collections.EMPTY_LIST) {
            this.resetCallbacks = Lists.newArrayList();
         }

         this.resetCallbacks.add(callback);
         return this;
      }

      public Decorator.Builder withShouldExecutePredicate(Predicate<Boolean> predicate) {
         if (this.shouldExecutePredicates == Collections.EMPTY_LIST) {
            this.shouldExecutePredicates = Lists.newArrayList();
         }

         this.shouldExecutePredicates.add(predicate);
         return this;
      }

      public Decorator.Builder withStatusTransformer(Function<BehaviorStatus, BehaviorStatus> transformer) {
         if (this.statusTransformers == Collections.EMPTY_LIST) {
            this.statusTransformers = Lists.newArrayList();
         }

         this.statusTransformers.add(transformer);
         return this;
      }
   }
}
