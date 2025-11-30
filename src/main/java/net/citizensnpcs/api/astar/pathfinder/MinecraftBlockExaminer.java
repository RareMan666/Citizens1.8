package net.citizensnpcs.api.astar.pathfinder;

import com.google.common.base.Function;
import com.google.common.collect.Lists;
import java.util.EnumSet;
import java.util.ListIterator;
import java.util.Random;
import java.util.Set;
import net.citizensnpcs.api.ai.event.CancelReason;
import net.citizensnpcs.api.ai.event.NavigatorCallback;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.util.SpigotUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;

public class MinecraftBlockExaminer implements BlockExaminer {
   private static final Set<Material> CLIMBABLE = EnumSet.of(Material.LADDER, Material.VINE);
   private static final Set<Material> LIQUIDS = EnumSet.of(Material.WATER, Material.LAVA);
   private static final Set<Material> NOT_JUMPABLE = EnumSet.of(
      Material.SPRUCE_FENCE, Material.BIRCH_FENCE, Material.JUNGLE_FENCE, Material.ACACIA_FENCE, Material.DARK_OAK_FENCE
   );
   private static final Set<Material> UNWALKABLE = EnumSet.of(Material.AIR, Material.CACTUS);
   private static Material WEB = Material.valueOf("WEB");

   @Override
   public float getCost(BlockSource source, PathPoint point) {
      Vector pos = point.getVector();
      Material above = source.getMaterialAt(pos.getBlockX(), pos.getBlockY() + 1, pos.getBlockZ());
      Material below = source.getMaterialAt(pos.getBlockX(), pos.getBlockY() - 1, pos.getBlockZ());
      Material in = source.getMaterialAt(pos);
      if (above == WEB || in == WEB) {
         return 1.0F;
      } else if (below != Material.SOUL_SAND && below != Material.ICE) {
         if (!isLiquid(in)) {
            return 0.0F;
         } else {
            return in == Material.LAVA ? 2.0F : 1.0F;
         }
      } else {
         return 1.0F;
      }
   }

   private boolean isClimbable(Material mat) {
      return CLIMBABLE.contains(mat);
   }

   @Override
   public BlockExaminer.PassableState isPassable(BlockSource source, PathPoint point) {
      Vector pos = point.getVector();
      if (pos.getBlockY() > 0 && pos.getBlockY() < 255) {
         Material above = source.getMaterialAt(pos.getBlockX(), pos.getBlockY() + 1, pos.getBlockZ());
         Material below = source.getMaterialAt(pos.getBlockX(), pos.getBlockY() - 1, pos.getBlockZ());
         Material in = source.getMaterialAt(pos);
         boolean canStand = canStandOn(below) || isLiquid(in, below) || this.isClimbable(below);
         if (!canStand) {
            return BlockExaminer.PassableState.UNPASSABLE;
         } else {
            if (!this.isClimbable(in) || !this.isClimbable(above) && !this.isClimbable(below)) {
               if (!canStandIn(above) || !canStandIn(in)) {
                  return BlockExaminer.PassableState.UNPASSABLE;
               }
            } else {
               point.addCallback(new MinecraftBlockExaminer.LadderClimber());
            }

            if (!canJumpOn(below)) {
               if (point.getParentPoint() == null) {
                  return BlockExaminer.PassableState.UNPASSABLE;
               }

               Vector parentPos = point.getParentPoint().getVector();
               if ((parentPos.getX() != pos.getX() || parentPos.getZ() != pos.getZ()) && pos.clone().subtract(point.getParentPoint().getVector()).getY() == 1.0
                  )
                {
                  return BlockExaminer.PassableState.UNPASSABLE;
               }
            }

            return BlockExaminer.PassableState.PASSABLE;
         }
      } else {
         return BlockExaminer.PassableState.UNPASSABLE;
      }
   }

   private static boolean canJumpOn(Material mat) {
      return !NOT_JUMPABLE.contains(mat);
   }

   public static boolean canStandIn(Material... mat) {
      boolean passable = true;

      for (Material m : mat) {
         passable &= !m.isSolid();
      }

      return passable;
   }

   public static boolean canStandOn(Block block) {
      Block up = block.getRelative(BlockFace.UP);
      return canStandOn(block.getType()) && canStandIn(up.getType()) && canStandIn(up.getRelative(BlockFace.UP).getType());
   }

   public static boolean canStandOn(Material mat) {
      return !UNWALKABLE.contains(mat) && mat.isSolid();
   }

   public static Location findRandomValidLocation(Location base, int xrange, int yrange) {
      return findRandomValidLocation(base, xrange, yrange, null, new Random());
   }

   public static Location findRandomValidLocation(Location base, int xrange, int yrange, Function<Block, Boolean> filter) {
      return findRandomValidLocation(base, xrange, yrange, filter, new Random());
   }

   public static Location findRandomValidLocation(Location base, int xrange, int yrange, Function<Block, Boolean> filter, Random random) {
      for (int i = 0; i < 10; i++) {
         int x = base.getBlockX() + random.nextInt(2 * xrange + 1) - xrange;
         int y = base.getBlockY() + random.nextInt(2 * yrange + 1) - yrange;
         int z = base.getBlockZ() + random.nextInt(2 * xrange + 1) - xrange;
         if (base.getWorld().isChunkLoaded(x >> 4, z >> 4)) {
            Block block = base.getWorld().getBlockAt(x, y, z);
            if (canStandOn(block) && (filter == null || (Boolean)filter.apply(block))) {
               return block.getLocation().add(0.0, 1.0, 0.0);
            }
         }
      }

      return null;
   }

   public static Location findValidLocation(Location location, int radius) {
      Block base = location.getBlock();
      if (canStandOn(base.getRelative(BlockFace.DOWN))) {
         return location;
      } else {
         for (int y = 0; y <= radius; y++) {
            for (int x = -radius; x <= radius; x++) {
               for (int z = -radius; z <= radius; z++) {
                  if (base.getWorld().isChunkLoaded(base.getX() + x >> 4, base.getZ() + z >> 4)) {
                     Block relative = base.getRelative(x, y, z);
                     if (canStandOn(relative.getRelative(BlockFace.DOWN))) {
                        return relative.getLocation();
                     }
                  }
               }
            }
         }

         return location;
      }
   }

   public static Location findValidLocation(Location location, int radius, int yradius) {
      Block base = location.getBlock();
      if (canStandOn(base.getRelative(BlockFace.DOWN))) {
         return location;
      } else {
         for (int y = -yradius; y <= yradius; y++) {
            for (int x = -radius; x <= radius; x++) {
               for (int z = -radius; z <= radius; z++) {
                  if (base.getWorld().isChunkLoaded(base.getX() + x >> 4, base.getZ() + z >> 4)) {
                     Block relative = base.getRelative(x, y, z);
                     if (canStandOn(relative.getRelative(BlockFace.DOWN))) {
                        return relative.getLocation();
                     }
                  }
               }
            }
         }

         return location;
      }
   }

   public static boolean isDoor(Material in) {
      return in.name().contains("DOOR") && !in.name().contains("TRAPDOOR");
   }

   public static boolean isGate(Material in) {
      return in.name().contains("GATE") && !in.name().contains("GATEWAY");
   }

   public static boolean isLiquid(Material... materials) {
      for (Material mat : materials) {
         if (LIQUIDS.contains(mat)) {
            return true;
         }
      }

      return false;
   }

   public static boolean validPosition(Block in) {
      return canStandIn(in.getType()) && canStandIn(in.getRelative(BlockFace.UP).getType()) && canStandOn(in.getRelative(BlockFace.DOWN).getType());
   }

   static {
      if (!SpigotUtil.isUsing1_13API()) {
         LIQUIDS.add(Material.valueOf("STATIONARY_LAVA"));
         LIQUIDS.add(Material.valueOf("STATIONARY_WATER"));
         UNWALKABLE.add(Material.valueOf("STATIONARY_LAVA"));
         NOT_JUMPABLE.addAll(
            Lists.newArrayList(
               new Material[]{Material.valueOf("FENCE"), Material.valueOf("IRON_FENCE"), Material.valueOf("NETHER_FENCE"), Material.valueOf("COBBLE_WALL")}
            )
         );
      } else {
         try {
            UNWALKABLE.add(Material.valueOf("CAMPFIRE"));
         } catch (IllegalArgumentException var2) {
         }

         try {
            CLIMBABLE.add(Material.valueOf("SCAFFOLDING"));
         } catch (IllegalArgumentException var1) {
         }

         NOT_JUMPABLE.addAll(
            Lists.newArrayList(new Material[]{Material.valueOf("OAK_FENCE"), Material.valueOf("NETHER_BRICK_FENCE"), Material.valueOf("COBBLESTONE_WALL")})
         );
      }
   }

   private class LadderClimber implements PathPoint.PathCallback {
      boolean added = false;
      ListIterator<Block> current;

      private LadderClimber() {
      }

      @Override
      public void run(final NPC npc, Block point, ListIterator<Block> path) {
         this.current = path;
         if (!this.added && !npc.data().get("running-ladder", false)) {
            Runnable callback = new Runnable() {
               Location dummy = new Location(null, 0.0, 0.0, 0.0);

               @Override
               public void run() {
                  if (MinecraftBlockExaminer.this.isClimbable(npc.getEntity().getLocation(this.dummy).getBlock().getType())
                     && LadderClimber.this.current.next().getY() > LadderClimber.this.current.previous().getY()) {
                     npc.getEntity().setVelocity(npc.getEntity().getVelocity().setY(0.3));
                  }
               }
            };
            npc.getNavigator().getLocalParameters().addSingleUseCallback(new NavigatorCallback() {
               @Override
               public void onCompletion(CancelReason cancelReason) {
                  npc.data().set("running-ladder", false);
               }
            });
            npc.getNavigator().getLocalParameters().addRunCallback(callback);
            this.added = true;
         } else {
            this.added = true;
         }
      }
   }
}
