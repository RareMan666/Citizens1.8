package net.citizensnpcs.util;

import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;

public class ChunkCoord {
   public final UUID worldUUID;
   public final int x;
   public final int z;
   private static boolean SUPPORTS_FORCE_LOADED = true;

   public ChunkCoord(Chunk chunk) {
      this(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
   }

   public ChunkCoord(Location loc) {
      this(loc.getWorld().getUID(), loc.getBlockX() >> 4, loc.getBlockZ() >> 4);
   }

   public ChunkCoord(UUID worldUUID, int x, int z) {
      this.x = x;
      this.z = z;
      this.worldUUID = worldUUID;
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj != null && this.getClass() == obj.getClass()) {
         ChunkCoord other = (ChunkCoord)obj;
         if (this.worldUUID == null) {
            if (other.worldUUID != null) {
               return false;
            }
         } else if (!this.worldUUID.equals(other.worldUUID)) {
            return false;
         }

         return this.x == other.x && this.z == other.z;
      } else {
         return false;
      }
   }

   public Chunk getChunk() {
      return Bukkit.getWorld(this.worldUUID).getChunkAt(this.x, this.z);
   }

   @Override
   public int hashCode() {
      int prime = 31;
      return 31 * (31 * (31 + (this.worldUUID == null ? 0 : this.worldUUID.hashCode())) + this.x) + this.z;
   }

   public void setForceLoaded(boolean b) {
      Chunk chunk = this.getChunk();
      if (chunk != null && SUPPORTS_FORCE_LOADED) {
         try {
             SUPPORTS_FORCE_LOADED = false;
         } catch (NoSuchMethodError var4) {
         }
      }
   }

   @Override
   public String toString() {
      return "[" + this.x + "," + this.z + "]";
   }
}
