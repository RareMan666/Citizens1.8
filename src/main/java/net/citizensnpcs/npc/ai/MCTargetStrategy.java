package net.citizensnpcs.npc.ai;

import net.citizensnpcs.api.ai.AttackStrategy;
import net.citizensnpcs.api.ai.EntityTarget;
import net.citizensnpcs.api.ai.NavigatorParameters;
import net.citizensnpcs.api.ai.PathStrategy;
import net.citizensnpcs.api.ai.TargetType;
import net.citizensnpcs.api.ai.event.CancelReason;
import net.citizensnpcs.api.astar.pathfinder.MinecraftBlockExaminer;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.util.BoundingBox;
import net.citizensnpcs.util.NMS;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

public class MCTargetStrategy implements PathStrategy, EntityTarget {
   private final boolean aggro;
   private int attackTicks;
   private CancelReason cancelReason;
   private final Entity handle;
   private final NPC npc;
   private final NavigatorParameters parameters;
   private final Entity target;
   private MCTargetStrategy.TargetNavigator targetNavigator;
   private int updateCounter = -1;
   static final AttackStrategy DEFAULT_ATTACK_STRATEGY = new AttackStrategy() {
      @Override
      public boolean handle(LivingEntity attacker, LivingEntity bukkitTarget) {
         NMS.attack(attacker, bukkitTarget);
         return false;
      }
   };
   private static final Location HANDLE_LOCATION = new Location(null, 0.0, 0.0, 0.0);
   private static final Location TARGET_LOCATION = new Location(null, 0.0, 0.0, 0.0);

   public MCTargetStrategy(NPC npc, Entity target, boolean aggro, NavigatorParameters params) {
      this.npc = npc;
      this.parameters = params;
      this.handle = npc.getEntity();
      this.target = target;
      MCTargetStrategy.TargetNavigator nms = NMS.getTargetNavigator(npc.getEntity(), target, params);
      this.targetNavigator = (MCTargetStrategy.TargetNavigator)(nms != null && !params.useNewPathfinder() ? nms : new MCTargetStrategy.AStarTargeter());
      this.aggro = aggro;
   }

   private boolean canAttack() {
      BoundingBox handleBB = NMS.getBoundingBox(this.handle);
      BoundingBox targetBB = NMS.getBoundingBox(this.target);
      return this.attackTicks == 0
         && handleBB.maxY > targetBB.minY
         && handleBB.minY < targetBB.maxY
         && this.closeEnough(this.distanceSquared())
         && this.hasLineOfSight();
   }

   @Override
   public void clearCancelReason() {
      this.cancelReason = null;
   }

   private boolean closeEnough(double distance) {
      return distance <= this.parameters.attackRange();
   }

   private double distanceSquared() {
      return this.handle.getLocation(HANDLE_LOCATION).distanceSquared(this.target.getLocation(TARGET_LOCATION));
   }

   @Override
   public CancelReason getCancelReason() {
      return this.cancelReason;
   }

   @Override
   public Iterable<Vector> getPath() {
      return this.targetNavigator.getPath();
   }

   @Override
   public Entity getTarget() {
      return this.target;
   }

   @Override
   public Location getTargetAsLocation() {
      return this.getTarget().getLocation();
   }

   @Override
   public TargetType getTargetType() {
      return TargetType.ENTITY;
   }

   private boolean hasLineOfSight() {
      return ((LivingEntity)this.handle).hasLineOfSight(this.target);
   }

   @Override
   public boolean isAggressive() {
      return this.aggro;
   }

   @Override
   public void stop() {
      this.targetNavigator.stop();
   }

   @Override
   public String toString() {
      return "MCTargetStrategy [target=" + this.target + "]";
   }

   @Override
   public boolean update() {
      if (this.target != null && this.target.isValid()) {
         if (this.target.getWorld() != this.handle.getWorld()) {
            this.cancelReason = CancelReason.TARGET_MOVED_WORLD;
            return true;
         } else if (this.cancelReason != null) {
            return true;
         } else {
            if (this.parameters.straightLineTargetingDistance() > 0.0F && !(this.targetNavigator instanceof MCTargetStrategy.StraightLineTargeter)) {
               this.targetNavigator = new MCTargetStrategy.StraightLineTargeter(this.targetNavigator);
            }

            if (!this.aggro && this.distanceSquared() <= this.parameters.distanceMargin()) {
               this.stop();
               return false;
            } else {
               if (this.updateCounter == -1 || this.updateCounter++ > this.parameters.updatePathRate()) {
                  this.targetNavigator.setPath();
                  this.updateCounter = 0;
               }

               this.targetNavigator.update();
               NMS.look(this.handle, this.target);
               if (this.aggro && this.canAttack()) {
                  AttackStrategy strategy = this.parameters.attackStrategy();
                  if ((strategy == null || !strategy.handle((LivingEntity)this.handle, (LivingEntity)this.getTarget()))
                     && strategy != this.parameters.defaultAttackStrategy()) {
                     this.parameters.defaultAttackStrategy().handle((LivingEntity)this.handle, (LivingEntity)this.getTarget());
                  }

                  this.attackTicks = this.parameters.attackDelayTicks();
               }

               if (this.attackTicks > 0) {
                  this.attackTicks--;
               }

               return false;
            }
         }
      } else {
         this.cancelReason = CancelReason.TARGET_DIED;
         return true;
      }
   }

   private class AStarTargeter implements MCTargetStrategy.TargetNavigator {
      private int failureTimes = 0;
      private PathStrategy strategy;

      private AStarTargeter() {
      }

      @Override
      public Iterable<Vector> getPath() {
         return this.strategy.getPath();
      }

      @Override
      public void setPath() {
         this.setStrategy();
         this.strategy.update();
         CancelReason subReason = this.strategy.getCancelReason();
         if (subReason == CancelReason.STUCK) {
            if (this.failureTimes++ > 10) {
               MCTargetStrategy.this.cancelReason = this.strategy.getCancelReason();
            }
         } else {
            this.failureTimes = 0;
            MCTargetStrategy.this.cancelReason = this.strategy.getCancelReason();
         }
      }

      private void setStrategy() {
         Location location = (Location)MCTargetStrategy.this.parameters.entityTargetLocationMapper().apply(MCTargetStrategy.this.target);
         if (location == null) {
            throw new IllegalStateException("mapper should not return null");
         } else {
            if (!MCTargetStrategy.this.npc.isFlyable()) {
               Block block = location.getBlock();

               while (!MinecraftBlockExaminer.canStandOn(block.getRelative(BlockFace.DOWN))) {
                  block = block.getRelative(BlockFace.DOWN);
                  if (block.getY() <= 0) {
                     block = location.getBlock();
                     break;
                  }
               }

               location = block.getLocation();
            }

            this.strategy = (PathStrategy)(MCTargetStrategy.this.npc.isFlyable()
               ? new FlyingAStarNavigationStrategy(MCTargetStrategy.this.npc, location, MCTargetStrategy.this.parameters)
               : new AStarNavigationStrategy(MCTargetStrategy.this.npc, location, MCTargetStrategy.this.parameters));
         }
      }

      @Override
      public void stop() {
         if (this.strategy != null) {
            this.strategy.stop();
         }
      }

      @Override
      public void update() {
         this.strategy.update();
      }
   }

   private class StraightLineTargeter implements MCTargetStrategy.TargetNavigator {
      private PathStrategy active;
      private final MCTargetStrategy.TargetNavigator fallback;

      public StraightLineTargeter(MCTargetStrategy.TargetNavigator navigator) {
         this.fallback = navigator;
      }

      @Override
      public Iterable<Vector> getPath() {
         return this.active != null ? this.active.getPath() : this.fallback.getPath();
      }

      @Override
      public void setPath() {
         Location location = (Location)MCTargetStrategy.this.parameters.entityTargetLocationMapper().apply(MCTargetStrategy.this.target);
         if (location == null) {
            throw new IllegalStateException("mapper should not return null");
         } else {
            if (MCTargetStrategy.this.parameters.straightLineTargetingDistance() > 0.0F) {
               double distance = MCTargetStrategy.this.npc.getStoredLocation().distance(location);
               if (distance < MCTargetStrategy.this.parameters.straightLineTargetingDistance()) {
                  if (this.active == null) {
                     this.active = new StraightLineNavigationStrategy(MCTargetStrategy.this.npc, MCTargetStrategy.this.target, MCTargetStrategy.this.parameters);
                  }

                  return;
               }
            }

            this.active = null;
            this.fallback.setPath();
         }
      }

      @Override
      public void stop() {
         if (this.active != null) {
            this.active.stop();
         }

         this.fallback.stop();
      }

      @Override
      public void update() {
         if (this.active != null) {
            this.active.update();
         } else {
            this.fallback.update();
         }
      }
   }

   public interface TargetNavigator {
      Iterable<Vector> getPath();

      void setPath();

      void stop();

      void update();
   }
}
