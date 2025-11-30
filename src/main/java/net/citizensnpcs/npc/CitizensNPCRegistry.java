package net.citizensnpcs.npc;

import com.google.common.base.Preconditions;
import com.google.common.collect.Maps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import gnu.trove.map.hash.TIntObjectHashMap;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.event.NPCCreateEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCDataStore;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.trait.ArmorStandTrait;
import net.citizensnpcs.trait.LookClose;
import net.citizensnpcs.trait.MountTrait;
import net.citizensnpcs.util.NMS;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.HandlerList;

public class CitizensNPCRegistry implements NPCRegistry {
   private final String name;
   private final TIntObjectHashMap<NPC> npcs = new TIntObjectHashMap<>();
   private final NPCDataStore saves;
   private final Map<UUID, NPC> uniqueNPCs = Maps.newHashMap();
   private static final Comparator<NPC> NPC_COMPARATOR = new Comparator<NPC>() {
      public int compare(NPC o1, NPC o2) {
         return o1.getId() - o2.getId();
      }
   };

   public CitizensNPCRegistry(NPCDataStore store) {
      this(store, "");
   }

   public CitizensNPCRegistry(NPCDataStore store, String registryName) {
      this.saves = store;
      this.name = registryName;
   }

   @Override
   public NPC createNPC(EntityType type, String name) {
      return this.createNPC(type, UUID.randomUUID(), this.generateUniqueId(), name);
   }

   @Override
   public NPC createNPC(EntityType type, UUID uuid, int id, String name) {
      Preconditions.checkNotNull(name, "name cannot be null");
      Preconditions.checkNotNull(type, "type cannot be null");
      CitizensNPC npc = this.getByType(type, uuid, id, name);
      if (npc == null) {
         throw new IllegalStateException("Could not create NPC.");
      } else {
         this.npcs.put(id, npc);
         this.uniqueNPCs.put(npc.getUniqueId(), npc);
         Bukkit.getPluginManager().callEvent(new NPCCreateEvent(npc));
         if (type == EntityType.ARMOR_STAND && !npc.hasTrait(ArmorStandTrait.class)) {
            npc.addTrait(ArmorStandTrait.class);
         }

         if (Settings.Setting.DEFAULT_LOOK_CLOSE.asBoolean()) {
            npc.addTrait(LookClose.class);
         }

         npc.addTrait(MountTrait.class);
         return npc;
      }
   }

   @Override
   public void deregister(NPC npc) {
      npc.despawn(DespawnReason.REMOVAL);
      this.npcs.remove(npc.getId());
      this.uniqueNPCs.remove(npc.getUniqueId());
      if (this.saves != null) {
         this.saves.clearData(npc);
      }
   }

   @Override
   public void deregisterAll() {
      Iterator<NPC> itr = this.iterator();

      while (itr.hasNext()) {
         NPC npc = itr.next();
         npc.despawn(DespawnReason.REMOVAL);

         for (Trait t : npc.getTraits()) {
            HandlerList.unregisterAll(t);
            t.onRemove();
         }

         itr.remove();
         if (this.saves != null) {
            this.saves.clearData(npc);
         }
      }
   }

   @Override
   public void despawnNPCs(DespawnReason reason) {
      for (Iterator<NPC> itr = this.iterator(); itr.hasNext(); itr.remove()) {
         NPC npc = itr.next();

         try {
            npc.despawn(reason);
         } catch (Throwable var5) {
            var5.printStackTrace();
         }
      }
   }

   private int generateUniqueId() {
      return this.saves.createUniqueNPCId(this);
   }

   @Override
   public NPC getById(int id) {
      if (id < 0) {
         throw new IllegalArgumentException("invalid id");
      } else {
         return this.npcs.get(id);
      }
   }

   private CitizensNPC getByType(EntityType type, UUID uuid, int id, String name) {
      return new CitizensNPC(uuid, id, name, EntityControllers.createForType(type), this);
   }

   @Override
   public NPC getByUniqueId(UUID uuid) {
      return this.uniqueNPCs.get(uuid);
   }

   @Override
   public NPC getByUniqueIdGlobal(UUID uuid) {
      NPC npc = this.getByUniqueId(uuid);
      if (npc != null) {
         return npc;
      } else {
         for (NPCRegistry registry : CitizensAPI.getNPCRegistries()) {
            if (registry != this) {
               NPC other = registry.getByUniqueId(uuid);
               if (other != null) {
                  return other;
               }
            }
         }

         return null;
      }
   }

   @Override
   public String getName() {
      return this.name;
   }

   @Override
   public NPC getNPC(Entity entity) {
      if (entity == null) {
         return null;
      } else {
         return entity instanceof NPCHolder ? ((NPCHolder)entity).getNPC() : NMS.getNPC(entity);
      }
   }

   @Override
   public boolean isNPC(Entity entity) {
      return this.getNPC(entity) != null;
   }

   @Override
   public Iterator<NPC> iterator() {
      return new Iterator<NPC>() {
         Iterator<NPC> itr = CitizensNPCRegistry.this.npcs.valueCollection().iterator();
         NPC npc;

         @Override
         public boolean hasNext() {
            return this.itr.hasNext();
         }

         public NPC next() {
            this.npc = this.itr.next();
            return this.npc;
         }

         @Override
         public void remove() {
            this.itr.remove();
            if (this.npc != null) {
               CitizensNPCRegistry.this.uniqueNPCs.remove(this.npc.getUniqueId());
               this.npc = null;
            }
         }
      };
   }

   @Override
   public void saveToStore() {
      this.saves.storeAll(this);
      this.saves.saveToDiskImmediate();
   }

   @Override
   public Iterable<NPC> sorted() {
      List<NPC> vals = new ArrayList<>(this.npcs.valueCollection());
      Collections.sort(vals, NPC_COMPARATOR);
      return vals;
   }
}
