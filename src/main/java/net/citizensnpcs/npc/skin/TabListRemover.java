package net.citizensnpcs.npc.skin;

import com.google.common.base.Preconditions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.util.NMS;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class TabListRemover {
   private final Map<UUID, TabListRemover.PlayerEntry> pending = new HashMap<>(Bukkit.getMaxPlayers() / 2);

   TabListRemover() {
      Bukkit.getScheduler().runTaskTimer(CitizensAPI.getPlugin(), new TabListRemover.Sender(), 2L, 2L);
   }

   public void cancelPackets(Player player) {
      Preconditions.checkNotNull(player);
      TabListRemover.PlayerEntry entry = this.pending.remove(player.getUniqueId());
      if (entry != null) {
         for (SkinnableEntity entity : entry.toRemove) {
            entity.getSkinTracker().notifyRemovePacketCancelled(player.getUniqueId());
         }
      }
   }

   public void cancelPackets(Player player, SkinnableEntity skinnable) {
      Preconditions.checkNotNull(player);
      Preconditions.checkNotNull(skinnable);
      TabListRemover.PlayerEntry entry = this.pending.get(player.getUniqueId());
      if (entry != null) {
         if (entry.toRemove.remove(skinnable)) {
            skinnable.getSkinTracker().notifyRemovePacketCancelled(player.getUniqueId());
         }

         if (entry.toRemove.isEmpty()) {
            this.pending.remove(player.getUniqueId());
         }
      }
   }

   private TabListRemover.PlayerEntry getEntry(Player player) {
      TabListRemover.PlayerEntry entry = this.pending.get(player.getUniqueId());
      if (entry == null) {
         entry = new TabListRemover.PlayerEntry(player);
         this.pending.put(player.getUniqueId(), entry);
      }

      return entry;
   }

   public void sendPacket(Player player, SkinnableEntity entity) {
      Preconditions.checkNotNull(player);
      Preconditions.checkNotNull(entity);
      TabListRemover.PlayerEntry entry = this.getEntry(player);
      entry.toRemove.add(entity);
   }

   private class PlayerEntry {
      Player player;
      Set<SkinnableEntity> toRemove = new HashSet<>(25);

      PlayerEntry(Player player) {
         this.player = player;
      }
   }

   private class Sender implements Runnable {
      private Sender() {
      }

      @Override
      public void run() {
         int maxPacketEntries = Settings.Setting.MAX_PACKET_ENTRIES.asInt();
         Iterator<Entry<UUID, TabListRemover.PlayerEntry>> entryIterator = TabListRemover.this.pending.entrySet().iterator();

         while (entryIterator.hasNext()) {
            Entry<UUID, TabListRemover.PlayerEntry> mapEntry = entryIterator.next();
            TabListRemover.PlayerEntry entry = mapEntry.getValue();
            int listSize = Math.min(maxPacketEntries, entry.toRemove.size());
            boolean sendAll = listSize == entry.toRemove.size();
            List<SkinnableEntity> skinnableList = new ArrayList<>(listSize);
            int i = 0;

            for (Iterator<SkinnableEntity> skinIterator = entry.toRemove.iterator(); skinIterator.hasNext() && i < maxPacketEntries; i++) {
               SkinnableEntity skinnable = skinIterator.next();
               skinnableList.add(skinnable);
               skinIterator.remove();
            }

            if (entry.player.isOnline()) {
               NMS.sendTabListRemove(entry.player, skinnableList);
            }

            for (SkinnableEntity entity : skinnableList) {
               entity.getSkinTracker().notifyRemovePacketSent(entry.player.getUniqueId());
            }

            if (sendAll) {
               entryIterator.remove();
            }
         }
      }
   }
}
