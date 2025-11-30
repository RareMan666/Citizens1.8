package net.citizensnpcs.api.astar;

import com.google.common.base.Preconditions;
import com.google.common.base.Supplier;

public class AStarMachine<N extends AStarNode, P extends Plan> {
   private Supplier<AStarStorage> storageSupplier;

   private AStarMachine(Supplier<AStarStorage> storage) {
      this.storageSupplier = storage;
   }

   private void f(AStarGoal<N> goal, N node, N neighbour) {
      float g = node.g + goal.g(node, neighbour);
      float h = goal.h(neighbour);
      neighbour.f = g + h;
      neighbour.g = g;
      neighbour.h = h;
   }

   private AStarStorage getInitialisedStorage(AStarGoal<N> goal, N start) {
      AStarStorage storage = (AStarStorage)this.storageSupplier.get();
      storage.open(start);
      start.f = goal.getInitialCost(start);
      return storage;
   }

   public AStarMachine<N, P>.AStarState getStateFor(AStarGoal<N> goal, N start) {
      return new AStarMachine.AStarState(goal, start, this.getInitialisedStorage(goal, start));
   }

   public P run(AStarMachine<N, P>.AStarState state) {
      return this.run(state, -1);
   }

   public P run(AStarMachine<N, P>.AStarState state, int maxIterations) {
      return this.run(state.storage, state.goal, state.start, maxIterations);
   }

   private P run(AStarStorage storage, AStarGoal<N> goal, N start, int maxIterations) {
      Preconditions.checkNotNull(goal);
      Preconditions.checkNotNull(start);
      Preconditions.checkNotNull(storage);
      int iterations = 0;

      do {
         N node = (N)storage.removeBestNode();
         if (node == null) {
            return null;
         }

         if (goal.isFinished(node)) {
            return (P)node.buildPlan();
         }

         storage.close(node);

         for (AStarNode neighbour : node.getNeighbours()) {
            this.f(goal, node, (N)neighbour);
            if (storage.shouldExamine(neighbour)) {
               storage.open(neighbour);
               neighbour.parent = node;
            }
         }
      } while (maxIterations < 0 || iterations++ < maxIterations);

      return null;
   }

   public P runFully(AStarGoal<N> goal, N start) {
      return this.runFully(goal, start, -1);
   }

   public P runFully(AStarGoal<N> goal, N start, int iterations) {
      return this.run(this.getInitialisedStorage(goal, start), goal, start, iterations);
   }

   public void setStorageSupplier(Supplier<AStarStorage> newSupplier) {
      this.storageSupplier = newSupplier;
   }

   public static <N extends AStarNode, P extends Plan> AStarMachine<N, P> createWithDefaultStorage() {
      return createWithStorage(SimpleAStarStorage.FACTORY);
   }

   public static <N extends AStarNode, P extends Plan> AStarMachine<N, P> createWithStorage(Supplier<AStarStorage> storageSupplier) {
      return new AStarMachine<>(storageSupplier);
   }

   public class AStarState {
      private final AStarGoal<N> goal;
      private final N start;
      private final AStarStorage storage;

      private AStarState(AStarGoal<N> goal, N start, AStarStorage storage) {
         this.goal = goal;
         this.start = start;
         this.storage = storage;
      }

      public N getBestNode() {
         return (N)this.storage.getBestNode();
      }

      public boolean isEmpty() {
         return this.storage.getBestNode() == null;
      }
   }
}
