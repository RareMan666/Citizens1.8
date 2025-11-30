package net.citizensnpcs.api.ai;

import com.google.common.base.Preconditions;
import com.google.common.collect.Lists;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorGoalAdapter;
import net.citizensnpcs.api.ai.tree.ForwardingBehaviorGoalAdapter;

public class SimpleGoalController implements GoalController {
   private final List<Goal> executingGoals = Lists.newArrayList();
   private int executingPriority = -1;
   private Goal executingRootGoal;
   private boolean hasPrioritisableGoal;
   private volatile boolean paused;
   private final List<GoalController.GoalEntry> possibleGoals = Lists.newArrayList();
   private final GoalSelector selector = new SimpleGoalController.SimpleGoalSelector();

   @Override
   public void addBehavior(Behavior behavior, int priority) {
      if (behavior instanceof Goal) {
         this.addGoal((Goal)behavior, priority);
      } else {
         this.addGoal(BehaviorGoalAdapter.create(behavior), priority);
      }
   }

   @Override
   public void addGoal(Goal goal, int priority) {
      Preconditions.checkNotNull(goal, "goal cannot be null");
      Preconditions.checkState(priority > 0 && priority < Integer.MAX_VALUE, "priority must be greater than 0");
      SimpleGoalEntry entry = new SimpleGoalEntry(goal, priority);
      if (!this.possibleGoals.contains(entry)) {
         this.possibleGoals.add(entry);
         Collections.sort(this.possibleGoals);
      }
   }

   private void addGoalToExecution(Goal goal) {
      this.executingGoals.add(goal);
      goal.run(this.selector);
   }

   @Override
   public void addPrioritisableGoal(final PrioritisableGoal goal) {
      Preconditions.checkNotNull(goal, "goal cannot be null");
      this.possibleGoals
         .add(
            new GoalController.GoalEntry() {
               public int compareTo(GoalController.GoalEntry o) {
                  int priority = this.getPriority();
                  return o.getPriority() > priority ? 1 : (o.getPriority() < priority ? -1 : 0);
               }

               @Override
               public Behavior getBehavior() {
                  return goal instanceof Behavior
                     ? (Behavior)goal
                     : (goal instanceof ForwardingBehaviorGoalAdapter ? ((ForwardingBehaviorGoalAdapter)goal).getWrapped() : null);
               }

               @Override
               public Goal getGoal() {
                  return goal;
               }

               @Override
               public int getPriority() {
                  return goal.getPriority();
               }
            }
         );
      this.hasPrioritisableGoal = true;
   }

   @Override
   public void cancelCurrentExecution() {
      this.finishCurrentGoalExecution();
   }

   @Override
   public void clear() {
      this.finishCurrentGoalExecution();
      this.possibleGoals.clear();
   }

   private void finishCurrentGoalExecution() {
      if (this.executingRootGoal != null) {
         this.resetGoalList();
         this.executingPriority = -1;
         this.executingRootGoal = null;
      }
   }

   @Override
   public boolean isExecutingGoal() {
      return this.executingRootGoal != null;
   }

   @Override
   public boolean isPaused() {
      return this.paused;
   }

   @Override
   public Iterator<GoalController.GoalEntry> iterator() {
      final Iterator<GoalController.GoalEntry> itr = this.possibleGoals.iterator();
      return new Iterator<GoalController.GoalEntry>() {
         GoalController.GoalEntry cur;

         @Override
         public boolean hasNext() {
            return itr.hasNext();
         }

         public GoalController.GoalEntry next() {
            return this.cur = itr.next();
         }

         @Override
         public void remove() {
            itr.remove();
            if (this.cur.getGoal() == SimpleGoalController.this.executingRootGoal) {
               SimpleGoalController.this.finishCurrentGoalExecution();
            }
         }
      };
   }

   @Override
   public void removeBehavior(Behavior behavior) {
      for (int i = 0; i < this.possibleGoals.size(); i++) {
         Goal test = this.possibleGoals.get(i).getGoal();
         if (test.equals(behavior)) {
            this.possibleGoals.remove(i--);
            if (test == this.executingRootGoal) {
               this.finishCurrentGoalExecution();
            }
         }
      }
   }

   @Override
   public void removeGoal(Goal goal) {
      Preconditions.checkNotNull(goal, "goal cannot be null");

      for (int j = 0; j < this.possibleGoals.size(); j++) {
         Goal test = this.possibleGoals.get(j).getGoal();
         if (test.equals(goal)) {
            this.possibleGoals.remove(j--);
            if (test == this.executingRootGoal) {
               this.finishCurrentGoalExecution();
            }
         }
      }

      if (goal instanceof PrioritisableGoal) {
         boolean foundOther = false;

         for (GoalController.GoalEntry test : this.possibleGoals) {
            if (test.getGoal() instanceof PrioritisableGoal) {
               foundOther = true;
               break;
            }
         }

         if (!foundOther) {
            this.hasPrioritisableGoal = false;
         }
      }
   }

   private void resetGoalList() {
      for (int i = 0; i < this.executingGoals.size(); i++) {
         this.executingGoals.get(i).reset();
      }

      this.executingGoals.clear();
   }

   @Override
   public void run() {
      if (!this.possibleGoals.isEmpty() && !this.paused) {
         this.trySelectGoal();

         for (int i = 0; i < this.executingGoals.size(); i++) {
            Goal goal = this.executingGoals.get(i);
            goal.run(this.selector);
         }
      }
   }

   @Override
   public void setPaused(boolean paused) {
      this.paused = paused;
   }

   private void setupExecution(GoalController.GoalEntry entry) {
      this.finishCurrentGoalExecution();
      this.executingPriority = entry.getPriority();
      this.executingRootGoal = entry.getGoal();
      this.addGoalToExecution(entry.getGoal());
   }

   private void trySelectGoal() {
      int searchPriority = Math.max(this.executingPriority, 1);
      if (this.hasPrioritisableGoal) {
         Collections.sort(this.possibleGoals);
      }

      for (int i = this.possibleGoals.size() - 1; i >= 0; i--) {
         GoalController.GoalEntry entry = this.possibleGoals.get(i);
         if (searchPriority > entry.getPriority()) {
            return;
         }

         if (entry.getGoal() != this.executingRootGoal && entry.getGoal().shouldExecute(this.selector)) {
            if (i == 0) {
               this.setupExecution(entry);
               return;
            }

            for (int j = i - 1; j >= 0; j--) {
               GoalController.GoalEntry next = this.possibleGoals.get(j);
               boolean unequalPriorities = next.getPriority() != entry.getPriority();
               if (unequalPriorities || j == 0) {
                  if (unequalPriorities) {
                     j++;
                  }

                  int ran = (int)Math.floor(Math.random() * (i - j + 1) + j);
                  if (ran < this.possibleGoals.size() && ran >= 0) {
                     GoalController.GoalEntry selected = this.possibleGoals.get(ran);
                     if (selected.getPriority() != entry.getPriority()) {
                        this.setupExecution(entry);
                     } else {
                        this.setupExecution(selected);
                     }
                     break;
                  }

                  this.setupExecution(entry);
                  break;
               }
            }

            return;
         }
      }
   }

   public class SimpleGoalSelector implements GoalSelector {
      @Override
      public void finish() {
         SimpleGoalController.this.finishCurrentGoalExecution();
      }

      @Override
      public void finishAndRemove() {
         Goal toRemove = SimpleGoalController.this.executingRootGoal;
         this.finish();
         if (toRemove != null) {
            SimpleGoalController.this.removeGoal(toRemove);
         }
      }

      @Override
      public void select(Goal goal) {
         SimpleGoalController.this.resetGoalList();
         SimpleGoalController.this.addGoalToExecution(goal);
      }

      @Override
      public void selectAdditional(Goal... goals) {
         for (Goal goal : goals) {
            SimpleGoalController.this.addGoalToExecution(goal);
         }
      }
   }
}
