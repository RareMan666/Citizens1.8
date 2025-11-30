package net.citizensnpcs.api.ai.tree;

public class ForwardingBehaviorGoalAdapter extends BehaviorGoalAdapter {
   private final Behavior behavior;

   public ForwardingBehaviorGoalAdapter(Behavior behavior) {
      this.behavior = behavior;
   }

   public Behavior getWrapped() {
      return this.behavior;
   }

   @Override
   public void reset() {
      this.behavior.reset();
   }

   @Override
   public BehaviorStatus run() {
      return this.behavior.run();
   }

   @Override
   public boolean shouldExecute() {
      return this.behavior.shouldExecute();
   }

   @Override
   public String toString() {
      return "ForwardingBehaviorGoalAdapter [behavior=" + this.behavior + "]";
   }
}
