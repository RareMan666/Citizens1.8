package net.citizensnpcs.trait;

import com.google.common.base.Predicate;
import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.io.BaseEncoding;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.NPCCommandDispatchEvent;
import net.citizensnpcs.api.gui.InventoryMenuPage;
import net.citizensnpcs.api.gui.Menu;
import net.citizensnpcs.api.gui.MenuContext;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.persistence.DelegatePersistence;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.persistence.Persister;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.api.util.Placeholders;
import net.citizensnpcs.api.util.Translator;
import net.citizensnpcs.util.StringHelper;
import net.citizensnpcs.util.Util;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.RegisteredServiceProvider;

@TraitName("commandtrait")
public class CommandTrait extends Trait {
   @Persist
   @DelegatePersistence(CommandTrait.NPCCommandPersister.class)
   private final Map<String, CommandTrait.NPCCommand> commands = Maps.newHashMap();
   @Persist(reify = true)
   private final Map<String, CommandTrait.PlayerNPCCommand> cooldowns = Maps.newHashMap();
   @Persist
   private double cost = -1.0;
   private final Map<String, Set<CommandTrait.CommandTraitMessages>> executionErrors = Maps.newHashMap();
   @Persist
   private CommandTrait.ExecutionMode executionMode = CommandTrait.ExecutionMode.LINEAR;
   @Persist
   private final Map<String, Long> globalCooldowns = Maps.newHashMap();
   @Persist
   private List<ItemStack> itemRequirements = Lists.newArrayList();
   @Persist
   private final List<String> temporaryPermissions = Lists.newArrayList();

   public CommandTrait() {
      super("commandtrait");
   }

   public int addCommand(CommandTrait.NPCCommandBuilder builder) {
      int id = this.getNewId();
      this.commands.put(String.valueOf(id), builder.build(id));
      return id;
   }

   private boolean checkPreconditions(Player player, CommandTrait.Hand hand) {
      if (this.cost > 0.0) {
         try {
            RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
            if (provider != null && provider.getProvider() != null) {
               Economy economy = (Economy)provider.getProvider();
               if (!economy.has(player, this.cost)) {
                  this.sendErrorMessage(player, CommandTrait.CommandTraitMessages.MISSING_MONEY, this.cost);
                  return false;
               }

               economy.withdrawPlayer(player, this.cost);
            }
         } catch (NoClassDefFoundError var7) {
            Messaging.severe("Unable to find Vault when checking command cost - is it installed?");
         }
      }

      if (this.itemRequirements.size() > 0) {
         List<ItemStack> req = Lists.newArrayList(this.itemRequirements);
         Inventory tempInventory = Bukkit.createInventory(null, 54);

         for (int i = 0; i < player.getInventory().getSize(); i++) {
            tempInventory.setItem(i, player.getInventory().getItem(i));
         }

         for (ItemStack stack : req) {
            if (!tempInventory.containsAtLeast(stack, stack.getAmount())) {
               this.sendErrorMessage(player, CommandTrait.CommandTraitMessages.MISSING_ITEM, Util.prettyEnum(stack.getType()), stack.getAmount());
               return false;
            }

            tempInventory.removeItem(new ItemStack[]{stack});
         }

         for (int i = 0; i < player.getInventory().getSize(); i++) {
            player.getInventory().setItem(i, tempInventory.getItem(i));
         }
      }

      return true;
   }

   public void describe(CommandSender sender) {
      List<CommandTrait.NPCCommand> left = Lists.newArrayList();
      List<CommandTrait.NPCCommand> right = Lists.newArrayList();

      for (CommandTrait.NPCCommand command : this.commands.values()) {
         if (command.hand == CommandTrait.Hand.LEFT || command.hand == CommandTrait.Hand.BOTH) {
            left.add(command);
         }

         if (command.hand == CommandTrait.Hand.RIGHT || command.hand == CommandTrait.Hand.BOTH) {
            right.add(command);
         }
      }

      String output = "";
      if (left.size() > 0) {
         output = output + Messaging.tr("citizens.commands.npc.command.left-hand-header");

         for (CommandTrait.NPCCommand command : left) {
            output = output + this.describe(command);
         }
      }

      if (right.size() > 0) {
         output = output + Messaging.tr("citizens.commands.npc.command.right-hand-header");

         for (CommandTrait.NPCCommand command : right) {
            output = output + this.describe(command);
         }
      }

      if (output.isEmpty()) {
         output = Messaging.tr("citizens.commands.npc.command.none-added");
      }

      Messaging.send(sender, output);
   }

   private String describe(CommandTrait.NPCCommand command) {
      String output = "<br>    - [" + StringHelper.wrap(command.id) + "]: " + command.command + " [" + StringHelper.wrap(command.cooldown + "s") + "]";
      if (command.op) {
         output = output + " -o";
      }

      if (command.player) {
         output = output + " -p";
      }

      return output;
   }

   public void dispatch(final Player player, final CommandTrait.Hand hand) {
      NPCCommandDispatchEvent event = new NPCCommandDispatchEvent(this.npc, player);
      event.setCancelled(!this.checkPreconditions(player, hand));
      Bukkit.getServer().getPluginManager().callEvent(event);
      if (!event.isCancelled()) {
         Runnable task = new Runnable() {
            @Override
            public void run() {
               List<CommandTrait.NPCCommand> commandList = Lists.newArrayList(
                  Iterables.filter(CommandTrait.this.commands.values(), new Predicate<CommandTrait.NPCCommand>() {
                     public boolean apply(CommandTrait.NPCCommand command) {
                        return command.hand == hand || command.hand == CommandTrait.Hand.BOTH;
                     }
                  })
               );
               if (CommandTrait.this.executionMode == CommandTrait.ExecutionMode.RANDOM) {
                  if (commandList.size() > 0) {
                     this.runCommand(player, commandList.get(Util.getFastRandom().nextInt(commandList.size())));
                  }
               } else {
                  int max = -1;
                  if (CommandTrait.this.executionMode == CommandTrait.ExecutionMode.SEQUENTIAL) {
                     Collections.sort(commandList, new Comparator<CommandTrait.NPCCommand>() {
                        public int compare(CommandTrait.NPCCommand o1, CommandTrait.NPCCommand o2) {
                           return Integer.compare(o1.id, o2.id);
                        }
                     });
                     max = commandList.size() > 0 ? commandList.get(commandList.size() - 1).id : -1;
                  }

                  if (CommandTrait.this.executionMode == CommandTrait.ExecutionMode.LINEAR) {
                     CommandTrait.this.executionErrors.put(player.getUniqueId().toString(), EnumSet.noneOf(CommandTrait.CommandTraitMessages.class));
                  }

                  for (CommandTrait.NPCCommand command : commandList) {
                     if (CommandTrait.this.executionMode == CommandTrait.ExecutionMode.SEQUENTIAL) {
                        CommandTrait.PlayerNPCCommand info = CommandTrait.this.cooldowns.get(player.getUniqueId().toString());
                        if (info != null && command.id <= info.lastUsedId) {
                           if (info.lastUsedId != max) {
                              continue;
                           }

                           info.lastUsedId = -1;
                        }
                     }

                     this.runCommand(player, command);
                     if (CommandTrait.this.executionMode == CommandTrait.ExecutionMode.SEQUENTIAL) {
                        break;
                     }
                  }
               }
            }

            private void runCommand(final Player playerx, final CommandTrait.NPCCommand command) {
               Runnable runnable = new Runnable() {
                  @Override
                  public void run() {
                     CommandTrait.PlayerNPCCommand info = CommandTrait.this.cooldowns.get(player.getUniqueId().toString());
                     if (info == null
                        && (CommandTrait.this.executionMode == CommandTrait.ExecutionMode.SEQUENTIAL || CommandTrait.PlayerNPCCommand.requiresTracking(command))
                        )
                      {
                        CommandTrait.this.cooldowns.put(player.getUniqueId().toString(), info = new CommandTrait.PlayerNPCCommand());
                     }

                     if (info == null || info.canUse(CommandTrait.this, player, command)) {
                        PermissionAttachment attachment = player.addAttachment(CitizensAPI.getPlugin());
                        if (CommandTrait.this.temporaryPermissions.size() > 0) {
                           for (String permission : CommandTrait.this.temporaryPermissions) {
                              attachment.setPermission(permission, true);
                           }
                        }

                        command.run(CommandTrait.this.npc, player);
                        attachment.remove();
                     }
                  }
               };
               if (command.delay <= 0) {
                  runnable.run();
               } else {
                  Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), runnable, command.delay);
               }
            }
         };
         if (Bukkit.isPrimaryThread()) {
            task.run();
         } else {
            Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), task);
         }
      }
   }

   public double getCost() {
      return this.cost;
   }

   public CommandTrait.ExecutionMode getExecutionMode() {
      return this.executionMode;
   }

   private int getNewId() {
      int i = 0;

      while (this.commands.containsKey(String.valueOf(i))) {
         i++;
      }

      return i;
   }

   public boolean hasCommandId(int id) {
      return this.commands.containsKey(String.valueOf(id));
   }

   public void removeCommandById(int id) {
      this.commands.remove(String.valueOf(id));
   }

   private void sendErrorMessage(Player player, CommandTrait.CommandTraitMessages msg, Object... objects) {
      Set<CommandTrait.CommandTraitMessages> sent = this.executionErrors.get(player.getUniqueId().toString());
      if (sent != null) {
         if (sent.contains(msg)) {
            return;
         }

         sent.add(msg);
      }

      String messageRaw = msg.setting.asString();
      if (messageRaw != null && messageRaw.trim().length() > 0) {
         Messaging.send(player, Translator.format(messageRaw, objects));
      }
   }

   public void setCost(double cost) {
      this.cost = cost;
   }

   public void setExecutionMode(CommandTrait.ExecutionMode mode) {
      this.executionMode = mode;
   }

   public void setTemporaryPermissions(List<String> permissions) {
      this.temporaryPermissions.clear();
      this.temporaryPermissions.addAll(permissions);
   }

   private static enum CommandTraitMessages {
      MAXIMUM_TIMES_USED(Settings.Setting.NPC_COMMAND_MAXIMUM_TIMES_USED_MESSAGE),
      MISSING_ITEM(Settings.Setting.NPC_COMMAND_MISSING_ITEM_MESSAGE),
      MISSING_MONEY(Settings.Setting.NPC_COMMAND_NOT_ENOUGH_MONEY_MESSAGE),
      NO_PERMISSION(Settings.Setting.NPC_COMMAND_NO_PERMISSION_MESSAGE),
      ON_COOLDOWN(Settings.Setting.NPC_COMMAND_ON_COOLDOWN_MESSAGE),
      ON_GLOBAL_COOLDOWN(Settings.Setting.NPC_COMMAND_ON_GLOBAL_COOLDOWN_MESSAGE);

      private final Settings.Setting setting;

      private CommandTraitMessages(Settings.Setting setting) {
         this.setting = setting;
      }
   }

   public static enum ExecutionMode {
      LINEAR,
      RANDOM,
      SEQUENTIAL;
   }

   public static enum Hand {
      BOTH,
      LEFT,
      RIGHT;
   }

   @Menu(title = "Drag items for requirements", type = InventoryType.CHEST, dimensions = {5, 9})
   public static class ItemRequirementGUI extends InventoryMenuPage {
      private Inventory inventory;
      private int taskId;
      private CommandTrait trait;

      private ItemRequirementGUI() {
         throw new UnsupportedOperationException();
      }

      public ItemRequirementGUI(CommandTrait trait) {
         this.trait = trait;
      }

      @Override
      public void initialise(MenuContext ctx) {
         this.taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(CitizensAPI.getPlugin(), this, 0L, 1L);
         this.inventory = ctx.getInventory();

         for (ItemStack stack : this.trait.itemRequirements) {
            this.inventory.addItem(new ItemStack[]{stack.clone()});
         }
      }

      @Override
      public void onClose(HumanEntity player) {
         Bukkit.getScheduler().cancelTask(this.taskId);
      }

      @Override
      public void run() {
         List<ItemStack> requirements = Lists.newArrayList();

         for (ItemStack stack : this.inventory.getContents()) {
            if (stack != null && stack.getType() != Material.AIR) {
               requirements.add(stack);
            }
         }

         this.trait.itemRequirements = requirements;
      }
   }

   private static class NPCCommand {
      String bungeeServer;
      String command;
      int cooldown;
      int delay;
      int globalCooldown;
      CommandTrait.Hand hand;
      int id;
      int n;
      boolean op;
      List<String> perms;
      boolean player;

      public NPCCommand(
         int id, String command, CommandTrait.Hand hand, boolean player, boolean op, int cooldown, List<String> perms, int n, int delay, int globalCooldown
      ) {
         this.id = id;
         this.command = command;
         this.hand = hand;
         this.player = player;
         this.op = op;
         this.cooldown = cooldown;
         this.perms = perms;
         this.n = n;
         this.delay = delay;
         this.globalCooldown = globalCooldown;
         List<String> split = Splitter.on(' ').omitEmptyStrings().trimResults().splitToList(command);
         this.bungeeServer = split.size() == 2 && split.get(0).equalsIgnoreCase("server") ? split.get(1) : null;
      }

      public void run(NPC npc, Player clicker) {
         String interpolatedCommand = Placeholders.replace(this.command, clicker, npc);
         if (Messaging.isDebugging()) {
            Messaging.debug("Running command " + interpolatedCommand + " on NPC " + npc.getId() + " clicker " + clicker);
         }

         if (!this.player) {
            Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), interpolatedCommand);
         } else {
            boolean wasOp = clicker.isOp();
            if (this.op) {
               clicker.setOp(true);
            }

            if (this.bungeeServer != null) {
               ByteArrayDataOutput out = ByteStreams.newDataOutput();
               out.writeUTF("Connect");
               out.writeUTF(this.bungeeServer);
               clicker.sendPluginMessage(CitizensAPI.getPlugin(), "BungeeCord", out.toByteArray());
            } else {
               try {
                  clicker.chat("/" + interpolatedCommand);
               } catch (Throwable var6) {
                  var6.printStackTrace();
               }
            }

            if (this.op) {
               clicker.setOp(wasOp);
            }
         }
      }
   }

   public static class NPCCommandBuilder {
      String command;
      int cooldown;
      int delay;
      private int globalCooldown;
      CommandTrait.Hand hand;
      int n = -1;
      boolean op;
      List<String> perms = Lists.newArrayList();
      boolean player;

      public NPCCommandBuilder(String command, CommandTrait.Hand hand) {
         this.command = command;
         this.hand = hand;
      }

      public CommandTrait.NPCCommandBuilder addPerm(String permission) {
         this.perms.add(permission);
         return this;
      }

      public CommandTrait.NPCCommandBuilder addPerms(List<String> perms) {
         this.perms.addAll(perms);
         return this;
      }

      private CommandTrait.NPCCommand build(int id) {
         return new CommandTrait.NPCCommand(
            id, this.command, this.hand, this.player, this.op, this.cooldown, this.perms, this.n, this.delay, this.globalCooldown
         );
      }

      public CommandTrait.NPCCommandBuilder command(String command) {
         this.command = command;
         return this;
      }

      public CommandTrait.NPCCommandBuilder cooldown(int cooldown) {
         this.cooldown = cooldown;
         return this;
      }

      public CommandTrait.NPCCommandBuilder delay(int delay) {
         this.delay = delay;
         return this;
      }

      public CommandTrait.NPCCommandBuilder globalCooldown(int cooldown) {
         this.globalCooldown = cooldown;
         return this;
      }

      public CommandTrait.NPCCommandBuilder n(int n) {
         this.n = n;
         return this;
      }

      public CommandTrait.NPCCommandBuilder op(boolean op) {
         this.op = op;
         return this;
      }

      public CommandTrait.NPCCommandBuilder player(boolean player) {
         this.player = player;
         return this;
      }
   }

   private static class NPCCommandPersister implements Persister<CommandTrait.NPCCommand> {
      public NPCCommandPersister() {
      }

      public CommandTrait.NPCCommand create(DataKey root) {
         List<String> perms = Lists.newArrayList();

         for (DataKey key : root.getRelative("permissions").getIntegerSubKeys()) {
            perms.add(key.getString(""));
         }

         return new CommandTrait.NPCCommand(
            Integer.parseInt(root.name()),
            root.getString("command"),
            CommandTrait.Hand.valueOf(root.getString("hand")),
            Boolean.valueOf(root.getString("player")),
            Boolean.valueOf(root.getString("op")),
            root.getInt("cooldown"),
            perms,
            root.getInt("n"),
            root.getInt("delay"),
            root.getInt("globalcooldown")
         );
      }

      public void save(CommandTrait.NPCCommand instance, DataKey root) {
         root.setString("command", instance.command);
         root.setString("hand", instance.hand.name());
         root.setBoolean("player", instance.player);
         root.setBoolean("op", instance.op);
         root.setInt("cooldown", instance.cooldown);
         root.setInt("globalcooldown", instance.globalCooldown);
         root.setInt("n", instance.n);
         root.setInt("delay", instance.delay);

         for (int i = 0; i < instance.perms.size(); i++) {
            root.setString("permissions." + i, instance.perms.get(i));
         }
      }
   }

   private static class PlayerNPCCommand {
      @Persist(valueType = Long.class)
      Map<String, Long> lastUsed = Maps.newHashMap();
      @Persist
      int lastUsedId = -1;
      @Persist
      Map<String, Integer> nUsed = Maps.newHashMap();

      public PlayerNPCCommand() {
      }

      public boolean canUse(CommandTrait trait, Player player, CommandTrait.NPCCommand command) {
         for (String perm : command.perms) {
            if (!player.hasPermission(perm)) {
               trait.sendErrorMessage(player, CommandTrait.CommandTraitMessages.NO_PERMISSION);
               return false;
            }
         }

         long currentTimeSec = System.currentTimeMillis() / 1000L;
         String commandKey = BaseEncoding.base64().encode(command.command.getBytes());

         for (Map map : Arrays.asList(this.lastUsed, this.nUsed)) {
            if (map.containsKey(command)) {
               Object value = map.remove(command);
               map.put(commandKey, value);
            }
         }

         if (this.lastUsed.containsKey(commandKey)) {
            if (currentTimeSec < this.lastUsed.get(commandKey) + command.cooldown) {
               trait.sendErrorMessage(player, CommandTrait.CommandTraitMessages.ON_COOLDOWN, this.lastUsed.get(commandKey) + command.cooldown - currentTimeSec);
               return false;
            }

            this.lastUsed.remove(commandKey);
         }

         if (command.globalCooldown > 0 && trait.globalCooldowns.containsKey(commandKey)) {
            long lastUsedSec = trait.globalCooldowns.get(commandKey);
            if (currentTimeSec < lastUsedSec + command.cooldown) {
               trait.sendErrorMessage(player, CommandTrait.CommandTraitMessages.ON_GLOBAL_COOLDOWN, lastUsedSec + command.cooldown - currentTimeSec);
               return false;
            }

            trait.globalCooldowns.remove(commandKey);
         }

         int previouslyUsed = this.nUsed.getOrDefault(commandKey, 0);
         if (command.n > 0 && command.n <= previouslyUsed) {
            trait.sendErrorMessage(player, CommandTrait.CommandTraitMessages.MAXIMUM_TIMES_USED, command.n);
            return false;
         } else {
            if (command.cooldown > 0) {
               this.lastUsed.put(commandKey, currentTimeSec);
            }

            if (command.n > 0) {
               this.nUsed.put(commandKey, previouslyUsed + 1);
            }

            if (command.globalCooldown > 0) {
               trait.globalCooldowns.put(commandKey, currentTimeSec);
            }

            this.lastUsedId = command.id;
            return true;
         }
      }

      public static boolean requiresTracking(CommandTrait.NPCCommand command) {
         return command.cooldown > 0 || command.n > 0 || command.perms != null && command.perms.size() > 0;
      }
   }
}
