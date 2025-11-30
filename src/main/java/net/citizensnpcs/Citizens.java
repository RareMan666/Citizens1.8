package net.citizensnpcs;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.io.File;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.CitizensPlugin;
import net.citizensnpcs.api.SkullMetaProvider;
import net.citizensnpcs.api.ai.speech.SpeechFactory;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.command.CommandManager;
import net.citizensnpcs.api.command.Injector;
import net.citizensnpcs.api.event.CitizensDisableEvent;
import net.citizensnpcs.api.event.CitizensEnableEvent;
import net.citizensnpcs.api.event.CitizensPreReloadEvent;
import net.citizensnpcs.api.event.CitizensReloadEvent;
import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCDataStore;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.npc.SimpleNPCDataStore;
import net.citizensnpcs.api.scripting.EventRegistrar;
import net.citizensnpcs.api.scripting.ObjectProvider;
import net.citizensnpcs.api.scripting.ScriptCompiler;
import net.citizensnpcs.api.trait.TraitFactory;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.api.util.NBTStorage;
import net.citizensnpcs.api.util.Storage;
import net.citizensnpcs.api.util.Translator;
import net.citizensnpcs.api.util.YamlStorage;
import net.citizensnpcs.commands.AdminCommands;
import net.citizensnpcs.commands.EditorCommands;
import net.citizensnpcs.commands.NPCCommands;
import net.citizensnpcs.commands.TemplateCommands;
import net.citizensnpcs.commands.TraitCommands;
import net.citizensnpcs.commands.WaypointCommands;
import net.citizensnpcs.editor.Editor;
import net.citizensnpcs.npc.CitizensNPCRegistry;
import net.citizensnpcs.npc.CitizensTraitFactory;
import net.citizensnpcs.npc.NPCSelector;
import net.citizensnpcs.npc.ai.speech.Chat;
import net.citizensnpcs.npc.ai.speech.CitizensSpeechFactory;
import net.citizensnpcs.npc.profile.ProfileFetcher;
import net.citizensnpcs.npc.skin.Skin;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.PlayerUpdateTask;
import net.citizensnpcs.util.StringHelper;
import net.citizensnpcs.util.Util;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class Citizens extends JavaPlugin implements CitizensPlugin {
   private final List<NPCRegistry> anonymousRegistries = Lists.newArrayList();
   private final List<NPCRegistry> citizensBackedRegistries = Lists.newArrayList();
   private final CommandManager commands = new CommandManager();
   private boolean compatible;
   private Settings config;
   private CitizensNPCRegistry npcRegistry;
   private NPCDataStore saves;
   private NPCSelector selector;
   private final SkullMetaProvider skullMetaProvider = new SkullMetaProvider() {
      @Override
      public String getTexture(SkullMeta meta) {
         return NMS.getProfile(meta) == null
            ? null
            : ((Property)Iterables.getFirst(NMS.getProfile(meta).getProperties().get("textures"), new Property("", ""))).getValue();
      }

      @Override
      public void setTexture(String string, SkullMeta meta) {
      }
   };
   private CitizensSpeechFactory speechFactory;
   private final Map<String, NPCRegistry> storedRegistries = Maps.newHashMap();
   private CitizensTraitFactory traitFactory;

   @Override
   public NPCRegistry createAnonymousNPCRegistry(NPCDataStore store) {
      CitizensNPCRegistry anon = new CitizensNPCRegistry(store, "anonymous-" + UUID.randomUUID().toString());
      this.anonymousRegistries.add(anon);
      return anon;
   }

   @Override
   public NPCRegistry createCitizensBackedNPCRegistry(NPCDataStore store) {
      CitizensNPCRegistry anon = new CitizensNPCRegistry(store, "anonymous-citizens-" + UUID.randomUUID().toString());
      this.citizensBackedRegistries.add(anon);
      return anon;
   }

   @Override
   public NPCRegistry createNamedNPCRegistry(String name, NPCDataStore store) {
      NPCRegistry created = new CitizensNPCRegistry(store, name);
      this.storedRegistries.put(name, created);
      return created;
   }

   private NPCDataStore createStorage(File folder) {
      Storage saves = null;
      String type = Settings.Setting.STORAGE_TYPE.asString();
      if (type.equalsIgnoreCase("nbt")) {
         saves = new NBTStorage(new File(folder + File.separator + Settings.Setting.STORAGE_FILE.asString()), "Citizens NPC Storage");
      }

      if (saves == null) {
         saves = new YamlStorage(new File(folder, Settings.Setting.STORAGE_FILE.asString()), "Citizens NPC Storage");
      }

      return !saves.load() ? null : SimpleNPCDataStore.create(saves);
   }

   private void despawnNPCs(boolean save) {
      for (NPCRegistry reg : Iterables.concat(Arrays.asList(this.npcRegistry), this.citizensBackedRegistries)) {
         if (save) {
            reg.saveToStore();
         }

         reg.despawnNPCs(DespawnReason.RELOAD);
      }
   }

   private void enableSubPlugins() {
      File root = new File(this.getDataFolder(), Settings.Setting.SUBPLUGIN_FOLDER.asString());
      if (root.exists() && root.isDirectory()) {
         File[] files = root.listFiles();

         for (File file : files) {
            Plugin plugin;
            try {
               plugin = Bukkit.getPluginManager().loadPlugin(file);
            } catch (Exception var10) {
               continue;
            }

            if (plugin != null) {
               try {
                  Messaging.logTr("citizens.sub-plugins.load", plugin.getDescription().getFullName());
                  plugin.onLoad();
               } catch (Throwable var9) {
                  Messaging.severeTr("citizens.sub-plugins.error-on-load", var9.getMessage(), plugin.getDescription().getFullName());
                  var9.printStackTrace();
               }
            }
         }

         NMS.loadPlugins();
      }
   }

   public CommandManager.CommandInfo getCommandInfo(String rootCommand, String modifier) {
      return this.commands.getCommand(rootCommand, modifier);
   }

   public Iterable<CommandManager.CommandInfo> getCommands(String base) {
      return this.commands.getCommands(base);
   }

   @Override
   public net.citizensnpcs.api.npc.NPCSelector getDefaultNPCSelector() {
      return this.selector;
   }

   @Override
   public NPCRegistry getNamedNPCRegistry(String name) {
      return (NPCRegistry)(name.equals(this.npcRegistry.getName()) ? this.npcRegistry : this.storedRegistries.get(name));
   }

   @Override
   public Iterable<NPCRegistry> getNPCRegistries() {
      return new Iterable<NPCRegistry>() {
         @Override
         public Iterator<NPCRegistry> iterator() {
            return new Iterator<NPCRegistry>() {
               Iterator<NPCRegistry> stored;

               @Override
               public boolean hasNext() {
                  return this.stored == null ? true : this.stored.hasNext();
               }

               public NPCRegistry next() {
                  if (this.stored == null) {
                     this.stored = Iterables.concat(
                           Citizens.this.storedRegistries.values(), Citizens.this.anonymousRegistries, Citizens.this.citizensBackedRegistries
                        )
                        .iterator();
                     return Citizens.this.npcRegistry;
                  } else {
                     return this.stored.next();
                  }
               }

               @Override
               public void remove() {
                  throw new UnsupportedOperationException();
               }
            };
         }
      };
   }

   @Override
   public NPCRegistry getNPCRegistry() {
      return this.npcRegistry;
   }

   public NPCSelector getNPCSelector() {
      return this.selector;
   }

   @Override
   public ClassLoader getOwningClassLoader() {
      return this.getClassLoader();
   }

   @Override
   public File getScriptFolder() {
      return new File(this.getDataFolder(), "scripts");
   }

   @Override
   public SkullMetaProvider getSkullMetaProvider() {
      return this.skullMetaProvider;
   }

   @Override
   public SpeechFactory getSpeechFactory() {
      return this.speechFactory;
   }

   @Override
   public TraitFactory getTraitFactory() {
      return this.traitFactory;
   }

   public boolean onCommand(CommandSender sender, Command command, String cmdName, String[] args) {
      String modifier = args.length > 0 ? args[0] : "";
      if (!this.commands.hasCommand(command, modifier) && !modifier.isEmpty()) {
         return this.suggestClosestModifier(sender, command.getName(), modifier);
      } else {
         NPC npc = this.selector == null ? null : this.selector.getSelected(sender);
         Object[] methodArgs = new Object[]{sender, npc};
         return this.commands.executeSafe(command, args, sender, methodArgs);
      }
   }

   public void onDisable() {
      Bukkit.getPluginManager().callEvent(new CitizensDisableEvent());
      Editor.leaveAll();
      if (this.compatible) {
         this.despawnNPCs(true);
         this.npcRegistry = null;
         NMS.shutdown();
      }

      CitizensAPI.shutdown();
   }

   public void onEnable() {
      CitizensAPI.setImplementation(this);
      this.config = new Settings(this.getDataFolder());
      this.setupTranslator();
      String mcVersion = Util.getMinecraftRevision();
      this.compatible = true;

      try {
         NMS.loadBridge(mcVersion);
      } catch (Exception var3) {
         this.compatible = false;
         if (Messaging.isDebugging()) {
            var3.printStackTrace();
         }

         Messaging.severeTr("citizens.notifications.incompatible-version", this.getDescription().getVersion(), mcVersion);
         Bukkit.getPluginManager().disablePlugin(this);
         return;
      }

      this.registerScriptHelpers();
      this.saves = this.createStorage(this.getDataFolder());
      if (this.saves == null) {
         Messaging.severeTr("citizens.saves.load-failed");
         Bukkit.getPluginManager().disablePlugin(this);
      } else {
         this.npcRegistry = new CitizensNPCRegistry(this.saves, "citizens");
         this.traitFactory = new CitizensTraitFactory();
         this.selector = new NPCSelector(this);
         this.speechFactory = new CitizensSpeechFactory();
         this.speechFactory.register(Chat.class, "chat");
         Bukkit.getPluginManager().registerEvents(new EventListen(this.storedRegistries), this);
         if (Settings.Setting.NPC_COST.asDouble() > 0.0) {
            this.setupEconomy();
         }

         this.registerCommands();
         this.enableSubPlugins();
         NMS.load(this.commands);
         Bukkit.getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
         this.commands.registerTabCompletion(this);
         if (this.getServer().getScheduler().scheduleSyncDelayedTask(this, new Citizens.CitizensLoadTask(), 1L) == -1) {
            Messaging.severeTr("citizens.load-task-error");
            Bukkit.getPluginManager().disablePlugin(this);
         }
      }
   }

   @Override
   public void onImplementationChanged() {
      Messaging.severeTr("citizens.changed-implementation");
      Bukkit.getPluginManager().disablePlugin(this);
   }

   public void registerCommandClass(Class<?> clazz) {
      try {
         this.commands.register(clazz);
      } catch (Throwable var3) {
         Messaging.logTr("citizens.commands.invalid.class");
         var3.printStackTrace();
      }
   }

   private void registerCommands() {
      this.commands.setInjector(new Injector(this));
      this.commands.register(AdminCommands.class);
      this.commands.register(EditorCommands.class);
      this.commands.register(NPCCommands.class);
      this.commands.register(TemplateCommands.class);
      this.commands.register(TraitCommands.class);
      this.commands.register(WaypointCommands.class);
   }

   private void registerScriptHelpers() {
      ScriptCompiler compiler = CitizensAPI.getScriptCompiler();
      compiler.registerGlobalContextProvider(new EventRegistrar(this));
      compiler.registerGlobalContextProvider(new ObjectProvider("plugin", this));
   }

   public void reload() throws NPCLoadException {
      Editor.leaveAll();
      this.config.reload();
      this.despawnNPCs(false);
      ProfileFetcher.reset();
      Skin.clearCache();
      this.getServer().getPluginManager().callEvent(new CitizensPreReloadEvent());
      this.saves.reloadFromSource();
      this.saves.loadInto(this.npcRegistry);
      this.getServer().getPluginManager().callEvent(new CitizensReloadEvent());
   }

   @Override
   public void removeNamedNPCRegistry(String name) {
      this.storedRegistries.remove(name);
   }

   private void scheduleSaveTask(int delay) {
      Bukkit.getScheduler().scheduleSyncRepeatingTask(this, new Citizens.CitizensSaveTask(), delay, delay);
   }

   @Override
   public void setDefaultNPCDataStore(NPCDataStore store) {
      if (store == null) {
         throw new IllegalArgumentException("must be non-null");
      } else {
         this.despawnNPCs(true);
         this.saves = store;
         this.npcRegistry = new CitizensNPCRegistry(this.saves, "citizens-global-" + UUID.randomUUID().toString());
         this.saves.loadInto(this.npcRegistry);
      }
   }

   private void setupEconomy() {
      try {
         RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
         if (provider != null && provider.getProvider() != null) {
            Economy economy = (Economy)provider.getProvider();
            Bukkit.getPluginManager().registerEvents(new PaymentListener(economy), this);
         }
      } catch (NoClassDefFoundError var3) {
         Messaging.logTr("citizens.economy.error-loading");
      }
   }

   private void setupTranslator() {
      Locale locale = Locale.getDefault();
      String setting = Settings.Setting.LOCALE.asString();
      if (!setting.isEmpty()) {
         String[] parts = setting.split("[\\._]");
         switch (parts.length) {
            case 1:
               locale = new Locale(parts[0]);
               break;
            case 2:
               locale = new Locale(parts[0], parts[1]);
               break;
            case 3:
               locale = new Locale(parts[0], parts[1], parts[2]);
         }
      }

      Translator.setInstance(new File(this.getDataFolder(), "lang"), locale);
   }

   private void startMetrics() {
      try {
         Metrics metrics = new Metrics(this, 2463);
         metrics.addCustomChart(new Metrics.SingleLineChart("total_npcs", new Callable<Integer>() {
            public Integer call() {
               return Citizens.this.npcRegistry == null ? 0 : Iterables.size(Citizens.this.npcRegistry);
            }
         }));
      } catch (Exception var2) {
         Messaging.logTr("citizens.notifications.metrics-load-error", var2.getMessage());
      }
   }

   public void storeNPCs() {
      if (this.saves != null) {
         this.saves.storeAll(this.npcRegistry);
      }
   }

   public void storeNPCs(CommandContext args) {
      this.storeNPCs();
      boolean async = args.hasFlag('a');
      if (async) {
         this.saves.saveToDisk();
      } else {
         this.saves.saveToDiskImmediate();
      }
   }

   private boolean suggestClosestModifier(CommandSender sender, String command, String modifier) {
      String closest = this.commands.getClosestCommandModifier(command, modifier);
      if (!closest.isEmpty()) {
         sender.sendMessage(ChatColor.GRAY + Messaging.tr("citizens.commands.unknown-command"));
         sender.sendMessage(StringHelper.wrap(" /") + command + " " + StringHelper.wrap(closest));
         return true;
      } else {
         return false;
      }
   }

   private class CitizensLoadTask implements Runnable {
      private CitizensLoadTask() {
      }

      @Override
      public void run() {
         Citizens.this.saves.loadInto(Citizens.this.npcRegistry);
         Messaging.logTr("citizens.notifications.npcs-loaded", Iterables.size(Citizens.this.npcRegistry), "?");
         Citizens.this.startMetrics();
         Citizens.this.scheduleSaveTask(Settings.Setting.SAVE_TASK_DELAY.asInt());
         Bukkit.getPluginManager().callEvent(new CitizensEnableEvent());
         new PlayerUpdateTask().runTaskTimer(Citizens.this, 0L, 1L);
      }
   }

   private class CitizensSaveTask implements Runnable {
      private CitizensSaveTask() {
      }

      @Override
      public void run() {
         Citizens.this.storeNPCs();
         Citizens.this.saves.saveToDisk();
      }
   }
}
