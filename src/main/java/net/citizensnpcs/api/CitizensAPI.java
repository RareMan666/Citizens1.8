package net.citizensnpcs.api;

import java.io.File;
import net.citizensnpcs.api.ai.speech.SpeechFactory;
import net.citizensnpcs.api.npc.NPCDataStore;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.npc.NPCSelector;
import net.citizensnpcs.api.scripting.ScriptCompiler;
import net.citizensnpcs.api.trait.TraitFactory;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

public final class CitizensAPI {
   private static CitizensPlugin instance = null;
   private static ScriptCompiler scriptCompiler;

   private CitizensAPI() {
   }

   public static NPCRegistry createAnonymousNPCRegistry(NPCDataStore store) {
      return getImplementation().createAnonymousNPCRegistry(store);
   }

   public static NPCRegistry createCitizensBackedNPCRegistry(NPCDataStore store) {
      return getImplementation().createCitizensBackedNPCRegistry(store);
   }

   public static NPCRegistry createNamedNPCRegistry(String name, NPCDataStore store) {
      return getImplementation().createNamedNPCRegistry(name, store);
   }

   public static File getDataFolder() {
      return getImplementation().getDataFolder();
   }

   public static NPCSelector getDefaultNPCSelector() {
      return getImplementation().getDefaultNPCSelector();
   }

   private static CitizensPlugin getImplementation() {
      if (instance == null) {
         throw new IllegalStateException("no implementation set");
      } else {
         return instance;
      }
   }

   private static ClassLoader getImplementationClassLoader() {
      return getImplementation().getOwningClassLoader();
   }

   public static NPCRegistry getNamedNPCRegistry(String name) {
      return getImplementation().getNamedNPCRegistry(name);
   }

   public static Iterable<NPCRegistry> getNPCRegistries() {
      return getImplementation().getNPCRegistries();
   }

   public static NPCRegistry getNPCRegistry() {
      return getImplementation().getNPCRegistry();
   }

   public static Plugin getPlugin() {
      return getImplementation();
   }

   public static ScriptCompiler getScriptCompiler() {
      if (scriptCompiler == null && getImplementation() != null) {
         scriptCompiler = new ScriptCompiler(getImplementationClassLoader());
      }

      return scriptCompiler;
   }

   public static File getScriptFolder() {
      return getImplementation().getScriptFolder();
   }

   public static SkullMetaProvider getSkullMetaProvider() {
      return instance.getSkullMetaProvider();
   }

   public static SpeechFactory getSpeechFactory() {
      return getImplementation().getSpeechFactory();
   }

   public static TraitFactory getTraitFactory() {
      return getImplementation().getTraitFactory();
   }

   public static boolean hasImplementation() {
      return instance != null;
   }

   public static void registerEvents(Listener listener) {
      if (Bukkit.getServer() != null && getPlugin() != null) {
         Bukkit.getPluginManager().registerEvents(listener, getPlugin());
      }
   }

   public static void removeNamedNPCRegistry(String name) {
      getImplementation().removeNamedNPCRegistry(name);
   }

   public static void setImplementation(CitizensPlugin implementation) {
      if (implementation != null && hasImplementation()) {
         getImplementation().onImplementationChanged();
      }

      instance = implementation;
   }

   public static void shutdown() {
      if (scriptCompiler != null) {
         instance = null;
         scriptCompiler.interrupt();
         scriptCompiler = null;
      }
   }
}
