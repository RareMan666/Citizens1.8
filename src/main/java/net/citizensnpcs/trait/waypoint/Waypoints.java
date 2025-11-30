package net.citizensnpcs.trait.waypoint;

import com.google.common.collect.Maps;
import java.util.Map;
import java.util.Map.Entry;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.persistence.PersistenceLoader;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.editor.Editor;
import net.citizensnpcs.util.StringHelper;
import org.bukkit.command.CommandSender;

@TraitName("waypoints")
public class Waypoints extends Trait {
   private WaypointProvider provider;
   private String providerName = "linear";
   private static final Map<String, Class<? extends WaypointProvider>> PROVIDERS = Maps.newHashMap();

   public Waypoints() {
      super("waypoints");
   }

   private WaypointProvider create(Class<? extends WaypointProvider> clazz) {
      try {
         return clazz.newInstance();
      } catch (Exception var3) {
         var3.printStackTrace();
         return null;
      }
   }

   public void describeProviders(CommandSender sender) {
      Messaging.sendTr(sender, "citizens.waypoints.available-providers-header");

      for (String name : PROVIDERS.keySet()) {
         Messaging.send(sender, "    - " + StringHelper.wrap(name));
      }
   }

   public WaypointProvider getCurrentProvider() {
      return this.provider;
   }

   public String getCurrentProviderName() {
      return this.providerName;
   }

   public Editor getEditor(CommandSender player, CommandContext args) {
      return this.provider.createEditor(player, args);
   }

   @Override
   public void load(DataKey key) throws NPCLoadException {
      this.provider = null;
      this.providerName = key.getString("provider", "linear");

      for (Entry<String, Class<? extends WaypointProvider>> entry : PROVIDERS.entrySet()) {
         if (entry.getKey().equals(this.providerName)) {
            this.provider = this.create(entry.getValue());
            break;
         }
      }

      if (this.provider != null) {
         if (this.npc != null) {
            this.provider.onSpawn(this.npc);
         }

         PersistenceLoader.load(this.provider, key.getRelative(this.providerName));
      }
   }

   @Override
   public void onAttach() {
      this.provider = new LinearWaypointProvider(this.npc);
   }

   @Override
   public void onSpawn() {
      if (this.provider != null) {
         this.provider.onSpawn(this.getNPC());
      }
   }

   @Override
   public void save(DataKey key) {
      if (this.provider != null) {
         PersistenceLoader.save(this.provider, key.getRelative(this.providerName));
         key.setString("provider", this.providerName);
      }
   }

   public boolean setWaypointProvider(String name) {
      name = name.toLowerCase();
      Class<? extends WaypointProvider> clazz = PROVIDERS.get(name);
      if (this.provider != null) {
         this.provider.onRemove();
      }

      if (clazz != null && (this.provider = this.create(clazz)) != null) {
         this.providerName = name;
         if (this.npc != null && this.npc.isSpawned()) {
            this.provider.onSpawn(this.npc);
         }

         return true;
      } else {
         return false;
      }
   }

   public static void registerWaypointProvider(Class<? extends WaypointProvider> clazz, String name) {
      PROVIDERS.put(name, clazz);
   }

   static {
      PROVIDERS.put("linear", LinearWaypointProvider.class);
      PROVIDERS.put("wander", WanderWaypointProvider.class);
      PROVIDERS.put("guided", GuidedWaypointProvider.class);
   }
}
