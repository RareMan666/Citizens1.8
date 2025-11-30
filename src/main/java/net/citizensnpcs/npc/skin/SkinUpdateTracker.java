package net.citizensnpcs.npc.skin;

import com.google.common.base.Preconditions;
import com.google.common.base.Predicates;
import com.google.common.collect.Iterables;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class SkinUpdateTracker {
   private final Map<SkinnableEntity, Void> navigating = new WeakHashMap<>(25);
   private final Map<UUID, SkinUpdateTracker.PlayerTracker> playerTrackers = new HashMap<>(Math.max(128, Bukkit.getMaxPlayers() / 2));
   private final Map<String, NPCRegistry> registries;
   private final SkinUpdateTracker.NPCNavigationUpdater updater = new SkinUpdateTracker.NPCNavigationUpdater();
   private static final Location CACHE_LOCATION = new Location(null, 0.0, 0.0, 0.0);
   private static final float FIELD_OF_VIEW = 70.0F;
   private static final int MOVEMENT_SKIN_UPDATE_DISTANCE = 2500;
   private static final Location NPC_LOCATION = new Location(null, 0.0, 0.0, 0.0);

   public SkinUpdateTracker(Map<String, NPCRegistry> registries) {
      Preconditions.checkNotNull(registries);
      this.registries = registries;
      this.updater.runTaskTimer(CitizensAPI.getPlugin(), 1L, 1L);
      new SkinUpdateTracker.NPCNavigationTracker().runTaskTimer(CitizensAPI.getPlugin(), 3L, 7L);
   }

   private boolean canSee(Player player, SkinnableEntity skinnable, boolean checkFov) {
      Player entity = skinnable.getBukkitEntity();
      if (entity == null) {
         return false;
      } else if (!player.canSee(entity)) {
         return false;
      } else if (!player.getWorld().equals(entity.getWorld())) {
         return false;
      } else {
         Location playerLoc = player.getLocation(CACHE_LOCATION);
         Location skinLoc = entity.getLocation(NPC_LOCATION);
         double viewDistance = Settings.Setting.NPC_SKIN_VIEW_DISTANCE.asDouble();
         viewDistance *= viewDistance;
         if (playerLoc.distanceSquared(skinLoc) > viewDistance) {
            return false;
         } else if (checkFov) {
            double deltaX = skinLoc.getX() - playerLoc.getX();
            double deltaZ = skinLoc.getZ() - playerLoc.getZ();
            double angle = Math.atan2(deltaX, deltaZ);
            float skinYaw = Util.clampYaw(-((float)Math.toDegrees(angle)));
            float playerYaw = Util.clampYaw(playerLoc.getYaw());
            float upperBound = Util.clampYaw(playerYaw + 70.0F);
            float lowerBound = Util.clampYaw(playerYaw - 70.0F);
            if (upperBound == -180.0 && playerYaw > 0.0F) {
               upperBound = 0.0F;
            }

            boolean hasMoved;
            if (!(playerYaw - 90.0F < -180.0F) && !(playerYaw + 90.0F > 180.0F)) {
               hasMoved = skinYaw < lowerBound || skinYaw > upperBound;
            } else {
               hasMoved = skinYaw > lowerBound && skinYaw < upperBound;
            }

            return hasMoved;
         } else {
            return true;
         }
      }
   }

   private Iterable<NPC> getAllNPCs() {
      return Iterables.filter(Iterables.concat(CitizensAPI.getNPCRegistry(), Iterables.concat(this.registries.values())), Predicates.notNull());
   }

   private List<SkinnableEntity> getNearbyNPCs(Player player, boolean reset, boolean checkFov) {
      List<SkinnableEntity> results = new ArrayList<>();
      SkinUpdateTracker.PlayerTracker tracker = this.getTracker(player, reset);

      for (NPC npc : this.getAllNPCs()) {
         SkinnableEntity skinnable = this.getSkinnable(npc);
         if (skinnable != null && (!checkFov || !tracker.fovVisibleSkins.contains(skinnable)) && this.canSee(player, skinnable, checkFov)) {
            results.add(skinnable);
         }
      }

      return results;
   }

   private void getNewVisibleNavigating(Player player, Collection<SkinnableEntity> output) {
      SkinUpdateTracker.PlayerTracker tracker = this.getTracker(player, false);

      for (SkinnableEntity skinnable : this.navigating.keySet()) {
         if (!tracker.fovVisibleSkins.contains(skinnable) && this.canSee(player, skinnable, true)) {
            output.add(skinnable);
         }
      }
   }

   @Nullable
   private SkinnableEntity getSkinnable(NPC npc) {
      Entity entity = npc.getEntity();
      if (entity == null) {
         return null;
      } else {
         return entity instanceof SkinnableEntity ? (SkinnableEntity)entity : null;
      }
   }

   private SkinUpdateTracker.PlayerTracker getTracker(Player player, boolean reset) {
      SkinUpdateTracker.PlayerTracker tracker = this.playerTrackers.get(player.getUniqueId());
      if (tracker == null) {
         tracker = new SkinUpdateTracker.PlayerTracker(player);
         this.playerTrackers.put(player.getUniqueId(), tracker);
      } else if (reset) {
         tracker.hardReset(player);
      }

      return tracker;
   }

   public void onNPCDespawn(NPC npc) {
      Preconditions.checkNotNull(npc);
      SkinnableEntity skinnable = this.getSkinnable(npc);
      if (skinnable != null) {
         this.navigating.remove(skinnable);

         for (SkinUpdateTracker.PlayerTracker tracker : this.playerTrackers.values()) {
            tracker.fovVisibleSkins.remove(skinnable);
         }
      }
   }

   public void onNPCNavigationBegin(NPC npc) {
      Preconditions.checkNotNull(npc);
      SkinnableEntity skinnable = this.getSkinnable(npc);
      if (skinnable != null) {
         this.navigating.put(skinnable, null);
      }
   }

   public void onNPCNavigationComplete(NPC npc) {
      Preconditions.checkNotNull(npc);
      SkinnableEntity skinnable = this.getSkinnable(npc);
      if (skinnable != null) {
         this.navigating.remove(skinnable);
      }
   }

   public void onNPCSpawn(NPC npc) {
      Preconditions.checkNotNull(npc);
      SkinnableEntity skinnable = this.getSkinnable(npc);
      if (skinnable != null) {
         this.resetNearbyPlayers(skinnable);
      }
   }

   public void onPlayerMove(Player player) {
      Preconditions.checkNotNull(player);
      SkinUpdateTracker.PlayerTracker updateTracker = this.playerTrackers.get(player.getUniqueId());
      if (updateTracker != null) {
         if (updateTracker.shouldUpdate(player)) {
            this.updatePlayer(player, 10L, false);
         }
      }
   }

   public void removePlayer(UUID playerId) {
      Preconditions.checkNotNull(playerId);
      this.playerTrackers.remove(playerId);
   }

   public void reset() {
      for (Player player : Bukkit.getOnlinePlayers()) {
         if (!player.hasMetadata("NPC")) {
            SkinUpdateTracker.PlayerTracker tracker = this.playerTrackers.get(player.getUniqueId());
            if (tracker != null) {
               tracker.hardReset(player);
            }
         }
      }
   }

   private void resetNearbyPlayers(SkinnableEntity skinnable) {
      Entity entity = skinnable.getBukkitEntity();
      if (entity != null && entity.isValid()) {
         double viewDistance = Settings.Setting.NPC_SKIN_VIEW_DISTANCE.asDouble();
         viewDistance *= viewDistance;
         Location location = entity.getLocation(NPC_LOCATION);

         for (Player player : entity.getWorld().getPlayers()) {
            if (!player.hasMetadata("NPC")) {
               Location ploc = player.getLocation(CACHE_LOCATION);
               if (ploc.getWorld() == location.getWorld()) {
                  double distanceSquared = ploc.distanceSquared(location);
                  if (!(distanceSquared > viewDistance)) {
                     SkinUpdateTracker.PlayerTracker tracker = this.playerTrackers.get(player.getUniqueId());
                     if (tracker != null) {
                        tracker.hardReset(player);
                     }
                  }
               }
            }
         }
      }
   }

   public void updatePlayer(final Player player, long delay, final boolean reset) {
      if (!player.hasMetadata("NPC")) {
         (new BukkitRunnable() {
            public void run() {
               for (SkinnableEntity skinnable : SkinUpdateTracker.this.getNearbyNPCs(player, reset, false)) {
                  skinnable.getSkinTracker().updateViewer(player);
               }
            }
         }).runTaskLater(CitizensAPI.getPlugin(), delay);
      }
   }

   private class NPCNavigationTracker extends BukkitRunnable {
      private NPCNavigationTracker() {
      }

      public void run() {
         if (!SkinUpdateTracker.this.navigating.isEmpty() && !SkinUpdateTracker.this.playerTrackers.isEmpty()) {
            List<SkinnableEntity> nearby = new ArrayList<>(10);

            for (Player player : Bukkit.getOnlinePlayers()) {
               if (!player.hasMetadata("NPC")) {
                  SkinUpdateTracker.this.getNewVisibleNavigating(player, nearby);

                  for (SkinnableEntity skinnable : nearby) {
                     SkinUpdateTracker.PlayerTracker tracker = SkinUpdateTracker.this.getTracker(player, false);
                     tracker.fovVisibleSkins.add(skinnable);
                     SkinUpdateTracker.this.updater.queue.offer(new SkinUpdateTracker.UpdateInfo(player, skinnable));
                  }

                  nearby.clear();
               }
            }
         }
      }
   }

   private class NPCNavigationUpdater extends BukkitRunnable {
      Queue<SkinUpdateTracker.UpdateInfo> queue = new ArrayDeque<>(20);

      private NPCNavigationUpdater() {
      }

      public void run() {
         while (!this.queue.isEmpty()) {
            SkinUpdateTracker.UpdateInfo info = this.queue.remove();
            info.entity.getSkinTracker().updateViewer(info.player);
         }
      }
   }

   private class PlayerTracker {
      final Set<SkinnableEntity> fovVisibleSkins = new HashSet<>(20);
      boolean hasMoved;
      final Location location = new Location(null, 0.0, 0.0, 0.0);
      float lowerBound;
      int rotationCount;
      float startYaw;
      float upperBound;

      PlayerTracker(Player player) {
         this.hardReset(player);
      }

      void hardReset(Player player) {
         this.hasMoved = false;
         this.rotationCount = 0;
         this.lowerBound = this.upperBound = this.startYaw = 0.0F;
         this.fovVisibleSkins.clear();
         this.reset(player);
      }

      void reset(Player player) {
         player.getLocation(this.location);
         if (this.rotationCount < 3) {
            float rotationDegrees = Settings.Setting.NPC_SKIN_ROTATION_UPDATE_DEGREES.asFloat();
            float yaw = Util.clampYaw(this.location.getYaw());
            this.startYaw = yaw;
            this.upperBound = Util.clampYaw(yaw + rotationDegrees);
            this.lowerBound = Util.clampYaw(yaw - rotationDegrees);
            if (this.upperBound == -180.0 && this.startYaw > 0.0F) {
               this.upperBound = 0.0F;
            }
         }
      }

      boolean shouldUpdate(Player player) {
         Location currentLoc = player.getLocation(SkinUpdateTracker.CACHE_LOCATION);
         if (!this.hasMoved) {
            this.hasMoved = true;
            return true;
         } else {
            if (this.rotationCount < 3) {
               float yaw = Util.clampYaw(currentLoc.getYaw());
               boolean hasRotated;
               if (!(this.startYaw - 90.0F < -180.0F) && !(this.startYaw + 90.0F > 180.0F)) {
                  hasRotated = yaw < this.lowerBound || yaw > this.upperBound;
               } else {
                  hasRotated = yaw > this.lowerBound && yaw < this.upperBound;
               }

               if (hasRotated) {
                  this.rotationCount++;
                  this.reset(player);
                  return true;
               }
            }

            if (!currentLoc.getWorld().equals(this.location.getWorld())) {
               this.reset(player);
               return true;
            } else {
               double distance = currentLoc.distanceSquared(this.location);
               if (distance > 2500.0) {
                  this.reset(player);
                  return true;
               } else {
                  return false;
               }
            }
         }
      }
   }

   private static class UpdateInfo {
      SkinnableEntity entity;
      Player player;

      UpdateInfo(Player player, SkinnableEntity entity) {
         this.player = player;
         this.entity = entity;
      }
   }
}
