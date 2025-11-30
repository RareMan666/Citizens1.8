package net.citizensnpcs.npc.skin;

import com.google.common.base.Preconditions;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.util.NMS;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class SkinPacketTracker {
   private final SkinnableEntity entity;
   private final Map<UUID, SkinPacketTracker.PlayerEntry> inProgress = new HashMap<>(Bukkit.getMaxPlayers() / 2);
   private boolean isRemoved;
   private Skin skin;
   private static final Location CACHE_LOCATION = new Location(null, 0.0, 0.0, 0.0);
   private static SkinPacketTracker.PlayerListener LISTENER;
   private static final int PACKET_DELAY_REMOVE = 2;
   private static final TabListRemover TAB_LIST_REMOVER = new TabListRemover();

   public SkinPacketTracker(SkinnableEntity entity) {
      Preconditions.checkNotNull(entity);
      this.entity = entity;
      this.skin = Skin.get(entity);
      if (LISTENER == null) {
         LISTENER = new SkinPacketTracker.PlayerListener();
         Bukkit.getPluginManager().registerEvents(LISTENER, CitizensAPI.getPlugin());
      }
   }

   public Skin getSkin() {
      return this.skin;
   }

   void notifyRemovePacketCancelled(UUID playerId) {
      this.inProgress.remove(playerId);
   }

   void notifyRemovePacketSent(UUID playerId) {
      SkinPacketTracker.PlayerEntry entry = this.inProgress.get(playerId);
      if (entry != null) {
         if (entry.removeCount != 0) {
            entry.removeCount--;
            if (entry.removeCount == 0) {
               this.inProgress.remove(playerId);
            } else {
               this.scheduleRemovePacket(entry);
            }
         }
      }
   }

   public void notifySkinChange(boolean forceUpdate) {
      this.skin = Skin.get(this.entity, forceUpdate);
      this.skin.applyAndRespawn(this.entity);
   }

   public void onRemoveNPC() {
      this.isRemoved = true;

      for (Player player : Bukkit.getOnlinePlayers()) {
         if (!player.hasMetadata("NPC")) {
            NMS.sendTabListRemove(player, this.entity.getBukkitEntity());
            TAB_LIST_REMOVER.sendPacket(player, this.entity);
         }
      }
   }

   public void onSpawnNPC() {
      this.isRemoved = false;
      (new BukkitRunnable() {
         public void run() {
            if (SkinPacketTracker.this.entity.getNPC().isSpawned()) {
               double viewDistance = Settings.Setting.NPC_SKIN_VIEW_DISTANCE.asDouble();
               SkinPacketTracker.this.updateNearbyViewers(viewDistance);
            }
         }
      }).runTaskLater(CitizensAPI.getPlugin(), 20L);
   }

   private void scheduleRemovePacket(final SkinPacketTracker.PlayerEntry entry) {
      if (!this.isRemoved && CitizensAPI.hasImplementation() && CitizensAPI.getPlugin().isEnabled()) {
         entry.removeTask = Bukkit.getScheduler().runTaskLater(CitizensAPI.getPlugin(), new Runnable() {
            @Override
            public void run() {
               if (SkinPacketTracker.this.shouldRemoveFromTabList()) {
                  SkinPacketTracker.TAB_LIST_REMOVER.sendPacket(entry.player, SkinPacketTracker.this.entity);
               }
            }
         }, 2L);
      }
   }

   private void scheduleRemovePacket(SkinPacketTracker.PlayerEntry entry, int count) {
      if (this.shouldRemoveFromTabList()) {
         entry.removeCount = count;
         this.scheduleRemovePacket(entry);
      }
   }

   private boolean shouldRemoveFromTabList() {
      return this.entity.getNPC().data().get("removefromtablist", Settings.Setting.DISABLE_TABLIST.asBoolean());
   }

   public void updateNearbyViewers(double radius) {
      radius *= radius;
      World world = this.entity.getBukkitEntity().getWorld();
      Player from = this.entity.getBukkitEntity();
      Location location = from.getLocation();

      for (Player player : world.getPlayers()) {
         if (player != null && !player.hasMetadata("NPC")) {
            player.getLocation(CACHE_LOCATION);
            if (player.canSee(from) && location.getWorld().equals(CACHE_LOCATION.getWorld()) && !(location.distanceSquared(CACHE_LOCATION) > radius)) {
               this.updateViewer(player);
            }
         }
      }
   }

   public void updateViewer(Player player) {
      Preconditions.checkNotNull(player);
      if (!this.isRemoved && !player.hasMetadata("NPC")) {
         SkinPacketTracker.PlayerEntry entry = this.inProgress.get(player.getUniqueId());
         if (entry != null) {
            entry.cancel();
         } else {
            entry = new SkinPacketTracker.PlayerEntry(player);
         }

         TAB_LIST_REMOVER.cancelPackets(player, this.entity);
         this.inProgress.put(player.getUniqueId(), entry);
         this.skin.apply(this.entity);
         NMS.sendTabListAdd(player, this.entity.getBukkitEntity());
         this.scheduleRemovePacket(entry, 2);
      }
   }

   private class PlayerEntry {
      Player player;
      int removeCount;
      BukkitTask removeTask;

      PlayerEntry(Player player) {
         this.player = player;
      }

      void cancel() {
         if (this.removeTask != null) {
            this.removeTask.cancel();
         }

         this.removeCount = 0;
      }
   }

   private static class PlayerListener implements Listener {
      private PlayerListener() {
      }

      @EventHandler
      private void onPlayerQuit(PlayerQuitEvent event) {
         SkinPacketTracker.TAB_LIST_REMOVER.cancelPackets(event.getPlayer());
      }
   }
}
