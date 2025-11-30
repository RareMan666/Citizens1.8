package net.citizensnpcs.api.astar.pathfinder;

import net.citizensnpcs.api.util.BoundingBox;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

public class ChunkSnapshotBlockSource extends CachingChunkBlockSource<ChunkSnapshot> {
   public ChunkSnapshotBlockSource(Location location, float radius) {
      super(location, radius);
   }

   public ChunkSnapshotBlockSource(World world, int x, int z, float radius) {
      super(world, x, z, radius);
   }

   protected ChunkSnapshot getChunkObject(int x, int z) {
      return this.world.getChunkAt(x, z).getChunkSnapshot(false, false, false);
   }

   protected BoundingBox getCollisionBox(ChunkSnapshot chunk, int x, int y, int z) {
      return null;
   }

   protected int getLightLevel(ChunkSnapshot chunk, int x, int y, int z) {
      return Math.min(15, chunk.getBlockSkyLight(x, y, z) + chunk.getBlockEmittedLight(x, y, z));
   }

   protected Material getType(ChunkSnapshot chunk, int x, int y, int z) {
      return Material.getMaterial(chunk.getBlockTypeId(x, y, z));
   }
}
