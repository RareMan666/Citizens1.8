package net.citizensnpcs.api.ai.tree;

import net.citizensnpcs.api.ai.Goal;
import net.citizensnpcs.api.ai.GoalSelector;

public abstract class BehaviorGoalAdapter implements Goal, Behavior {
   @Override
   public void run(GoalSelector selector) {
      BehaviorStatus status = this.run();
      if (status == BehaviorStatus.RESET_AND_REMOVE) {
         selector.finishAndRemove();
      } else if (status == BehaviorStatus.FAILURE || status == BehaviorStatus.SUCCESS) {
         selector.finish();
      }
   }

   @Override
   public boolean shouldExecute(GoalSelector selector) {
      return this.shouldExecute();
   }

   public static Goal create(Behavior behavior) {
      return new ForwardingBehaviorGoalAdapter(behavior);
   }
}
