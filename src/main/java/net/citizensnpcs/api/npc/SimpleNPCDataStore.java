package net.citizensnpcs.api.npc;

import java.util.UUID;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.api.util.Storage;
import org.bukkit.entity.EntityType;

public class SimpleNPCDataStore implements NPCDataStore {
   private final Storage root;
   private static final String LOAD_NAME_NOT_FOUND = "citizens.notifications.npc-name-not-found";
   private static final String LOAD_UNKNOWN_NPC_TYPE = "citizens.notifications.unknown-npc-type";

   protected SimpleNPCDataStore(Storage saves) {
      this.root = saves;
   }

   @Override
   public void clearData(NPC npc) {
      this.root.getKey("npc").removeKey(Integer.toString(npc.getId()));
   }

   @Override
   public int createUniqueNPCId(NPCRegistry registry) {
      DataKey key = this.root.getKey("");
      int newId = key.getInt("last-created-npc-id", -1);
      if (newId != -1 && registry.getById(newId + 1) == null) {
         newId++;
      } else {
         int maxId = Integer.MIN_VALUE;

         for (NPC npc : registry) {
            if (npc.getId() > maxId) {
               maxId = npc.getId();
            }
         }

         newId = maxId == Integer.MIN_VALUE ? 0 : maxId + 1;
      }

      key.setInt("last-created-npc-id", newId);
      return newId;
   }

   @Override
   public void loadInto(NPCRegistry registry) {
      for (DataKey key : this.root.getKey("npc").getIntegerSubKeys()) {
         int id = Integer.parseInt(key.name());
         if (!key.keyExists("name")) {
            Messaging.logTr("citizens.notifications.npc-name-not-found", id);
         } else {
            String unparsedEntityType = key.getString("traits.type", "PLAYER");
            EntityType type = matchEntityType(unparsedEntityType);
            if (type == null) {
               Messaging.logTr("citizens.notifications.unknown-npc-type", unparsedEntityType);
            } else {
               NPC npc = registry.createNPC(
                  type, !key.getString("uuid", "").isEmpty() ? UUID.fromString(key.getString("uuid")) : UUID.randomUUID(), id, key.getString("name")
               );
               npc.load(key);
            }
         }
      }
   }

   @Override
   public void reloadFromSource() {
      this.root.load();
   }

   @Override
   public void saveToDisk() {
      (new Thread() {
         @Override
         public void run() {
            SimpleNPCDataStore.this.root.save();
         }
      }).start();
   }

   @Override
   public void saveToDiskImmediate() {
      this.root.save();
   }

   @Override
   public void store(NPC npc) {
      npc.save(this.root.getKey("npc." + npc.getId()));
   }

   @Override
   public void storeAll(NPCRegistry registry) {
      for (NPC npc : registry) {
         this.store(npc);
      }
   }

   public static NPCDataStore create(Storage storage) {
      return new SimpleNPCDataStore(storage);
   }

   private static EntityType matchEntityType(String toMatch) {
      EntityType type;
      try {
         type = EntityType.valueOf(toMatch);
      } catch (IllegalArgumentException var3) {
         type = EntityType.fromName(toMatch);
      }

      return type != null ? type : matchEnum(EntityType.values(), toMatch);
   }

   private static <T extends Enum<?>> T matchEnum(T[] values, String toMatch) {
      T type = null;

      for (T check : values) {
         String name = check.name();
         if (name.matches(toMatch)
            || name.equalsIgnoreCase(toMatch)
            || name.replace("_", "").equalsIgnoreCase(toMatch)
            || name.replace('_', '-').equalsIgnoreCase(toMatch)
            || name.replace('_', ' ').equalsIgnoreCase(toMatch)
            || name.startsWith(toMatch)) {
            type = check;
            break;
         }
      }

      return type;
   }
}
