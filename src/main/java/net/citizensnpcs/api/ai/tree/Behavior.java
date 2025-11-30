package net.citizensnpcs.api.ai.tree;

public interface Behavior {
   void reset();

   BehaviorStatus run();

   boolean shouldExecute();
}
