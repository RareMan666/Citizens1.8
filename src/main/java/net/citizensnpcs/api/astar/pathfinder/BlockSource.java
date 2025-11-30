package net.citizensnpcs.api.astar.pathfinder;

import net.citizensnpcs.api.util.BoundingBox;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.util.Vector;

public abstract class BlockSource {
   public abstract BoundingBox getCollisionBox(int var1, int var2, int var3);

   public BoundingBox getCollisionBox(Vector pos) {
      return this.getCollisionBox(pos.getBlockX(), pos.getBlockY(), pos.getBlockZ());
   }

   public abstract Material getMaterialAt(int var1, int var2, int var3);

   public Material getMaterialAt(Vector pos) {
      return this.getMaterialAt(pos.getBlockX(), pos.getBlockY(), pos.getBlockZ());
   }

   public abstract World getWorld();
}
