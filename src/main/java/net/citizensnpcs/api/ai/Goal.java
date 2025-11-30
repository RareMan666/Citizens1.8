package net.citizensnpcs.api.ai;

public interface Goal {
   void reset();

   void run(GoalSelector var1);

   boolean shouldExecute(GoalSelector var1);
}
