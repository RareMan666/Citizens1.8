package net.citizensnpcs.npc.ai;

import com.google.common.collect.Lists;
import java.util.List;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.ai.AbstractPathStrategy;
import net.citizensnpcs.api.ai.NavigatorParameters;
import net.citizensnpcs.api.ai.TargetType;
import net.citizensnpcs.api.ai.event.CancelReason;
import net.citizensnpcs.api.astar.AStarMachine;
import net.citizensnpcs.api.astar.pathfinder.BlockExaminer;
import net.citizensnpcs.api.astar.pathfinder.FlyingBlockExaminer;
import net.citizensnpcs.api.astar.pathfinder.MinecraftBlockExaminer;
import net.citizensnpcs.api.astar.pathfinder.Path;
import net.citizensnpcs.api.astar.pathfinder.VectorGoal;
import net.citizensnpcs.api.astar.pathfinder.VectorNode;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.PlayerAnimation;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public class FlyingAStarNavigationStrategy extends AbstractPathStrategy {
   private int iterations;
   private final NPC npc;
   private final NavigatorParameters parameters;
   private Path plan;
   private boolean planned;
   private AStarMachine<VectorNode, Path>.AStarState state;
   private final Location target;
   private Vector vector;
   private static final AStarMachine<VectorNode, Path> ASTAR = AStarMachine.createWithDefaultStorage();
   private static final Location NPC_LOCATION = new Location(null, 0.0, 0.0, 0.0);

   public FlyingAStarNavigationStrategy(NPC npc, Iterable<Vector> path, NavigatorParameters params) {
      super(TargetType.LOCATION);
      List<Vector> list = Lists.newArrayList(path);
      this.target = list.get(list.size() - 1).toLocation(npc.getStoredLocation().getWorld());
      this.parameters = params;
      this.npc = npc;
      this.setPlan(new Path(list));
   }

   public FlyingAStarNavigationStrategy(NPC npc, Location dest, NavigatorParameters params) {
      super(TargetType.LOCATION);
      this.target = dest;
      this.parameters = params;
      this.npc = npc;
   }

   @Override
   public Iterable<Vector> getPath() {
      return this.plan == null ? null : this.plan.getPath();
   }

   @Override
   public Location getTargetAsLocation() {
      return this.target;
   }

   private void initialisePathfinder() {
      boolean found = false;

      for (BlockExaminer examiner : this.parameters.examiners()) {
         if (examiner instanceof FlyingBlockExaminer) {
            found = true;
            break;
         }
      }

      if (!found) {
         this.parameters.examiner(new FlyingBlockExaminer());
      }

      Location location = this.npc.getEntity().getLocation();
      VectorGoal goal = new VectorGoal(this.target, (float)this.parameters.pathDistanceMargin());
      this.state = ASTAR.getStateFor(
         goal, new VectorNode(goal, location, new NMSChunkBlockSource(location, this.parameters.range()), this.parameters.examiners())
      );
   }

   public void setPlan(Path path) {
      this.plan = path;
      if (this.plan != null && !this.plan.isComplete()) {
         this.vector = this.plan.getCurrentVector();
         if (this.parameters.debug()) {
            this.plan.debug();
         }
      } else {
         this.setCancelReason(CancelReason.STUCK);
      }

      this.planned = true;
   }

   @Override
   public void stop() {
      if (this.plan != null && this.parameters.debug()) {
         this.plan.debugEnd();
      }

      this.plan = null;
   }

   @Override
   public boolean update() {
      if (!this.planned) {
         if (this.state == null) {
            this.initialisePathfinder();
         }

         int maxIterations = Settings.Setting.MAXIMUM_ASTAR_ITERATIONS.asInt();
         int iterationsPerTick = Settings.Setting.ASTAR_ITERATIONS_PER_TICK.asInt();
         Path plan = ASTAR.run(this.state, iterationsPerTick);
         if (plan == null) {
            if (this.state.isEmpty()) {
               this.setCancelReason(CancelReason.STUCK);
            }

            if (iterationsPerTick > 0 && maxIterations > 0) {
               this.iterations += iterationsPerTick;
               if (this.iterations > maxIterations) {
                  this.setCancelReason(CancelReason.STUCK);
               }
            }
         } else {
            this.setPlan(plan);
         }
      }

      if (this.getCancelReason() == null && this.plan != null && !this.plan.isComplete()) {
         Location current = this.npc.getEntity().getLocation(NPC_LOCATION);
         if (current.toVector().distanceSquared(this.vector) <= this.parameters.distanceMargin()) {
            this.plan.update(this.npc);
            if (this.plan.isComplete()) {
               return true;
            }

            this.vector = this.plan.getCurrentVector();
         }

         if (this.parameters.debug()) {
            this.npc.getEntity().getWorld().playEffect(this.vector.toLocation(this.npc.getEntity().getWorld()), Effect.ENDER_SIGNAL, 0);
         }

         if (this.npc.getEntity().getType() == EntityType.PLAYER) {
            ItemStack stack = ((Player)this.npc.getEntity()).getInventory().getChestplate();

            try {
            } catch (Exception var17) {
            }
         }

         double d0 = this.vector.getX() + 0.5 - current.getX();
         double d1 = this.vector.getY() + 0.1 - current.getY();
         double d2 = this.vector.getZ() + 0.5 - current.getZ();
         Vector velocity = this.npc.getEntity().getVelocity();
         double motX = velocity.getX();
         double motY = velocity.getY();
         double motZ = velocity.getZ();
         motX += (Math.signum(d0) * 0.5 - motX) * 0.1;
         motY += (Math.signum(d1) - motY) * 0.1;
         motZ += (Math.signum(d2) * 0.5 - motZ) * 0.1;
         velocity.setX(motX).setY(motY).setZ(motZ).multiply(this.parameters.speed());
         this.npc.getEntity().setVelocity(velocity);
         float targetYaw = (float)(Math.atan2(motZ, motX) * 180.0 / Math.PI) - 90.0F;
         float normalisedTargetYaw = (targetYaw - current.getYaw()) % 360.0F;
         if (normalisedTargetYaw >= 180.0F) {
            normalisedTargetYaw -= 360.0F;
         }

         if (normalisedTargetYaw < -180.0F) {
            normalisedTargetYaw += 360.0F;
         }

         if (this.npc.getEntity().getType() != EntityType.ENDER_DRAGON) {
            NMS.setVerticalMovement(this.npc.getEntity(), 0.5);
            NMS.setHeadYaw(this.npc.getEntity(), current.getYaw() + normalisedTargetYaw);
         }

         this.parameters.run();
         this.plan.run(this.npc);
         return false;
      } else {
         return true;
      }
   }
}
