package net.citizensnpcs.api.ai;

import com.google.common.base.Function;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import net.citizensnpcs.api.ai.event.NavigatorCallback;
import net.citizensnpcs.api.astar.pathfinder.BlockExaminer;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

public class NavigatorParameters implements Cloneable {
   private int attackDelayTicks = 20;
   private double attackRange;
   private AttackStrategy attackStrategy;
   private boolean avoidWater;
   private float baseSpeed = 1.0F;
   private List<NavigatorCallback> callbacks = Lists.newArrayList();
   private boolean debug;
   private AttackStrategy defaultStrategy;
   private double distanceMargin = 2.0;
   private List<BlockExaminer> examiners = Lists.newArrayList();
   private Function<Navigator, Location> lookAtFunction;
   private Function<Entity, Location> mapper;
   private double pathDistanceMargin = 1.0;
   private float range;
   private List<Runnable> runCallbacks = Lists.newArrayList();
   private float speedModifier = 1.0F;
   private int stationaryTicks = -1;
   private float straightLineTargetingDistance;
   private StuckAction stuckAction;
   private int updatePathRate;
   private boolean useNewPathfinder;
   private static final Function<Entity, Location> DEFAULT_MAPPER = new Function<Entity, Location>() {
      Location location = new Location(null, 0.0, 0.0, 0.0);

      public Location apply(Entity input) {
         return input.getLocation(this.location);
      }
   };

   public NavigatorParameters addRunCallback(Runnable callback) {
      this.runCallbacks.add(callback);
      return this;
   }

   public NavigatorParameters addSingleUseCallback(NavigatorCallback callback) {
      this.callbacks.add(callback);
      return this;
   }

   public int attackDelayTicks() {
      return this.attackDelayTicks;
   }

   public NavigatorParameters attackDelayTicks(int ticks) {
      this.attackDelayTicks = ticks;
      return this;
   }

   public double attackRange() {
      return this.attackRange;
   }

   public NavigatorParameters attackRange(double range) {
      this.attackRange = range;
      return this;
   }

   public AttackStrategy attackStrategy() {
      return this.attackStrategy == null ? this.defaultStrategy : this.attackStrategy;
   }

   public void attackStrategy(AttackStrategy strategy) {
      this.attackStrategy = strategy;
   }

   public boolean avoidWater() {
      return this.avoidWater;
   }

   public NavigatorParameters avoidWater(boolean avoidWater) {
      this.avoidWater = avoidWater;
      return this;
   }

   public float baseSpeed() {
      return this.baseSpeed;
   }

   public NavigatorParameters baseSpeed(float speed) {
      this.baseSpeed = speed;
      return this;
   }

   public Iterable<NavigatorCallback> callbacks() {
      return this.callbacks;
   }

   public NavigatorParameters clearExaminers() {
      this.examiners.clear();
      return this;
   }

   public NavigatorParameters clone() {
      try {
         NavigatorParameters clone = (NavigatorParameters)super.clone();
         if (this.callbacks instanceof ArrayList) {
            clone.callbacks = (List<NavigatorCallback>)((ArrayList)this.callbacks).clone();
         }

         if (this.examiners instanceof ArrayList) {
            clone.examiners = (List<BlockExaminer>)((ArrayList)this.examiners).clone();
         }

         if (this.runCallbacks instanceof ArrayList) {
            clone.runCallbacks = (List<Runnable>)((ArrayList)this.runCallbacks).clone();
         }

         return clone;
      } catch (CloneNotSupportedException var2) {
         return null;
      }
   }

   public boolean debug() {
      return this.debug;
   }

   public NavigatorParameters debug(boolean debug) {
      this.debug = debug;
      return this;
   }

   public AttackStrategy defaultAttackStrategy() {
      return this.defaultStrategy;
   }

   public NavigatorParameters defaultAttackStrategy(AttackStrategy defaultStrategy) {
      this.defaultStrategy = defaultStrategy;
      return this;
   }

   public double distanceMargin() {
      return this.distanceMargin;
   }

   public NavigatorParameters distanceMargin(double newMargin) {
      this.distanceMargin = newMargin;
      return this;
   }

   public Function<Entity, Location> entityTargetLocationMapper() {
      return this.mapper != null ? this.mapper : DEFAULT_MAPPER;
   }

   public NavigatorParameters entityTargetLocationMapper(Function<Entity, Location> mapper) {
      this.mapper = mapper;
      return this;
   }

   public NavigatorParameters examiner(BlockExaminer examiner) {
      this.examiners.add(examiner);
      return this;
   }

   public BlockExaminer[] examiners() {
      return this.examiners.toArray(new BlockExaminer[this.examiners.size()]);
   }

   public Function<Navigator, Location> lookAtFunction() {
      return this.lookAtFunction;
   }

   public NavigatorParameters lookAtFunction(Function<Navigator, Location> lookAt) {
      this.lookAtFunction = lookAt;
      return this;
   }

   public float modifiedSpeed(float toModify) {
      return toModify * this.speedModifier();
   }

   public double pathDistanceMargin() {
      return this.pathDistanceMargin;
   }

   public NavigatorParameters pathDistanceMargin(double distance) {
      this.pathDistanceMargin = distance;
      return this;
   }

   public float range() {
      return this.range;
   }

   public NavigatorParameters range(float range) {
      this.range = range;
      return this;
   }

   public NavigatorParameters removeRunCallback(Runnable runnable) {
      this.runCallbacks.remove(runnable);
      return this;
   }

   public void run() {
      for (int i = 0; i < this.runCallbacks.size(); i++) {
         this.runCallbacks.get(i).run();
      }
   }

   public float speed() {
      return this.modifiedSpeed(this.baseSpeed);
   }

   @Deprecated
   public NavigatorParameters speed(float speed) {
      this.baseSpeed = speed;
      return this;
   }

   public float speedModifier() {
      return this.speedModifier;
   }

   public NavigatorParameters speedModifier(float percent) {
      this.speedModifier = percent;
      return this;
   }

   public int stationaryTicks() {
      return this.stationaryTicks;
   }

   public NavigatorParameters stationaryTicks(int ticks) {
      this.stationaryTicks = ticks;
      return this;
   }

   public float straightLineTargetingDistance() {
      return this.straightLineTargetingDistance;
   }

   public NavigatorParameters straightLineTargetingDistance(float distance) {
      this.straightLineTargetingDistance = distance;
      return this;
   }

   public StuckAction stuckAction() {
      return this.stuckAction;
   }

   public NavigatorParameters stuckAction(StuckAction action) {
      this.stuckAction = action;
      return this;
   }

   public int updatePathRate() {
      return this.updatePathRate;
   }

   public NavigatorParameters updatePathRate(int rate) {
      this.updatePathRate = rate;
      return this;
   }

   public boolean useNewPathfinder() {
      return this.useNewPathfinder;
   }

   public NavigatorParameters useNewPathfinder(boolean use) {
      this.useNewPathfinder = use;
      return this;
   }
}
