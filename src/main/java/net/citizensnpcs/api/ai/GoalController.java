package net.citizensnpcs.api.ai;

import net.citizensnpcs.api.ai.tree.Behavior;

public interface GoalController extends Runnable, Iterable<GoalController.GoalEntry> {
   void addBehavior(Behavior var1, int var2);

   void addGoal(Goal var1, int var2);

   void addPrioritisableGoal(PrioritisableGoal var1);

   void cancelCurrentExecution();

   void clear();

   boolean isExecutingGoal();

   boolean isPaused();

   void removeBehavior(Behavior var1);

   void removeGoal(Goal var1);

   void setPaused(boolean var1);

   public interface GoalEntry extends Comparable<GoalController.GoalEntry> {
      Behavior getBehavior();

      Goal getGoal();

      int getPriority();
   }
}
