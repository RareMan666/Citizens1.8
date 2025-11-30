package net.citizensnpcs.api.ai;

import net.citizensnpcs.api.astar.pathfinder.MinecraftBlockExaminer;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

public class TeleportStuckAction implements StuckAction {
   private static final Location CACHE_LOC = new Location(null, 0.0, 0.0, 0.0);
   public static TeleportStuckAction INSTANCE = new TeleportStuckAction();
   private static final int MAX_ITERATIONS = 10;
   private static final double RANGE = 10.0;

   private TeleportStuckAction() {
   }

   private boolean canStand(Block block) {
      return MinecraftBlockExaminer.canStandIn(block.getType()) && MinecraftBlockExaminer.canStandIn(block.getRelative(BlockFace.UP).getType());
   }

   @Override
   public boolean run(NPC npc, Navigator navigator) {
      if (!npc.isSpawned()) {
         return false;
      } else {
         Location base = navigator.getTargetAsLocation();
         if (base != null && (npc.getEntity().getWorld() != base.getWorld() || !(npc.getEntity().getLocation(CACHE_LOC).distanceSquared(base) <= 10.0))) {
            Block block = base.getBlock();

            for (int iterations = 0; !this.canStand(block); block = block.getRelative(BlockFace.UP)) {
               if (iterations++ >= 10) {
                  block = base.getBlock();
                  break;
               }
            }

            npc.teleport(block.getLocation(), TeleportCause.PLUGIN);
            return false;
         } else {
            return true;
         }
      }
   }
}
