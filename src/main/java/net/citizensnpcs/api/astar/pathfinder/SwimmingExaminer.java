package net.citizensnpcs.api.astar.pathfinder;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.util.SpigotUtil;
import org.bukkit.Material;
import org.bukkit.entity.WaterMob;
import org.bukkit.util.Vector;

public class SwimmingExaminer implements BlockExaminer {
   private boolean canSwimInLava;
   private final NPC npc;

   public SwimmingExaminer(NPC npc) {
      this.npc = npc;
   }

   public boolean canSwimInLava() {
      return this.canSwimInLava;
   }

   @Override
   public float getCost(BlockSource source, PathPoint point) {
      if (SpigotUtil.isUsing1_13API() && this.npc.getEntity() instanceof WaterMob) {
         Material in = source.getMaterialAt(point.getVector());
         if (!MinecraftBlockExaminer.isLiquid(in)) {
            return 0.5F;
         }
      }

      return 0.0F;
   }

   @Override
   public BlockExaminer.PassableState isPassable(BlockSource source, PathPoint point) {
      Material in = source.getMaterialAt(point.getVector());
      if (!MinecraftBlockExaminer.isLiquid(in)) {
         return BlockExaminer.PassableState.IGNORE;
      } else if (SpigotUtil.isUsing1_13API() && this.npc.getEntity() instanceof WaterMob) {
         return BlockExaminer.PassableState.PASSABLE;
      } else {
         Material above = source.getMaterialAt(point.getVector().add(new Vector(0, 1, 0)));
         BlockExaminer.PassableState canSwim = !this.isSwimmableLiquid(above) && !MinecraftBlockExaminer.canStandIn(above)
            ? BlockExaminer.PassableState.UNPASSABLE
            : BlockExaminer.PassableState.PASSABLE;
         if (point.getParentPoint() == null) {
            return canSwim;
         } else if (point.getVector().getBlockY() < point.getParentPoint().getVector().getBlockY()) {
            if (!this.isSwimmableLiquid(source.getMaterialAt(point.getParentPoint().getVector()))) {
               return canSwim;
            } else {
               return this.isSwimming() ? BlockExaminer.PassableState.UNPASSABLE : BlockExaminer.PassableState.PASSABLE;
            }
         } else {
            return canSwim;
         }
      }
   }

   private boolean isSwimmableLiquid(Material material) {
      return material != Material.LAVA && (SpigotUtil.isUsing1_13API() || material != Material.valueOf("STATIONARY_LAVA"))
         ? material == Material.WATER || !SpigotUtil.isUsing1_13API() && material == Material.valueOf("STATIONARY_WATER")
         : this.canSwimInLava();
   }

   public boolean isSwimming() {
      return this.npc.data().get("swim", true);
   }

   public void setCanSwimInLava(boolean canSwimInLava) {
      this.canSwimInLava = canSwimInLava;
   }
}
