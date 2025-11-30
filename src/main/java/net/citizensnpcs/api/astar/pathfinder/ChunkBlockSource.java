package net.citizensnpcs.api.astar.pathfinder;

import net.citizensnpcs.api.util.BoundingBox;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

public class ChunkBlockSource extends CachingChunkBlockSource<Chunk> {
   public ChunkBlockSource(Location location, float radius) {
      super(location, radius);
   }

   public ChunkBlockSource(World world, int x, int z, float radius) {
      super(world, x, z, radius);
   }

   protected Chunk getChunkObject(int x, int z) {
      return this.world.getChunkAt(x, z);
   }

   protected BoundingBox getCollisionBox(Chunk chunk, int x, int y, int z) {
      return null;
   }

   protected int getLightLevel(Chunk chunk, int x, int y, int z) {
      return chunk.getBlock(x, y, z).getLightLevel();
   }

   protected Material getType(Chunk chunk, int x, int y, int z) {
      return chunk.getBlock(x, y, z).getType();
   }
}
