package net.citizensnpcs.api.astar;

public interface AStarGoal<T extends AStarNode> {
   float g(T var1, T var2);

   float getInitialCost(T var1);

   float h(T var1);

   boolean isFinished(T var1);
}
