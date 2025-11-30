package net.citizensnpcs.api.astar.pathfinder;

import com.google.common.collect.Lists;
import java.util.List;
import net.citizensnpcs.api.util.SpigotUtil;
import org.bukkit.Material;
import org.bukkit.util.Vector;

public class FlyingBlockExaminer implements NeighbourGeneratorBlockExaminer {
   private static final Vector UP = new Vector(0, 1, 0);
   private static Material WEB = Material.valueOf("WEB");

   @Override
   public float getCost(BlockSource source, PathPoint point) {
      Vector pos = point.getVector();
      Material above = source.getMaterialAt(pos.clone().add(UP));
      Material in = source.getMaterialAt(pos);
      return above != WEB && in != WEB ? 0.0F : 0.5F;
   }

   @Override
   public List<PathPoint> getNeighbours(BlockSource source, PathPoint point) {
      List<PathPoint> neighbours = Lists.newArrayList();

      for (int x = -1; x <= 1; x++) {
         for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
               if (x != 0 || y != 0 || z != 0) {
                  Vector mod = point.getVector().clone().add(new Vector(x, y, z));
                  if (!(mod.getY() < 0.0) && !(mod.getY() > 255.0) && !mod.equals(point.getVector())) {
                     neighbours.add(point.createAtOffset(mod));
                  }
               }
            }
         }
      }

      return neighbours;
   }

   @Override
   public BlockExaminer.PassableState isPassable(BlockSource source, PathPoint point) {
      Vector pos = point.getVector();
      Material above = source.getMaterialAt(pos.clone().add(UP));
      Material in = source.getMaterialAt(pos);
      return MinecraftBlockExaminer.isLiquid(above, in)
         ? BlockExaminer.PassableState.UNPASSABLE
         : BlockExaminer.PassableState.fromBoolean(MinecraftBlockExaminer.canStandIn(above, in));
   }
}
