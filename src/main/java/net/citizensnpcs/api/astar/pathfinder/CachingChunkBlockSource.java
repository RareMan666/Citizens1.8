package net.citizensnpcs.api.astar.pathfinder;

import com.google.common.collect.Maps;
import java.util.Map;
import net.citizensnpcs.api.util.BoundingBox;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

public abstract class CachingChunkBlockSource<T> extends BlockSource {
   private final Map<CachingChunkBlockSource.ChunkCoord, CachingChunkBlockSource<T>.ChunkCache> chunkCache = Maps.newHashMap();
   private final Object[][] chunks;
   private final int chunkX;
   private final int chunkZ;
   protected final World world;

   protected CachingChunkBlockSource(Location location, float radius) {
      this(location.getWorld(), location.getBlockX(), location.getBlockZ(), radius);
   }

   protected CachingChunkBlockSource(World world, int x, int z, float radius) {
      this(world, (int)(x - radius), (int)(z - radius), (int)(x + radius), (int)(z + radius));
   }

   protected CachingChunkBlockSource(World world, int minX, int minZ, int maxX, int maxZ) {
      this.world = world;
      this.chunkX = minX >> 4;
      this.chunkZ = minZ >> 4;
      int maxChunkX = maxX >> 4;
      int maxChunkZ = maxZ >> 4;
      this.chunks = new Object[maxChunkX - this.chunkX + 1][maxChunkZ - this.chunkZ + 1];

      for (int x = this.chunkX; x < maxChunkX; x++) {
         for (int z = this.chunkZ; z < maxChunkZ; z++) {
            this.chunks[x - this.chunkX][z - this.chunkZ] = this.getChunkObject(x, z);
         }
      }
   }

   protected abstract T getChunkObject(int var1, int var2);

   @Override
   public BoundingBox getCollisionBox(int x, int y, int z) {
      if (y > 255) {
         return new BoundingBox(-1.0, -1.0, -1.0, 1.0, 1.0, 1.0);
      } else {
         T chunk = this.getSpecific(x, z);
         return chunk != null ? this.getCollisionBox(chunk, x & 15, y, z & 15) : null;
      }
   }

   protected abstract BoundingBox getCollisionBox(T var1, int var2, int var3, int var4);

   protected abstract int getLightLevel(T var1, int var2, int var3, int var4);

   @Override
   public Material getMaterialAt(int x, int y, int z) {
      if (y > 255) {
         return Material.AIR;
      } else {
         T chunk = this.getSpecific(x, z);
         return chunk != null ? this.getType(chunk, x & 15, y, z & 15) : this.world.getBlockAt(x, y, z).getType();
      }
   }

   private T getSpecific(int x, int z) {
      int xx = (x >> 4) - this.chunkX;
      int zz = (z >> 4) - this.chunkZ;
      if (xx >= 0 && xx < this.chunks.length) {
         Object[] inner = this.chunks[xx];
         if (zz >= 0 && zz < inner.length) {
            return (T)inner[zz];
         }
      }

      CachingChunkBlockSource.ChunkCoord key = new CachingChunkBlockSource.ChunkCoord(x >> 4, z >> 4);
      CachingChunkBlockSource<T>.ChunkCache prev = this.chunkCache.get(key);
      if (prev == null) {
         this.chunkCache.put(key, new CachingChunkBlockSource.ChunkCache());
      } else {
         if (prev.obj != null) {
            return prev.obj;
         }

         if (++prev.hitCount >= 2) {
            return prev.obj = this.getChunkObject(x >> 4, z >> 4);
         }
      }

      return null;
   }

   protected abstract Material getType(T var1, int var2, int var3, int var4);

   @Override
   public World getWorld() {
      return this.world;
   }

   private class ChunkCache {
      int hitCount;
      T obj;

      private ChunkCache() {
      }
   }

   private static class ChunkCoord {
      int x;
      int z;

      public ChunkCoord(int xx, int zz) {
         this.x = xx;
         this.z = zz;
      }

      @Override
      public boolean equals(Object obj) {
         if (this == obj) {
            return true;
         } else if (obj == null) {
            return false;
         } else {
            CachingChunkBlockSource.ChunkCoord other = (CachingChunkBlockSource.ChunkCoord)obj;
            return this.x == other.x && this.z == other.z;
         }
      }

      @Override
      public int hashCode() {
         int result = 31 * this.x;
         return 31 * result + this.z;
      }
   }
}
