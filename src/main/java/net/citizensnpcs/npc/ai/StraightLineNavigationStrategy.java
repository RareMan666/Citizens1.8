package net.citizensnpcs.npc.ai;

import net.citizensnpcs.api.ai.AbstractPathStrategy;
import net.citizensnpcs.api.ai.NavigatorParameters;
import net.citizensnpcs.api.ai.TargetType;
import net.citizensnpcs.api.astar.pathfinder.MinecraftBlockExaminer;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.Util;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

public class StraightLineNavigationStrategy extends AbstractPathStrategy {
   private Location destination;
   private final NPC npc;
   private final NavigatorParameters params;
   private Entity target;
   private static final Location NPC_LOCATION = new Location(null, 0.0, 0.0, 0.0);

   public StraightLineNavigationStrategy(NPC npc, Entity target, NavigatorParameters params) {
      super(TargetType.LOCATION);
      this.params = params;
      this.target = target;
      this.npc = npc;
      this.destination = (Location)params.entityTargetLocationMapper().apply(target);
   }

   public StraightLineNavigationStrategy(NPC npc, Location dest, NavigatorParameters params) {
      super(TargetType.LOCATION);
      this.params = params;
      this.destination = dest;
      this.npc = npc;
   }

   @Override
   public Iterable<Vector> getPath() {
      return null;
   }

   @Override
   public Location getTargetAsLocation() {
      return this.destination;
   }

   @Override
   public void stop() {
   }

   @Override
   public boolean update() {
      if (this.getCancelReason() == null && this.npc.getStoredLocation().getWorld() == this.destination.getWorld()) {
         Location currLoc = this.npc.getEntity().getLocation(NPC_LOCATION);
         if (currLoc.distance(this.destination) <= this.params.distanceMargin()) {
            return true;
         } else {
            if (this.target != null) {
               this.destination = (Location)this.params.entityTargetLocationMapper().apply(this.target);
            }

            Vector destVector = this.npc
               .getStoredLocation()
               .toVector()
               .add(this.destination.toVector().subtract(this.npc.getStoredLocation().toVector()).normalize());
            Location point = destVector.toLocation(this.destination.getWorld());
            if (!this.npc.isFlyable() && destVector.getBlockY() > currLoc.getBlockY()) {
               Block block = point.getBlock();

               while (block.getY() > currLoc.getBlockY() && !MinecraftBlockExaminer.canStandOn(block.getRelative(BlockFace.DOWN))) {
                  block = block.getRelative(BlockFace.DOWN);
                  if (block.getY() <= 0) {
                     block = point.getBlock();
                     break;
                  }
               }

               point = block.getLocation();
               destVector = point.toVector();
            }

            double dX = destVector.getX() - currLoc.getX();
            double dZ = destVector.getZ() - currLoc.getZ();
            double dY = destVector.getY() - currLoc.getY();
            double xzDistance = dX * dX + dZ * dZ;
            double distance = xzDistance + dY * dY;
            if (this.npc.isFlyable()) {
               Vector velocity = this.npc.getEntity().getVelocity();
               double motX = velocity.getX();
               double motY = velocity.getY();
               double motZ = velocity.getZ();
               motX += (Math.signum(dX) * 0.5 - motX) * 0.1;
               motY += (Math.signum(dY) - motY) * 0.1;
               motZ += (Math.signum(dZ) * 0.5 - motZ) * 0.1;
               velocity.setX(motX).setY(motY).setZ(motZ).multiply(this.params.speed());
               this.npc.getEntity().setVelocity(velocity);
               float targetYaw = (float)(Math.atan2(motZ, motX) * 180.0 / Math.PI) - 90.0F;
               float normalisedTargetYaw = targetYaw - currLoc.getYaw();

               while (normalisedTargetYaw >= 180.0F) {
                  normalisedTargetYaw -= 360.0F;
               }

               while (normalisedTargetYaw < -180.0F) {
                  normalisedTargetYaw += 360.0F;
               }

               if (this.npc.getEntity().getType() != EntityType.ENDER_DRAGON) {
                  NMS.setVerticalMovement(this.npc.getEntity(), 0.5);
                  NMS.setHeadYaw(this.npc.getEntity(), currLoc.getYaw() + normalisedTargetYaw);
               }
            } else if (this.npc.getEntity() instanceof LivingEntity) {
               NMS.setDestination(this.npc.getEntity(), destVector.getX(), destVector.getY(), destVector.getZ(), this.params.speed());
            } else {
               Vector dir = destVector.subtract(this.npc.getEntity().getLocation().toVector()).normalize().multiply(0.2);
               Material in = this.npc.getEntity().getLocation().getBlock().getType();
               if (distance > 0.0 && dY >= 1.0 && xzDistance <= 2.75 || dY >= 0.2 && MinecraftBlockExaminer.isLiquid(in)) {
                  dir.add(new Vector(0.0, 0.75, 0.0));
               }

               Util.faceLocation(this.npc.getEntity(), destVector.toLocation(this.npc.getEntity().getWorld()));
               this.npc.getEntity().setVelocity(dir);
            }

            this.params.run();
            return false;
         }
      } else {
         return true;
      }
   }
}
