package net.citizensnpcs.api.astar.pathfinder;

import java.util.concurrent.Callable;
import net.citizensnpcs.api.util.BoundingBox;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

public class AsyncChunkSnapshotBlockSource extends CachingChunkBlockSource<ChunkSnapshot> {
   public AsyncChunkSnapshotBlockSource(Location location, float radius) {
      super(location, radius);
   }

   public AsyncChunkSnapshotBlockSource(World world, int x, int z, float radius) {
      super(world, x, z, radius);
   }

   protected ChunkSnapshot getChunkObject(int x, int z) {
      Callable<ChunkSnapshot> call = () -> this.world.getChunkAt(x, z).getChunkSnapshot(false, false, false);

      try {
         return !Bukkit.isPrimaryThread() ? (ChunkSnapshot)Bukkit.getScheduler().callSyncMethod(null, call).get() : call.call();
      } catch (Exception var5) {
         var5.printStackTrace();
         return null;
      }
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
