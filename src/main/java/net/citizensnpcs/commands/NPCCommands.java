package net.citizensnpcs.commands;

import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.*;

import net.citizensnpcs.Citizens;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.speech.SpeechContext;
import net.citizensnpcs.api.command.Command;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.command.Requirements;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.command.exception.CommandUsageException;
import net.citizensnpcs.api.command.exception.NoPermissionsException;
import net.citizensnpcs.api.command.exception.RequirementMissingException;
import net.citizensnpcs.api.command.exception.ServerCommandException;
import net.citizensnpcs.api.event.CommandSenderCloneNPCEvent;
import net.citizensnpcs.api.event.CommandSenderCreateNPCEvent;
import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.event.PlayerCloneNPCEvent;
import net.citizensnpcs.api.event.PlayerCreateNPCEvent;
import net.citizensnpcs.api.event.SpawnReason;
import net.citizensnpcs.api.gui.InventoryMenu;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.trait.Inventory;
import net.citizensnpcs.api.trait.trait.MobType;
import net.citizensnpcs.api.trait.trait.Owner;
import net.citizensnpcs.api.trait.trait.Spawned;
import net.citizensnpcs.api.trait.trait.Speech;
import net.citizensnpcs.api.util.Colorizer;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.api.util.Paginator;
import net.citizensnpcs.api.util.SpigotUtil;
import net.citizensnpcs.npc.EntityControllers;
import net.citizensnpcs.npc.NPCSelector;
import net.citizensnpcs.npc.Template;
import net.citizensnpcs.trait.Age;
import net.citizensnpcs.trait.Anchors;
import net.citizensnpcs.trait.ArmorStandTrait;
import net.citizensnpcs.trait.ClickRedirectTrait;
import net.citizensnpcs.trait.CommandTrait;
import net.citizensnpcs.trait.Controllable;
import net.citizensnpcs.trait.CurrentLocation;
import net.citizensnpcs.trait.DropsTrait;
import net.citizensnpcs.trait.EndermanTrait;
import net.citizensnpcs.trait.FollowTrait;
import net.citizensnpcs.trait.GameModeTrait;
import net.citizensnpcs.trait.Gravity;
import net.citizensnpcs.trait.HologramTrait;
import net.citizensnpcs.trait.HorseModifiers;
import net.citizensnpcs.trait.LookClose;
import net.citizensnpcs.trait.MountTrait;
import net.citizensnpcs.trait.OcelotModifiers;
import net.citizensnpcs.trait.Poses;
import net.citizensnpcs.trait.Powered;
import net.citizensnpcs.trait.RabbitType;
import net.citizensnpcs.trait.ScoreboardTrait;
import net.citizensnpcs.trait.ScriptTrait;
import net.citizensnpcs.trait.SheepTrait;
import net.citizensnpcs.trait.SkinLayers;
import net.citizensnpcs.trait.SkinTrait;
import net.citizensnpcs.trait.SlimeSize;
import net.citizensnpcs.trait.VillagerProfession;
import net.citizensnpcs.trait.WitherTrait;
import net.citizensnpcs.trait.WolfModifiers;
import net.citizensnpcs.util.Anchor;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.StringHelper;
import net.citizensnpcs.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.entity.Horse.Color;
import org.bukkit.entity.Horse.Style;
import org.bukkit.entity.Ocelot.Type;
import org.bukkit.entity.Villager.Profession;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

@Requirements(selected = true, ownership = true)
public class NPCCommands {
   private final NPCSelector selector;

   public NPCCommands(Citizens plugin) {
      this.selector = plugin.getNPCSelector();
   }

   @Command(
      aliases = "npc",
      usage = "age [age] (-l)",
      desc = "Set the age of a NPC",
      help = "citizens.commands.npc.age.help",
      flags = "l",
      modifiers = "age",
      min = 1,
      max = 2,
      permission = "citizens.npc.age"
   )
   public void age(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      if (npc.isSpawned() && (npc.getEntity() instanceof Ageable || npc.getEntity() instanceof Zombie)) {
         Age trait = npc.getOrAddTrait(Age.class);
         boolean toggleLock = args.hasFlag('l');
         if (toggleLock) {
            Messaging.sendTr(sender, trait.toggle() ? "citizens.commands.npc.age.locked" : "citizens.commands.npc.age.unlocked");
         }

         if (args.argsLength() <= 1) {
            if (!toggleLock) {
               trait.describe(sender);
            }
         } else {
            int age = 0;

            try {
               age = args.getInteger(1);
               if (age > 0) {
                  throw new CommandException("citizens.commands.npc.age.invalid-age");
               }

               Messaging.sendTr(sender, "citizens.commands.npc.age.set-normal", npc.getName(), age);
            } catch (NumberFormatException var8) {
               if (args.getString(1).equalsIgnoreCase("baby")) {
                  age = -24000;
                  Messaging.sendTr(sender, "citizens.commands.npc.age.set-baby", npc.getName());
               } else {
                  if (!args.getString(1).equalsIgnoreCase("adult")) {
                     throw new CommandException("citizens.commands.npc.age.invalid-age");
                  }

                  age = 0;
                  Messaging.sendTr(sender, "citizens.commands.npc.age.set-adult", npc.getName());
               }
            }

            trait.setAge(age);
         }
      } else {
         throw new CommandException("citizens.commands.npc.age.cannot-be-aged", npc.getName());
      }
   }

   @Command(
      aliases = "npc",
      usage = "ai (true|false)",
      desc = "Sets whether the NPC should use vanilla AI",
      modifiers = "ai",
      min = 1,
      max = 2,
      permission = "citizens.npc.ai"
   )
   public void ai(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      boolean useAI = npc.useMinecraftAI();
      if (args.argsLength() == 1) {
         useAI = !useAI;
      } else {
         useAI = Boolean.parseBoolean(args.getString(1));
      }

      npc.setUseMinecraftAI(useAI);
      Messaging.sendTr(sender, useAI ? "citizens.commands.npc.ai.started" : "citizens.commands.npc.ai.stopped");
   }

   @Command(
      aliases = "npc",
      usage = "anchor (--save [name]|--assume [name]|--remove [name]) (-a)(-c)",
      desc = "Changes/Saves/Lists NPC's location anchor(s)",
      flags = "ac",
      modifiers = "anchor",
      min = 1,
      max = 3,
      permission = "citizens.npc.anchor"
   )
   public void anchor(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      Anchors trait = npc.getOrAddTrait(Anchors.class);
      if (args.hasValueFlag("save")) {
         if (args.getFlag("save").isEmpty()) {
            throw new CommandException("citizens.commands.npc.anchor.invalid-name");
         }

         if (args.getSenderLocation() == null) {
            throw new ServerCommandException();
         }

         if (args.hasFlag('c')) {
            if (!trait.addAnchor(args.getFlag("save"), args.getSenderTargetBlockLocation())) {
               throw new CommandException("citizens.commands.npc.anchor.already-exists", args.getFlag("save"));
            }

            Messaging.sendTr(sender, "citizens.commands.npc.anchor.added");
         } else {
            if (!trait.addAnchor(args.getFlag("save"), args.getSenderLocation())) {
               throw new CommandException("citizens.commands.npc.anchor.already-exists", args.getFlag("save"));
            }

            Messaging.sendTr(sender, "citizens.commands.npc.anchor.added");
         }
      } else if (args.hasValueFlag("assume")) {
         if (args.getFlag("assume").isEmpty()) {
            throw new CommandException("citizens.commands.npc.anchor.invalid-name");
         }

         Anchor anchor = trait.getAnchor(args.getFlag("assume"));
         if (anchor == null) {
            throw new CommandException("citizens.commands.npc.anchor.missing", args.getFlag("assume"));
         }

         npc.teleport(anchor.getLocation(), TeleportCause.COMMAND);
      } else if (args.hasValueFlag("remove")) {
         if (args.getFlag("remove").isEmpty()) {
            throw new CommandException("citizens.commands.npc.anchor.invalid-name");
         }

         if (!trait.removeAnchor(trait.getAnchor(args.getFlag("remove")))) {
            throw new CommandException("citizens.commands.npc.anchor.missing", args.getFlag("remove"));
         }

         Messaging.sendTr(sender, "citizens.commands.npc.anchor.removed");
      } else if (!args.hasFlag('a')) {
         Paginator paginator = new Paginator().header("Anchors").console(sender instanceof ConsoleCommandSender);
         paginator.addLine("<e>Key: <a>ID  <b>Name  <c>World  <d>Location (X,Y,Z)");

         for (int i = 0; i < trait.getAnchors().size(); i++) {
            if (trait.getAnchors().get(i).isLoaded()) {
               String line = "<a>"
                  + i
                  + "<b>  "
                  + trait.getAnchors().get(i).getName()
                  + "<c>  "
                  + trait.getAnchors().get(i).getLocation().getWorld().getName()
                  + "<d>  "
                  + trait.getAnchors().get(i).getLocation().getBlockX()
                  + ", "
                  + trait.getAnchors().get(i).getLocation().getBlockY()
                  + ", "
                  + trait.getAnchors().get(i).getLocation().getBlockZ();
               paginator.addLine(line);
            } else {
               String[] parts = trait.getAnchors().get(i).getUnloadedValue();
               String line = "<a>"
                  + i
                  + "<b>  "
                  + trait.getAnchors().get(i).getName()
                  + "<c>  "
                  + parts[0]
                  + "<d>  "
                  + parts[1]
                  + ", "
                  + parts[2]
                  + ", "
                  + parts[3]
                  + " <f>(unloaded)";
               paginator.addLine(line);
            }
         }

         int page = args.getInteger(1, 1);
         if (!paginator.sendPage(sender, page)) {
            throw new CommandException("citizens.commands.page-missing");
         }
      }

      if (args.hasFlag('a')) {
         if (sender instanceof ConsoleCommandSender) {
            throw new ServerCommandException();
         } else {
            npc.teleport(args.getSenderLocation(), TeleportCause.COMMAND);
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "armorstand --visible [visible] --small [small] --gravity [gravity] --arms [arms] --baseplate [baseplate]",
      desc = "Edit armorstand properties",
      modifiers = "armorstand",
      min = 1,
      max = 1
   )
   @Requirements(selected = true, ownership = true, types = EntityType.ARMOR_STAND)
   public void armorstand(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      ArmorStandTrait trait = npc.getOrAddTrait(ArmorStandTrait.class);
      if (args.hasValueFlag("visible")) {
         trait.setVisible(Boolean.valueOf(args.getFlag("visible")));
      }

      if (args.hasValueFlag("small")) {
         trait.setSmall(Boolean.valueOf(args.getFlag("small")));
      }

      if (args.hasValueFlag("gravity")) {
         trait.setGravity(Boolean.valueOf(args.getFlag("gravity")));
      }

      if (args.hasValueFlag("arms")) {
         trait.setHasArms(Boolean.valueOf(args.getFlag("arms")));
      }

      if (args.hasValueFlag("baseplate")) {
         trait.setHasBaseplate(Boolean.valueOf(args.getFlag("baseplate")));
      }
   }

   @Command(
      aliases = "npc",
      usage = "collidable",
      desc = "Toggles an NPC's collidability",
      modifiers = "collidable",
      min = 1,
      max = 1,
      permission = "citizens.npc.collidable"
   )
   @Requirements(ownership = true, selected = true, types = EntityType.PLAYER)
   public void collidable(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      npc.data().setPersistent("collidable", !npc.data().get("collidable", true));
      Messaging.sendTr(
         sender, npc.data().<Boolean>get("collidable") ? "citizens.commands.npc.collidable.set" : "citizens.commands.npc.collidable.unset", npc.getName()
      );
   }

   @Command(
      aliases = "npc",
      usage = "command|cmd (add [command] | remove [id] | permissions [permissions] | sequential | random | cost [cost]) (-l[eft]/-r[ight]) (-p[layer] -o[p]), --cooldown [seconds] --delay [ticks] --permissions [perms] --n [max # of uses]",
      desc = "Controls commands which will be run when clicking on an NPC",
      help = "citizens.commands.npc.command.help",
      modifiers = {"command", "cmd"},
      min = 1,
      flags = "lrpo",
      permission = "citizens.npc.command"
   )
   public void command(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      CommandTrait commands = npc.getOrAddTrait(CommandTrait.class);
      if (args.argsLength() == 1) {
         commands.describe(sender);
      } else if (args.getString(1).equalsIgnoreCase("add")) {
         if (args.argsLength() == 2) {
            throw new CommandUsageException();
         }

         String command = args.getJoinedStrings(2);
         CommandTrait.Hand hand = args.hasFlag('l') && args.hasFlag('r')
            ? CommandTrait.Hand.BOTH
            : (args.hasFlag('l') ? CommandTrait.Hand.LEFT : CommandTrait.Hand.RIGHT);
         List<String> perms = Lists.newArrayList();
         if (args.hasValueFlag("permissions")) {
            perms.addAll(Arrays.asList(args.getFlag("permissions").split(",")));
         }

         int id = commands.addCommand(
            new CommandTrait.NPCCommandBuilder(command, hand)
               .addPerms(perms)
               .player(args.hasFlag('p') || args.hasFlag('o'))
               .op(args.hasFlag('o'))
               .cooldown(args.getFlagInteger("cooldown", 0))
               .globalCooldown(args.getFlagInteger("gcooldown", 0))
               .n(args.getFlagInteger("n", -1))
               .delay(args.getFlagInteger("delay", 0))
         );
         Messaging.sendTr(sender, "citizens.commands.npc.command.command-added", command, id);
      } else if (args.getString(1).equalsIgnoreCase("sequential")) {
         commands.setExecutionMode(
            commands.getExecutionMode() == CommandTrait.ExecutionMode.SEQUENTIAL ? CommandTrait.ExecutionMode.LINEAR : CommandTrait.ExecutionMode.SEQUENTIAL
         );
         Messaging.sendTr(
            sender,
            commands.getExecutionMode() == CommandTrait.ExecutionMode.SEQUENTIAL
               ? "citizens.commands.npc.commands.sequential-set"
               : "citizens.commands.npc.commands.sequential-unset"
         );
      } else if (args.getString(1).equalsIgnoreCase("remove")) {
         if (args.argsLength() == 2) {
            throw new CommandUsageException();
         }

         int id = args.getInteger(2);
         if (!commands.hasCommandId(id)) {
            throw new CommandException("citizens.commands.npc.command.unknown-id", id);
         }

         commands.removeCommandById(id);
         Messaging.sendTr(sender, "citizens.commands.npc.command.command-removed", id);
      } else if (args.getString(1).equalsIgnoreCase("permissions") || args.getString(1).equalsIgnoreCase("perms")) {
         List<String> temporaryPermissions = Arrays.asList(args.getSlice(2));
         commands.setTemporaryPermissions(temporaryPermissions);
         Messaging.sendTr(sender, "citizens.commands.npc.command.temporary-permissions-set", Joiner.on(' ').join(temporaryPermissions));
      } else if (args.getString(1).equalsIgnoreCase("cost")) {
         commands.setCost(args.getDouble(2));
         Messaging.sendTr(sender, "citizens.commands.npc.command.cost-set", args.getDouble(2));
      } else if (args.getString(1).equalsIgnoreCase("random")) {
         commands.setExecutionMode(
            commands.getExecutionMode() == CommandTrait.ExecutionMode.RANDOM ? CommandTrait.ExecutionMode.LINEAR : CommandTrait.ExecutionMode.RANDOM
         );
         Messaging.sendTr(
            sender,
            commands.getExecutionMode() == CommandTrait.ExecutionMode.RANDOM
               ? "citizens.commands.npc.commands.random-set"
               : "citizens.commands.npc.commands.random-unset"
         );
      } else {
         if (!args.getString(1).equalsIgnoreCase("itemcost")) {
            throw new CommandUsageException();
         }

         if (!(sender instanceof Player)) {
            throw new CommandException("citizens.commands.requirements.must-be-ingame");
         }

         InventoryMenu.create(new CommandTrait.ItemRequirementGUI(commands)).present((Player)sender);
      }
   }

   @Command(
      aliases = "npc",
      usage = "controllable|control (-m(ount),-y,-n,-o)",
      desc = "Toggles whether the NPC can be ridden and controlled",
      modifiers = {"controllable", "control"},
      min = 1,
      max = 1,
      flags = "myno"
   )
   public void controllable(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      if ((!npc.isSpawned() || sender.hasPermission("citizens.npc.controllable." + npc.getEntity().getType().name().toLowerCase().replace("_", "")))
         && sender.hasPermission("citizens.npc.controllable")) {
         if (!npc.hasTrait(Controllable.class)) {
            npc.addTrait(new Controllable(false));
         }

         Controllable trait = npc.getOrAddTrait(Controllable.class);
         boolean enabled = trait.toggle();
         if (args.hasFlag('y')) {
            enabled = trait.setEnabled(true);
         } else if (args.hasFlag('n')) {
            enabled = trait.setEnabled(false);
         }

         trait.setOwnerRequired(args.hasFlag('o'));
         String key = enabled ? "citizens.commands.npc.controllable.set" : "citizens.commands.npc.controllable.removed";
         Messaging.sendTr(sender, key, npc.getName());
         if (enabled && args.hasFlag('m') && sender instanceof Player) {
            trait.mount((Player)sender);
         }
      } else {
         throw new NoPermissionsException();
      }
   }

   @Command(aliases = "npc", usage = "copy (--name newname)", desc = "Copies an NPC", modifiers = "copy", min = 1, max = 1, permission = "citizens.npc.copy")
   public void copy(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      String name = args.getFlag("name", npc.getFullName());
      NPC copy = npc.clone();
      if (!copy.getFullName().equals(name)) {
         copy.setName(name);
      }

      if (copy.isSpawned() && args.getSenderLocation() != null) {
         Location location = args.getSenderLocation();
         location.getChunk().load();
         copy.teleport(location, TeleportCause.COMMAND);
         copy.getOrAddTrait(CurrentLocation.class).setLocation(location);
      }

      CommandSenderCreateNPCEvent event = (CommandSenderCreateNPCEvent)(sender instanceof Player
         ? new PlayerCloneNPCEvent((Player)sender, npc, copy)
         : new CommandSenderCloneNPCEvent(sender, npc, copy));
      Bukkit.getPluginManager().callEvent(event);
      if (event.isCancelled()) {
         event.getNPC().destroy();
         String reason = "Couldn't create NPC.";
         if (!event.getCancelReason().isEmpty()) {
            reason = reason + " Reason: " + event.getCancelReason();
         }

         throw new CommandException(reason);
      } else {
         Messaging.sendTr(sender, "citizens.commands.npc.copy.copied", npc.getName());
         this.selector.select(sender, copy);
      }
   }

   @Command(
      aliases = "npc",
      usage = "create [name] ((-b(aby),u(nspawned),s(ilent)) --at [x:y:z:world] --type [type] --trait ['trait1, trait2...'] --b [behaviours])",
      desc = "Create a new NPC",
      flags = "bus",
      modifiers = "create",
      min = 2,
      permission = "citizens.npc.create"
   )
   @Requirements
   public void create(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      String name = Colorizer.parseColors(args.getJoinedStrings(1).trim());
      EntityType type = EntityType.PLAYER;
      if (args.hasValueFlag("type")) {
         String inputType = args.getFlag("type");
         type = Util.matchEntityType(inputType);
         if (type == null) {
            throw new CommandException(Messaging.tr("citizens.commands.npc.create.invalid-mobtype", inputType));
         }

         if (!EntityControllers.controllerExistsForType(type)) {
            throw new CommandException(Messaging.tr("citizens.commands.npc.create.mobtype-missing", inputType));
         }
      }

      int nameLength = SpigotUtil.getMaxNameLength(type);
      if (name.length() > nameLength) {
         Messaging.sendErrorTr(sender, "citizens.commands.npc.create.npc-name-too-long", nameLength);
         name = name.substring(0, nameLength);
      }

      if (name.length() == 0) {
         throw new CommandException();
      } else if (!sender.hasPermission("citizens.npc.create.*")
         && !sender.hasPermission("citizens.npc.createall")
         && !sender.hasPermission("citizens.npc.create." + type.name().toLowerCase().replace("_", ""))) {
         throw new NoPermissionsException();
      } else {
         npc = CitizensAPI.getNPCRegistry().createNPC(type, name);
         String msg = "You created [[" + npc.getName() + "]] (ID [[" + npc.getId() + "]])";
         int age = 0;
         if (args.hasFlag('b')) {
            if (!Ageable.class.isAssignableFrom(type.getEntityClass())) {
               Messaging.sendErrorTr(sender, "citizens.commands.npc.age.cannot-be-aged", type.name().toLowerCase().replace("_", "-"));
            } else {
               age = -24000;
               msg = msg + " as a baby";
            }
         }

         if (args.hasFlag('s')) {
            npc.data().set("silent-sounds", true);
         }

         if (!Settings.Setting.SERVER_OWNS_NPCS.asBoolean()) {
            npc.getOrAddTrait(Owner.class).setOwner(sender);
         }

         npc.getOrAddTrait(MobType.class).setType(type);
         Location spawnLoc = null;
         if (sender instanceof Player) {
            spawnLoc = args.getSenderLocation();
         } else if (sender instanceof BlockCommandSender) {
            spawnLoc = args.getSenderLocation();
         }

         CommandSenderCreateNPCEvent event = (CommandSenderCreateNPCEvent)(sender instanceof Player
            ? new PlayerCreateNPCEvent((Player)sender, npc)
            : new CommandSenderCreateNPCEvent(sender, npc));
         Bukkit.getPluginManager().callEvent(event);
         if (event.isCancelled()) {
            npc.destroy();
            String reason = "Couldn't create NPC.";
            if (!event.getCancelReason().isEmpty()) {
               reason = reason + " Reason: " + event.getCancelReason();
            }

            throw new CommandException(reason);
         } else {
            if (args.hasValueFlag("at")) {
               spawnLoc = CommandContext.parseLocation(args.getSenderLocation(), args.getFlag("at"));
               spawnLoc.getChunk().load();
            }

            if (spawnLoc == null) {
               npc.destroy();
               throw new CommandException("citizens.commands.npc.create.invalid-location");
            } else {
               if (!args.hasFlag('u')) {
                  npc.spawn(spawnLoc, SpawnReason.CREATE);
               }

               if (args.hasValueFlag("trait")) {
                  Iterable<String> parts = Splitter.on(',').trimResults().split(args.getFlag("trait"));
                  StringBuilder builder = new StringBuilder();

                  for (String tr : parts) {
                     Trait trait = CitizensAPI.getTraitFactory().getTrait(tr);
                     if (trait != null) {
                        npc.addTrait(trait);
                        builder.append(StringHelper.wrap(tr) + ", ");
                     }
                  }

                  if (builder.length() > 0) {
                     builder.delete(builder.length() - 2, builder.length());
                  }

                  msg = msg + " with traits " + builder.toString();
               }

               if (args.hasValueFlag("template")) {
                  Iterable<String> parts = Splitter.on(',').trimResults().split(args.getFlag("template"));
                  StringBuilder builder = new StringBuilder();

                  for (String part : parts) {
                     Template template = Template.byName(part);
                     if (template != null) {
                        template.apply(npc);
                        builder.append(StringHelper.wrap(part) + ", ");
                     }
                  }

                  if (builder.length() > 0) {
                     builder.delete(builder.length() - 2, builder.length());
                  }

                  msg = msg + " with templates " + builder.toString();
               }

               if (npc.getEntity() instanceof Ageable) {
                  npc.getOrAddTrait(Age.class).setAge(age);
               }

               this.selector.select(sender, npc);
               Messaging.send(sender, msg + '.');
            }
         }
      }
   }

   @Command(aliases = "npc", usage = "despawn (id)", desc = "Despawn a NPC", modifiers = "despawn", min = 1, max = 2, permission = "citizens.npc.despawn")
   @Requirements
   public void despawn(final CommandContext args, final CommandSender sender, NPC npc) throws CommandException {
      NPCCommandSelector.Callback callback = new NPCCommandSelector.Callback() {
         @Override
         public void run(NPC npc) throws CommandException {
            if (npc == null) {
               throw new CommandException("citizens.commands.npc.spawn.missing-npc-id", args.getString(1));
            } else {
               npc.getOrAddTrait(Spawned.class).setSpawned(false);
               npc.despawn(DespawnReason.REMOVAL);
               Messaging.sendTr(sender, "citizens.commands.npc.despawn.despawned", npc.getName());
            }
         }
      };
      if (npc != null && args.argsLength() != 2) {
         callback.run(npc);
      } else {
         if (args.argsLength() < 2) {
            throw new CommandException("citizens.commands.requirements.must-have-selected");
         }

         NPCCommandSelector.startWithCallback(callback, CitizensAPI.getNPCRegistry(), sender, args, args.getString(1));
      }
   }

   @Command(aliases = "npc", usage = "drops", desc = "Edit an NPC's drops", modifiers = "drops", min = 1, max = 1, permission = "citizens.npc.drops")
   @Requirements(ownership = true, selected = true)
   public void drops(CommandContext args, Player sender, NPC npc) throws CommandException {
      DropsTrait trait = npc.getOrAddTrait(DropsTrait.class);
      trait.displayEditor(sender);
   }

   @Command(
      aliases = "npc",
      usage = "enderman -a[ngry]",
      desc = "Set enderman modifiers",
      flags = "a",
      modifiers = "enderman",
      min = 1,
      max = 2,
      permission = "citizens.npc.enderman"
   )
   public void enderman(CommandContext args, Player sender, NPC npc) throws CommandException {
      if (args.hasFlag('a')) {
         boolean angry = npc.getOrAddTrait(EndermanTrait.class).toggleAngry();
         Messaging.sendTr(sender, angry ? "citizens.commands.npc.enderman.angry-set" : "citizens.commands.npc.enderman.angry-unset", npc.getName());
      }

      throw new CommandUsageException();
   }

   @Command(
      aliases = "npc",
      usage = "flyable (true|false)",
      desc = "Toggles or sets an NPC's flyable status",
      modifiers = "flyable",
      min = 1,
      max = 2,
      permission = "citizens.npc.flyable"
   )
   @Requirements(
      selected = true,
      ownership = true,
      excludedTypes = {EntityType.BAT, EntityType.BLAZE, EntityType.ENDER_DRAGON, EntityType.GHAST, EntityType.WITHER}
   )
   public void flyable(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      boolean flyable = args.argsLength() == 2 ? args.getString(1).equals("true") : !npc.isFlyable();
      npc.setFlyable(flyable);
      flyable = npc.isFlyable();
      Messaging.sendTr(sender, flyable ? "citizens.commands.npc.flyable.set" : "citizens.commands.npc.flyable.unset", npc.getName());
   }

   @Command(
      aliases = "npc",
      usage = "follow (player name|NPC id) (-p[rotect])",
      desc = "Toggles NPC following you",
      flags = "p",
      modifiers = "follow",
      min = 1,
      max = 2,
      permission = "citizens.npc.follow"
   )
   public void follow(CommandContext args, final Player sender, final NPC npc) throws CommandException {
      final boolean protect = args.hasFlag('p');
      String name = sender.getName();
      if (args.argsLength() > 1) {
         name = args.getString(1);
      }

      OfflinePlayer player = Bukkit.getOfflinePlayer(name);
      if (player == null) {
         NPCCommandSelector.Callback callback = new NPCCommandSelector.Callback() {
            @Override
            public void run(NPC followingNPC) throws CommandException {
               if (followingNPC == null) {
                  throw new CommandException("citizens.commands.requirements.must-have-selected");
               } else if (!(sender instanceof ConsoleCommandSender) && !followingNPC.getOrAddTrait(Owner.class).isOwnedBy(sender)) {
                  throw new CommandException("citizens.commands.requirements.must-be-owner");
               } else if (followingNPC.getEntity() instanceof Player) {
                  boolean following = followingNPC.getOrAddTrait(FollowTrait.class).toggle((Player)followingNPC.getEntity(), protect);
                  Messaging.sendTr(
                     sender, following ? "citizens.commands.npc.follow.set" : "citizens.commands.npc.follow.unset", npc.getName(), followingNPC.getName()
                  );
               } else {
                  throw new CommandException();
               }
            }
         };
         NPCCommandSelector.startWithCallback(callback, CitizensAPI.getNPCRegistry(), sender, args, args.getString(1));
      } else {
         boolean following = npc.getOrAddTrait(FollowTrait.class).toggle(player, protect);
         Messaging.sendTr(sender, following ? "citizens.commands.npc.follow.set" : "citizens.commands.npc.follow.unset", npc.getName(), player.getName());
      }
   }

   @Command(
      aliases = "npc",
      usage = "gamemode [gamemode]",
      desc = "Changes the gamemode",
      modifiers = "gamemode",
      min = 1,
      max = 2,
      permission = "citizens.npc.gamemode"
   )
   @Requirements(selected = true, ownership = true, types = EntityType.PLAYER)
   public void gamemode(CommandContext args, CommandSender sender, NPC npc) {
      Player player = (Player)npc.getEntity();
      if (args.argsLength() == 1) {
         Messaging.sendTr(sender, "citizens.commands.npc.gamemode.describe", npc.getName(), player.getGameMode().name().toLowerCase());
      } else {
         GameMode mode = null;

         try {
            int value = args.getInteger(1);
            mode = GameMode.getByValue(value);
         } catch (NumberFormatException var9) {
            try {
               mode = GameMode.valueOf(args.getString(1).toUpperCase());
            } catch (IllegalArgumentException var8) {
            }
         }

         if (mode == null) {
            Messaging.sendErrorTr(sender, "citizens.commands.npc.gamemode.invalid", args.getString(1));
         } else {
            npc.getOrAddTrait(GameModeTrait.class).setGameMode(mode);
            Messaging.sendTr(sender, "citizens.commands.npc.gamemode.set", mode.name().toLowerCase());
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "glowing --color [minecraft chat color]",
      desc = "Toggles an NPC's glowing status",
      modifiers = "glowing",
      min = 1,
      max = 1,
      permission = "citizens.npc.glowing"
   )
   @Requirements(selected = true, ownership = true)
   public void glowing(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      if (args.hasValueFlag("color")) {
         ChatColor chatColor = Util.matchEnum(ChatColor.values(), args.getFlag("color"));
         if (!(npc.getEntity() instanceof Player)) {
            throw new CommandException("citizens.commands.npc.glowing.player-only");
         } else {
            npc.getOrAddTrait(ScoreboardTrait.class).setColor(chatColor);
            if (!npc.data().has("glowing")) {
               npc.data().setPersistent("glowing", true);
            }

            Messaging.sendTr(
               sender,
               "citizens.commands.npc.glowing.color-set",
               npc.getName(),
               chatColor == null ? ChatColor.WHITE + "white" : chatColor + Util.prettyEnum(chatColor)
            );
         }
      } else {
         npc.data().setPersistent("glowing", !npc.data().get("glowing", false));
         boolean glowing = npc.data().<Boolean>get("glowing");
         Messaging.sendTr(sender, glowing ? "citizens.commands.npc.glowing.set" : "citizens.commands.npc.glowing.unset", npc.getName());
      }
   }

   @Command(aliases = "npc", usage = "gravity", desc = "Toggles gravity", modifiers = "gravity", min = 1, max = 1, permission = "citizens.npc.gravity")
   public void gravity(CommandContext args, CommandSender sender, NPC npc) {
      boolean enabled = npc.getOrAddTrait(Gravity.class).toggle();
      String key = !enabled ? "citizens.commands.npc.gravity.enabled" : "citizens.commands.npc.gravity.disabled";
      Messaging.sendTr(sender, key, npc.getName());
   }

   @Command(
      aliases = "npc",
      usage = "hologram add [text] | set [line #] [text] | remove [line #] | clear | lineheight [height] | direction [up|down]",
      desc = "Controls NPC hologram text",
      modifiers = "hologram",
      min = 1,
      max = -1,
      permission = "citizens.npc.hologram"
   )
   public void hologram(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      HologramTrait trait = npc.getOrAddTrait(HologramTrait.class);
      if (args.argsLength() != 1) {
         if (args.getString(1).equalsIgnoreCase("set")) {
            if (args.argsLength() == 2) {
               throw new CommandException("citizens.commands.npc.hologram.invalid-text-id");
            }

            int idx = Math.max(0, args.getInteger(2));
            if (idx >= trait.getLines().size()) {
               throw new CommandException("citizens.commands.npc.hologram.invalid-text-id");
            }

            if (args.argsLength() == 3) {
               throw new CommandException("citizens.commands.npc.hologram.text-missing");
            }

            trait.setLine(idx, args.getJoinedStrings(3));
            Messaging.sendTr(sender, "citizens.commands.npc.hologram.text-set", idx, args.getJoinedStrings(3));
         } else if (args.getString(1).equalsIgnoreCase("add")) {
            if (args.argsLength() == 2) {
               throw new CommandException("citizens.commands.npc.hologram.text-missing");
            }

            trait.addLine(args.getJoinedStrings(2));
            Messaging.sendTr(sender, "citizens.commands.npc.hologram.line-add", args.getJoinedStrings(2));
         } else if (args.getString(1).equalsIgnoreCase("remove")) {
            if (args.argsLength() == 2) {
               throw new CommandException("citizens.commands.npc.hologram.invalid-text-id");
            }

            int idxx = Math.max(0, args.getInteger(2));
            if (idxx >= trait.getLines().size()) {
               throw new CommandException("citizens.commands.npc.hologram.invalid-text-id");
            }

            trait.removeLine(idxx);
            Messaging.sendTr(sender, "citizens.commands.npc.hologram.line-removed", idxx);
         } else if (args.getString(1).equalsIgnoreCase("clear")) {
            trait.clear();
            Messaging.sendTr(sender, "citizens.commands.npc.hologram.cleared");
         } else if (args.getString(1).equalsIgnoreCase("lineheight")) {
            trait.setLineHeight(args.getDouble(2));
            Messaging.sendTr(sender, "citizens.commands.npc.hologram.line-height-set", args.getDouble(2));
         } else if (args.getString(1).equalsIgnoreCase("direction")) {
            HologramTrait.HologramDirection direction = args.getString(2).equalsIgnoreCase("up")
               ? HologramTrait.HologramDirection.BOTTOM_UP
               : HologramTrait.HologramDirection.TOP_DOWN;
            trait.setDirection(direction);
            Messaging.sendTr(sender, "citizens.commands.npc.hologram.direction-set", Util.prettyEnum(direction));
         }
      } else {
         String output = Messaging.tr("citizens.commands.npc.hologram.text-describe-header", npc.getName());
         List<String> lines = trait.getLines();

         for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            output = output + "<br>    [[" + i + "]] - " + line;
         }

         Messaging.send(sender, output);
      }
   }

   @Command(
      aliases = "npc",
      usage = "horse|llama|donkey|mule (--color color) (--type type) (--style style) (-cb)",
      desc = "Sets horse and horse-like entity modifiers",
      help = "Use the -c flag to make the NPC have a chest, or the -b flag to stop them from having a chest.",
      modifiers = {"horse", "llama", "donkey", "mule"},
      min = 1,
      max = 1,
      flags = "cb",
      permission = "citizens.npc.horse"
   )
   @Requirements(selected = true, ownership = true)
   public void horse(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      EntityType type = npc.getOrAddTrait(MobType.class).getType();
      if (!Util.isHorse(type)) {
         throw new CommandException("citizens.commands.requirements.disallowed-mobtype", Util.prettyEnum(type));
      } else {
         HorseModifiers horse = npc.getOrAddTrait(HorseModifiers.class);
         String output = "";
         if (args.hasFlag('c')) {
            horse.setCarryingChest(true);
            output = output + Messaging.tr("citizens.commands.npc.horse.chest-set") + " ";
         } else if (args.hasFlag('b')) {
            horse.setCarryingChest(false);
            output = output + Messaging.tr("citizens.commands.npc.horse.chest-unset") + " ";
         }

         if (type == EntityType.HORSE && (args.hasValueFlag("color") || args.hasValueFlag("colour"))) {
            String colorRaw = args.getFlag("color", args.getFlag("colour"));
            Color color = Util.matchEnum(Color.values(), colorRaw);
            if (color == null) {
               String valid = Util.listValuesPretty(Color.values());
               throw new CommandException("citizens.commands.npc.horse.invalid-color", valid);
            }

            horse.setColor(color);
            output = output + Messaging.tr("citizens.commands.npc.horse.color-set", Util.prettyEnum(color));
         }

         if (type == EntityType.HORSE && args.hasValueFlag("style")) {
            Style style = Util.matchEnum(Style.values(), args.getFlag("style"));
            if (style == null) {
               String valid = Util.listValuesPretty(Style.values());
               throw new CommandException("citizens.commands.npc.horse.invalid-style", valid);
            }

            horse.setStyle(style);
            output = output + Messaging.tr("citizens.commands.npc.horse.style-set", Util.prettyEnum(style));
         }

         if (output.isEmpty()) {
            Messaging.sendTr(
               sender, "citizens.commands.npc.horse.describe", Util.prettyEnum(horse.getColor()), Util.prettyEnum(type), Util.prettyEnum(horse.getStyle())
            );
         } else {
            sender.sendMessage(output);
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "id",
      desc = "Sends the selected NPC's ID to the sender",
      modifiers = "id",
      min = 1,
      max = 1,
      permission = "citizens.npc.id"
   )
   public void id(CommandContext args, CommandSender sender, NPC npc) {
      Messaging.send(sender, npc.getId());
   }

   @Command(
      aliases = "npc",
      usage = "inventory",
      desc = "Show's an NPC's inventory",
      modifiers = "inventory",
      min = 1,
      max = 1,
      permission = "citizens.npc.inventory"
   )
   public void inventory(CommandContext args, CommandSender sender, NPC npc) {
      npc.getOrAddTrait(Inventory.class).openInventory((Player)sender);
   }

   @Command(
      aliases = "npc",
      usage = "item [item] (data)",
      desc = "Sets the NPC's item",
      modifiers = "item",
      min = 2,
      max = 3,
      flags = "",
      permission = "citizens.npc.item"
   )
   @Requirements(selected = true, ownership = true, types = {EntityType.DROPPED_ITEM, EntityType.ITEM_FRAME, EntityType.FALLING_BLOCK})
   public void item(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      Material mat = Material.matchMaterial(args.getString(1));
      if (mat == null) {
         throw new CommandException("citizens.commands.npc.item.unknown-material");
      } else {
         int data = args.getInteger(2, 0);
         npc.data().setPersistent("item-type-id", mat.name());
         npc.data().setPersistent("item-type-data", data);
         switch (npc.getEntity().getType()) {
            case DROPPED_ITEM:
               ((Item)npc.getEntity()).getItemStack().setType(mat);
               break;
            case ITEM_FRAME:
               ((ItemFrame)npc.getEntity()).getItem().setType(mat);
         }

         if (npc.isSpawned()) {
            npc.despawn(DespawnReason.PENDING_RESPAWN);
            npc.spawn(npc.getStoredLocation(), SpawnReason.RESPAWN);
         }

         Messaging.sendTr(sender, "citizens.commands.npc.item.item-set", Util.prettyEnum(mat));
      }
   }

   @Command(
      aliases = "npc",
      usage = "leashable",
      desc = "Toggles leashability",
      modifiers = "leashable",
      min = 1,
      max = 1,
      flags = "t",
      permission = "citizens.npc.leashable"
   )
   public void leashable(CommandContext args, CommandSender sender, NPC npc) {
      boolean vulnerable = !npc.data().get("protected-leash", true);
      if (args.hasFlag('t')) {
         npc.data().set("protected-leash", vulnerable);
      } else {
         npc.data().setPersistent("protected-leash", vulnerable);
      }

      String key = vulnerable ? "citizens.commands.npc.leashable.stopped" : "citizens.commands.npc.leashable.set";
      Messaging.sendTr(sender, key, npc.getName());
   }

   @Command(
      aliases = "npc",
      usage = "list (page) ((-a) --owner (owner) --type (type) --char (char) --registry (name))",
      desc = "List NPCs",
      flags = "a",
      modifiers = "list",
      min = 1,
      max = 2,
      permission = "citizens.npc.list"
   )
   @Requirements
   public void list(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      NPCRegistry source = args.hasValueFlag("registry") ? CitizensAPI.getNamedNPCRegistry(args.getFlag("registry")) : CitizensAPI.getNPCRegistry();
      if (source == null) {
         throw new CommandException();
      } else {
         List<NPC> npcs = new ArrayList<>();
         if (args.hasFlag('a')) {
            for (NPC add : source.sorted()) {
               npcs.add(add);
            }
         } else if (args.getValueFlags().size() == 0 && sender instanceof Player) {
            for (NPC add : source.sorted()) {
               if (!npcs.contains(add) && add.getOrAddTrait(Owner.class).isOwnedBy(sender)) {
                  npcs.add(add);
               }
            }
         } else {
            if (args.hasValueFlag("owner")) {
               String name = args.getFlag("owner");

               for (NPC addx : source.sorted()) {
                  if (!npcs.contains(addx) && addx.getOrAddTrait(Owner.class).isOwnedBy(name)) {
                     npcs.add(addx);
                  }
               }
            }

            if (args.hasValueFlag("type")) {
               EntityType type = Util.matchEntityType(args.getFlag("type"));
               if (type == null) {
                  throw new CommandException("citizens.commands.invalid-mobtype", type);
               }

               for (NPC addxx : source) {
                  if (!npcs.contains(addxx) && addxx.getOrAddTrait(MobType.class).getType() == type) {
                     npcs.add(addxx);
                  }
               }
            }
         }

         Paginator paginator = new Paginator().header("NPCs").console(sender instanceof ConsoleCommandSender);
         paginator.addLine("<e><o>ID  <a><o>Name");

         for (int i = 0; i < npcs.size(); i += 2) {
            String line = "<e>" + npcs.get(i).getId() + "<a>  " + npcs.get(i).getName();
            if (npcs.size() >= i + 2) {
               line = line + "      <e>" + npcs.get(i + 1).getId() + "<a>  " + npcs.get(i + 1).getName();
            }

            paginator.addLine(line);
         }

         int page = args.getInteger(1, 1);
         if (!paginator.sendPage(sender, page)) {
            throw new CommandException("citizens.commands.page-missing");
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "lookclose --(random|r)look [true|false] --(random|r)pitchrange [min,max] --(random|r)yawrange [min,max]",
      desc = "Toggle whether a NPC will look when a player is near",
      modifiers = {"lookclose", "look", "rotate"},
      min = 1,
      max = 1,
      permission = "citizens.npc.lookclose"
   )
   public void lookClose(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      boolean toggle = true;
      if (args.hasAnyValueFlag("randomlook", "rlook")) {
         boolean enableRandomLook = Boolean.parseBoolean(args.getFlag("randomlook", args.getFlag("rlook")));
         npc.getOrAddTrait(LookClose.class).setRandomLook(enableRandomLook);
         Messaging.sendTr(
            sender, enableRandomLook ? "citizens.commands.npc.lookclose.random-set" : "citizens.commands.npc.lookclose.random-stopped", npc.getName()
         );
         toggle = false;
      }

      if (args.hasAnyValueFlag("randomlookdelay", "rlookdelay")) {
         int delay = Integer.parseInt(args.getFlag("randomlookdelay", args.getFlag("rlookdelay")));
         delay = Math.max(1, delay);
         npc.getOrAddTrait(LookClose.class).setRandomLookDelay(delay);
         Messaging.sendTr(sender, "citizens.commands.npc.lookclose.random-look-delay-set", npc.getName(), delay);
         toggle = false;
      }

      if (args.hasAnyValueFlag("randompitchrange", "rpitchrange")) {
         String flag = args.getFlag("randompitchrange", args.getFlag("rpitchrange"));

         try {
            String[] parts = flag.split(",");
            float min = Float.parseFloat(parts[0]);
            float max = Float.parseFloat(parts[1]);
            if (min > max) {
               throw new IllegalArgumentException();
            }

            npc.getOrAddTrait(LookClose.class).setRandomLookPitchRange(min, max);
         } catch (Exception var10) {
            throw new CommandException(Messaging.tr("citizens.commands.npc.lookclose.error-random-range", flag));
         }

         Messaging.sendTr(sender, "citizens.commands.npc.lookclose.random-pitch-range-set", npc.getName(), flag);
         toggle = false;
      }

      if (args.hasAnyValueFlag("randomyawrange", "ryawrange")) {
         String flag = args.getFlag("randomyawrange", args.getFlag("ryawrange"));

         try {
            String[] parts = flag.split(",");
            float min = Float.parseFloat(parts[0]);
            float max = Float.parseFloat(parts[1]);
            if (min > max) {
               throw new IllegalArgumentException();
            }

            npc.getOrAddTrait(LookClose.class).setRandomLookYawRange(min, max);
         } catch (Exception var9) {
            throw new CommandException(Messaging.tr("citizens.commands.npc.lookclose.error-random-range", flag));
         }

         Messaging.sendTr(sender, "citizens.commands.npc.lookclose.random-yaw-range-set", npc.getName(), flag);
         toggle = false;
      }

      if (toggle) {
         Messaging.sendTr(
            sender,
            npc.getOrAddTrait(LookClose.class).toggle() ? "citizens.commands.npc.lookclose.set" : "citizens.commands.npc.lookclose.stopped",
            npc.getName()
         );
      }
   }

   @Command(
      aliases = "npc",
      usage = "metadata set|get|remove [key] (value) (-t(emporary))",
      desc = "Manages NPC metadata",
      modifiers = "metadata",
      flags = "t",
      min = 2,
      max = 4,
      permission = "citizens.npc.metadata"
   )
   @Requirements(selected = true, ownership = true)
   public void metadata(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      String command = args.getString(1).toLowerCase();
      if (command.equals("set")) {
         if (args.argsLength() != 4) {
            throw new CommandException();
         }

         if (args.hasFlag('t')) {
            npc.data().set(args.getString(2), args.getString(3));
         } else {
            npc.data().setPersistent(args.getString(2), args.getString(3));
         }

         Messaging.sendTr(sender, "citizens.commands.npc.metadata.set", args.getString(2), args.getString(3));
      } else if (command.equals("get")) {
         if (args.argsLength() != 3) {
            throw new CommandException();
         }

         Messaging.send(sender, npc.data().get(args.getString(2), "null"));
      } else if (command.equals("remove")) {
         if (args.argsLength() != 3) {
            throw new CommandException();
         }

         npc.data().remove(args.getString(2));
         Messaging.sendTr(sender, "citizens.commands.npc.metadata.unset", args.getString(2));
      }
   }

   @Command(
      aliases = "npc",
      usage = "minecart (--item item_name(:data)) (--offset offset)",
      desc = "Sets minecart item",
      modifiers = "minecart",
      min = 1,
      max = 1,
      flags = "",
      permission = "citizens.npc.minecart"
   )
   @Requirements(
      selected = true,
      ownership = true,
      types = {
            EntityType.MINECART,
            EntityType.MINECART_CHEST,
            EntityType.MINECART_COMMAND,
            EntityType.MINECART_FURNACE,
            EntityType.MINECART_HOPPER,
            EntityType.MINECART_MOB_SPAWNER,
            EntityType.MINECART_TNT
      }
   )
   public void minecart(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      if (args.hasValueFlag("item")) {
         String raw = args.getFlag("item");
         int data = 0;
         if (raw.contains(":")) {
            int dataIndex = raw.indexOf(58);
            data = Integer.parseInt(raw.substring(dataIndex + 1));
            raw = raw.substring(0, dataIndex);
         }

         Material material = Material.matchMaterial(raw);
         if (material == null) {
            throw new CommandException();
         }

         npc.data().setPersistent("minecart-item-name", material.name());
         npc.data().setPersistent("minecart-item-data", data);
      }

      if (args.hasValueFlag("offset")) {
         npc.data().setPersistent("minecart-item-offset", args.getFlagInteger("offset"));
      }

      Messaging.sendTr(
         sender,
         "citizens.commands.npc.minecart.set",
         npc.data().get("minecart-item-name", ""),
         npc.data().get("minecart-item-data", 0),
         npc.data().get("minecart-item-offset", 0)
      );
   }

   @Command(
      aliases = "npc",
      usage = "mount (--onnpc <npc id>) (-c (ancel))",
      desc = "Mounts a controllable NPC",
      modifiers = "mount",
      min = 1,
      max = 1,
      flags = "c",
      permission = "citizens.npc.mount"
   )
   public void mount(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      if (args.hasValueFlag("onnpc")) {
         NPC mount;
         try {
            UUID uuid = UUID.fromString(args.getFlag("onnpc"));
            mount = CitizensAPI.getNPCRegistry().getByUniqueId(uuid);
         } catch (IllegalArgumentException var7) {
            mount = CitizensAPI.getNPCRegistry().getById(args.getFlagInteger("onnpc"));
         }

         if (mount == null || !mount.isSpawned()) {
            throw new CommandException(Messaging.tr("citizens.commands.npc.mount.must-be-spawned", args.getFlag("onnpc")));
         } else if (mount.equals(npc)) {
            throw new CommandException("citizens.commands.npc.mount.mount-on-itself");
         } else {
            NMS.mount(mount.getEntity(), npc.getEntity());
         }
      } else if (args.hasFlag('c')) {
         npc.getOrAddTrait(MountTrait.class).unmount();
      } else {
         boolean enabled = npc.hasTrait(Controllable.class) && npc.getOrAddTrait(Controllable.class).isEnabled();
         if (!enabled) {
            Messaging.sendTr(sender, "citizens.commands.npc.controllable.not-controllable", npc.getName());
         } else if (!(sender instanceof Player)) {
            throw new CommandException("citizens.commands.requirements.must-be-ingame");
         } else {
            Player player = (Player)sender;
            boolean success = npc.getOrAddTrait(Controllable.class).mount(player);
            if (!success) {
               Messaging.sendTr(player, "citizens.commands.npc.mount.failed", npc.getName());
            }
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "moveto x:y:z:world | x y z world",
      desc = "Teleports a NPC to a given location",
      modifiers = "moveto",
      min = 1,
      permission = "citizens.npc.moveto"
   )
   public void moveto(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      if (!npc.isSpawned()) {
         npc.spawn(npc.getOrAddTrait(CurrentLocation.class).getLocation(), SpawnReason.COMMAND);
      }

      if (!npc.isSpawned()) {
         throw new CommandException("NPC could not be spawned.");
      } else {
         Location current = npc.getEntity().getLocation();
         Location to;
         if (args.argsLength() > 1) {
            String[] parts = (String[])Iterables.toArray(Splitter.on(':').split(args.getJoinedStrings(1, ':')), String.class);
            if (parts.length != 4 && parts.length != 3) {
               throw new CommandException("citizens.commands.npc.moveto.format");
            }

            double x = Double.parseDouble(parts[0]);
            double y = Double.parseDouble(parts[1]);
            double z = Double.parseDouble(parts[2]);
            World world = parts.length == 4 ? Bukkit.getWorld(parts[3]) : current.getWorld();
            if (world == null) {
               throw new CommandException("citizens.commands.errors.missing-world");
            }

            to = new Location(world, x, y, z, current.getYaw(), current.getPitch());
         } else {
            to = current.clone();
            if (args.hasValueFlag("x")) {
               to.setX(args.getFlagDouble("x"));
            }

            if (args.hasValueFlag("y")) {
               to.setY(args.getFlagDouble("y"));
            }

            if (args.hasValueFlag("z")) {
               to.setZ(args.getFlagDouble("z"));
            }

            if (args.hasValueFlag("yaw")) {
               to.setYaw((float)args.getFlagDouble("yaw"));
            }

            if (args.hasValueFlag("pitch")) {
               to.setPitch((float)args.getFlagDouble("pitch"));
            }

            if (args.hasValueFlag("world")) {
               World world = Bukkit.getWorld(args.getFlag("world"));
               if (world == null) {
                  throw new CommandException("citizens.commands.errors.missing-world");
               }

               to.setWorld(world);
            }
         }

         npc.teleport(to, TeleportCause.COMMAND);
         NMS.look(npc.getEntity(), to.getYaw(), to.getPitch());
         Messaging.sendTr(sender, "citizens.commands.npc.moveto.teleported", npc.getName(), Util.prettyPrintLocation(to));
      }
   }

   @Command(
      aliases = "npc",
      modifiers = "name",
      usage = "name",
      desc = "Toggle nameplate visibility",
      min = 1,
      max = 1,
      flags = "h",
      permission = "citizens.npc.name"
   )
   @Requirements(selected = true, ownership = true, livingEntity = true)
   public void name(CommandContext args, CommandSender sender, NPC npc) {
      String old = npc.data().get("nameplate-visible", true).toString();
      if (args.hasFlag('h')) {
         old = "hover";
      } else {
         old = old.equals("hover") ? "true" : "" + !Boolean.parseBoolean(old);
      }

      npc.data().setPersistent("nameplate-visible", old);
      Messaging.sendTr(sender, "citizens.commands.npc.nameplate.toggled");
   }

   @Command(aliases = "npc", desc = "Show basic NPC information", max = 0, permission = "citizens.npc.info")
   public void npc(CommandContext args, CommandSender sender, NPC npc) {
      Messaging.send(sender, StringHelper.wrapHeader(npc.getName()));
      Messaging.send(sender, "    <a>ID: <e>" + npc.getId());
      EntityType type = npc.getOrAddTrait(MobType.class).getType();
      Messaging.send(sender, "    <a>UUID: <e>" + npc.getUniqueId() + (npc.isSpawned() && type == EntityType.PLAYER ? "(v4)" : ""));
      Messaging.send(sender, "    <a>Type: <e>" + type);
      if (npc.isSpawned()) {
         Location loc = npc.getEntity().getLocation();
         String format = "    <a>Spawned at <e>%d, %d, %d <a>in world<e> %s";
         Messaging.send(sender, String.format(format, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), loc.getWorld().getName()));
      }

      Messaging.send(sender, "    <a>Traits<e>");

      for (Trait trait : npc.getTraits()) {
         if (!CitizensAPI.getTraitFactory().isInternalTrait(trait)) {
            String message = "     <e>- <a>" + trait.getName();
            Messaging.send(sender, message);
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "ocelot (--type type) (-s(itting), -n(ot sitting))",
      desc = "Set the ocelot type of an NPC and whether it is sitting",
      modifiers = "ocelot",
      min = 1,
      max = 1,
      requiresFlags = true,
      flags = "sn",
      permission = "citizens.npc.ocelot"
   )
   @Requirements(selected = true, ownership = true, types = EntityType.OCELOT)
   public void ocelot(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      OcelotModifiers trait = npc.getOrAddTrait(OcelotModifiers.class);
      if (args.hasFlag('s')) {
         trait.setSitting(true);
      } else if (args.hasFlag('n')) {
         trait.setSitting(false);
      }

      if (args.hasValueFlag("type")) {
         Type type = Util.matchEnum(Type.values(), args.getFlag("type"));
         if (type == null) {
            String valid = Util.listValuesPretty(Type.values());
            throw new CommandException("citizens.commands.npc.ocelot.invalid-type", valid);
         }

         trait.setType(type);
         if (!trait.supportsOcelotType()) {
            Messaging.sendErrorTr(sender, "citizens.commands.npc.ocelot.deprecated");
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "owner [name]",
      desc = "Set the owner of an NPC",
      modifiers = "owner",
      min = 1,
      max = 2,
      permission = "citizens.npc.owner"
   )
   public void owner(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      Owner ownerTrait = npc.getOrAddTrait(Owner.class);
      if (args.argsLength() == 1) {
         Messaging.sendTr(sender, "citizens.commands.npc.owner.owner", npc.getName(), ownerTrait.getOwner());
      } else {
         String name = args.getString(1);
         if (ownerTrait.isOwnedBy(name)) {
            throw new CommandException("citizens.commands.npc.owner.already-owner", name, npc.getName());
         } else {
            ownerTrait.setOwner(name);
            boolean serverOwner = name.equalsIgnoreCase("server");
            Messaging.sendTr(sender, serverOwner ? "citizens.commands.npc.owner.set-server" : "citizens.commands.npc.owner.set", npc.getName(), name);
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "passive (--set [true|false])",
      desc = "Sets whether an NPC damages other entities or not",
      modifiers = "passive",
      min = 1,
      max = 1,
      permission = "citizens.npc.passive"
   )
   public void passive(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      boolean passive = args.hasValueFlag("set") ? Boolean.parseBoolean(args.getFlag("set")) : npc.data().get("damage-others", true);
      npc.data().setPersistent("damage-others", !passive);
      Messaging.sendTr(sender, passive ? "citizens.commands.npc.passive.set" : "citizens.commands.npc.passive.unset", npc.getName());
   }

   @Command(
      aliases = "npc",
      usage = "pathopt --avoid-water|aw [true|false] --stationary-ticks [ticks] --attack-range [range] --distance-margin [margin] --path-distance-margin [margin] --use-new-finder [true|false]",
      desc = "Sets an NPC's pathfinding options",
      modifiers = {"pathopt", "po", "patho"},
      min = 1,
      max = 1,
      permission = "citizens.npc.pathfindingoptions"
   )
   public void pathfindingOptions(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      String output = "";
      if (args.hasValueFlag("avoid-water") || args.hasValueFlag("aw")) {
         String raw = args.getFlag("avoid-water", args.getFlag("aw"));
         boolean avoid = Boolean.parseBoolean(raw);
         npc.getNavigator().getDefaultParameters().avoidWater(avoid);
         output = output
            + Messaging.tr(avoid ? "citizens.commands.npc.pathopt.avoid-water-set" : "citizens.commands.npc.pathopt.avoid-water-unset", npc.getName());
      }

      if (args.hasValueFlag("stationary-ticks")) {
         int ticks = Integer.parseInt(args.getFlag("stationary-ticks"));
         if (ticks < 0) {
            throw new CommandUsageException();
         }

         npc.getNavigator().getDefaultParameters().stationaryTicks(ticks);
         output = output + Messaging.tr("citizens.commands.npc.pathopt.stationary-ticks-set", npc.getName(), ticks);
      }

      if (args.hasValueFlag("distance-margin")) {
         double distance = Double.parseDouble(args.getFlag("distance-margin"));
         if (distance < 0.0) {
            throw new CommandUsageException();
         }

         npc.getNavigator().getDefaultParameters().distanceMargin(Math.pow(distance, 2.0));
         output = output + Messaging.tr("citizens.commands.npc.pathopt.distance-margin-set", npc.getName(), distance);
      }

      if (args.hasValueFlag("path-distance-margin")) {
         double distance = Double.parseDouble(args.getFlag("path-distance-margin"));
         if (distance < 0.0) {
            throw new CommandUsageException();
         }

         npc.getNavigator().getDefaultParameters().pathDistanceMargin(Math.pow(distance, 2.0));
         output = output + Messaging.tr("citizens.commands.npc.pathopt.path-distance-margin-set", npc.getName(), distance);
      }

      if (args.hasValueFlag("attack-range")) {
         double range = Double.parseDouble(args.getFlag("attack-range"));
         if (range < 0.0) {
            throw new CommandUsageException();
         }

         npc.getNavigator().getDefaultParameters().attackRange(Math.pow(range, 2.0));
         output = output + Messaging.tr("citizens.commands.npc.pathopt.attack-range-set", npc.getName(), range);
      }

      if (args.hasValueFlag("use-new-finder")) {
         String raw = args.getFlag("use-new-finder", args.getFlag("unf"));
         boolean use = Boolean.parseBoolean(raw);
         npc.getNavigator().getDefaultParameters().useNewPathfinder(use);
         output = output + Messaging.tr("citizens.commands.npc.pathopt.use-new-finder", npc.getName(), use);
      }

      if (output.isEmpty()) {
         throw new CommandUsageException();
      } else {
         Messaging.send(sender, output);
      }
   }

   @Command(
      aliases = "npc",
      usage = "pathrange [range]",
      desc = "Sets an NPC's pathfinding range",
      modifiers = {"pathrange", "pathfindingrange", "prange"},
      min = 2,
      max = 2,
      permission = "citizens.npc.pathfindingrange"
   )
   public void pathfindingRange(CommandContext args, CommandSender sender, NPC npc) {
      double range = Math.max(1.0, args.getDouble(1));
      npc.getNavigator().getDefaultParameters().range((float)range);
      Messaging.sendTr(sender, "citizens.commands.npc.pathfindingrange.set", range);
   }

   @Command(
      aliases = "npc",
      usage = "pathto [x] [y] [z]",
      desc = "Starts pathfinding to a certain location",
      modifiers = "pathto",
      min = 4,
      max = 4,
      permission = "citizens.npc.pathto"
   )
   public void pathto(CommandContext args, CommandSender sender, NPC npc) {
      Location loc = npc.getStoredLocation();
      loc.setX(args.getDouble(1));
      loc.setY(args.getDouble(2));
      loc.setZ(args.getDouble(3));
      npc.getNavigator().setTarget(loc);
   }

   @Command(
      aliases = "npc",
      usage = "playerlist (-a,r)",
      desc = "Sets whether the NPC is put in the playerlist",
      modifiers = "playerlist",
      min = 1,
      max = 1,
      flags = "ar",
      permission = "citizens.npc.playerlist"
   )
   @Requirements(selected = true, ownership = true, types = EntityType.PLAYER)
   public void playerlist(CommandContext args, CommandSender sender, NPC npc) {
      boolean remove = !npc.data().get("removefromplayerlist", Settings.Setting.REMOVE_PLAYERS_FROM_PLAYER_LIST.asBoolean());
      if (args.hasFlag('a')) {
         remove = false;
      } else if (args.hasFlag('r')) {
         remove = true;
      }

      npc.data().setPersistent("removefromplayerlist", remove);
      if (npc.isSpawned()) {
         npc.despawn(DespawnReason.PENDING_RESPAWN);
         npc.spawn(npc.getOrAddTrait(CurrentLocation.class).getLocation(), SpawnReason.RESPAWN);
         NMS.addOrRemoveFromPlayerList(npc.getEntity(), remove);
      }

      Messaging.sendTr(sender, remove ? "citizens.commands.npc.playerlist.removed" : "citizens.commands.npc.playerlist.added", npc.getName());
   }

   @Command(
      aliases = "npc",
      usage = "pose (--save [name] (-d)|--assume [name]|--remove [name]|--default [name]) (-a)",
      desc = "Changes/Saves/Lists NPC's head pose(s)",
      flags = "ad",
      modifiers = "pose",
      min = 1,
      max = 2,
      permission = "citizens.npc.pose"
   )
   public void pose(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      Poses trait = npc.getOrAddTrait(Poses.class);
      if (args.hasValueFlag("save")) {
         if (args.getFlag("save").isEmpty()) {
            throw new CommandException("citizens.commands.npc.pose.invalid-name");
         }

         if (args.getSenderLocation() == null) {
            throw new ServerCommandException();
         }

         if (!trait.addPose(args.getFlag("save"), args.getSenderLocation(), args.hasFlag('d'))) {
            throw new CommandException("citizens.commands.npc.pose.already-exists", args.getFlag("save"));
         }

         Messaging.sendTr(sender, "citizens.commands.npc.pose.added");
      } else if (args.hasValueFlag("default")) {
         String pose = args.getFlag("default");
         if (!trait.hasPose(pose)) {
            throw new CommandException("citizens.commands.npc.pose.missing", pose);
         }

         trait.setDefaultPose(pose);
         Messaging.sendTr(sender, "citizens.commands.npc.pose.default-pose-set", pose);
      } else if (args.hasValueFlag("assume")) {
         String pose = args.getFlag("assume");
         if (pose.isEmpty()) {
            throw new CommandException("citizens.commands.npc.pose.invalid-name");
         }

         if (!trait.hasPose(pose)) {
            throw new CommandException("citizens.commands.npc.pose.missing", pose);
         }

         trait.assumePose(pose);
      } else if (args.hasValueFlag("remove")) {
         if (args.getFlag("remove").isEmpty()) {
            throw new CommandException("citizens.commands.npc.pose.invalid-name");
         }

         if (!trait.removePose(args.getFlag("remove"))) {
            throw new CommandException("citizens.commands.npc.pose.missing", args.getFlag("remove"));
         }

         Messaging.sendTr(sender, "citizens.commands.npc.pose.removed");
      } else if (!args.hasFlag('a')) {
         trait.describe(sender, args.getInteger(1, 1));
      }

      if (args.hasFlag('a')) {
         if (args.getSenderLocation() == null) {
            throw new ServerCommandException();
         } else {
            Location location = args.getSenderLocation();
            trait.assumePose(location);
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "power",
      desc = "Toggle a creeper NPC as powered",
      modifiers = "power",
      min = 1,
      max = 1,
      permission = "citizens.npc.power"
   )
   @Requirements(selected = true, ownership = true, types = EntityType.CREEPER)
   public void power(CommandContext args, CommandSender sender, NPC npc) {
      Messaging.sendTr(sender, npc.getOrAddTrait(Powered.class).toggle() ? "citizens.commands.npc.powered.set" : "citizens.commands.npc.powered.stopped");
   }

   @Command(
      aliases = "npc",
      usage = "profession|prof [profession]",
      desc = "Set a NPC's profession",
      modifiers = {"profession", "prof"},
      min = 2,
      max = 2,
      permission = "citizens.npc.profession"
   )
   @Requirements(selected = true, ownership = true)
   public void profession(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      EntityType type = npc.getOrAddTrait(MobType.class).getType();
      if (type != EntityType.VILLAGER && !type.name().equals("ZOMBIE_VILLAGER")) {
         throw new RequirementMissingException(Messaging.tr("citizens.commands.requirements.disallowed-mobtype", type.name().toLowerCase().replace('_', ' ')));
      } else {
         String profession = args.getString(1);
         Profession parsed = Util.matchEnum(Profession.values(), profession.toUpperCase());
         if (parsed == null) {
            throw new CommandException("citizens.commands.npc.profession.invalid-profession", args.getString(1), Joiner.on(',').join(Profession.values()));
         } else {
            npc.getOrAddTrait(VillagerProfession.class).setProfession(parsed);
            Messaging.sendTr(sender, "citizens.commands.npc.profession.set", npc.getName(), profession);
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "rabbittype [type]",
      desc = "Set the Type of a Rabbit NPC",
      modifiers = {"rabbittype", "rbtype"},
      min = 2,
      permission = "citizens.npc.rabbittype"
   )
   @Requirements(selected = true, ownership = true, types = EntityType.RABBIT)
   public void rabbitType(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      org.bukkit.entity.Rabbit.Type type;
      try {
         type = org.bukkit.entity.Rabbit.Type.valueOf(args.getString(1).toUpperCase());
      } catch (IllegalArgumentException var6) {
         throw new CommandException("citizens.commands.npc.rabbittype.invalid-type", Joiner.on(',').join(org.bukkit.entity.Rabbit.Type.values()));
      }

      npc.getOrAddTrait(RabbitType.class).setType(type);
      Messaging.sendTr(sender, "citizens.commands.npc.rabbittype.type-set", npc.getName(), type.name());
   }

   @Command(
      aliases = "npc",
      usage = "remove|rem (all|id|name| --owner [owner] | --eid [entity uuid])",
      desc = "Remove a NPC",
      modifiers = {"remove", "rem"},
      min = 1,
      max = 2
   )
   @Requirements
   public void remove(CommandContext args, final CommandSender sender, NPC npc) throws CommandException {
      if (args.hasValueFlag("owner")) {
         String owner = args.getFlag("owner");

         for (NPC o : Lists.newArrayList(CitizensAPI.getNPCRegistry())) {
            if (o.getOrAddTrait(Owner.class).isOwnedBy(owner)) {
               o.destroy(sender);
            }
         }

         Messaging.sendTr(sender, "citizens.commands.npc.remove.npcs-removed");
      } else if (args.argsLength() == 2) {
         if (args.getString(1).equalsIgnoreCase("all")) {
            if (!sender.hasPermission("citizens.admin.remove.all") && !sender.hasPermission("citizens.admin")) {
               throw new NoPermissionsException();
            } else {
               CitizensAPI.getNPCRegistry().deregisterAll();
               Messaging.sendTr(sender, "citizens.commands.npc.remove.removed-all");
            }
         } else {
            NPCCommandSelector.Callback callback = new NPCCommandSelector.Callback() {
               @Override
               public void run(NPC npc) throws CommandException {
                  if (npc == null) {
                     throw new CommandException("citizens.commands.requirements.must-have-selected");
                  } else if (!(sender instanceof ConsoleCommandSender) && !npc.getOrAddTrait(Owner.class).isOwnedBy(sender)) {
                     throw new CommandException("citizens.commands.requirements.must-be-owner");
                  } else if (!sender.hasPermission("citizens.npc.remove") && !sender.hasPermission("citizens.admin")) {
                     throw new NoPermissionsException();
                  } else {
                     npc.destroy(sender);
                     Messaging.sendTr(sender, "citizens.commands.npc.remove.removed", npc.getName());
                  }
               }
            };
            NPCCommandSelector.startWithCallback(callback, CitizensAPI.getNPCRegistry(), sender, args, args.getString(1));
         }
      } else if (npc == null) {
         throw new CommandException("citizens.commands.requirements.must-have-selected");
      } else if (!(sender instanceof ConsoleCommandSender) && !npc.getOrAddTrait(Owner.class).isOwnedBy(sender)) {
         throw new CommandException("citizens.commands.requirements.must-be-owner");
      } else if (!sender.hasPermission("citizens.npc.remove") && !sender.hasPermission("citizens.admin")) {
         throw new NoPermissionsException();
      } else {
         npc.destroy(sender);
         Messaging.sendTr(sender, "citizens.commands.npc.remove.removed", npc.getName());
      }
   }

   @Command(aliases = "npc", usage = "rename [name]", desc = "Rename a NPC", modifiers = "rename", min = 2, permission = "citizens.npc.rename")
   public void rename(CommandContext args, CommandSender sender, NPC npc) {
      String oldName = npc.getName();
      String newName = Colorizer.parseColors(args.getJoinedStrings(1));
      int nameLength = SpigotUtil.getMaxNameLength(npc.getOrAddTrait(MobType.class).getType());
      if (newName.length() > nameLength) {
         Messaging.sendErrorTr(sender, "citizens.commands.npc.create.npc-name-too-long", nameLength);
         newName = newName.substring(0, nameLength);
      }

      npc.setName(newName);
      Messaging.sendTr(sender, "citizens.commands.npc.rename.renamed", oldName, newName);
   }

   @Command(
      aliases = "npc",
      usage = "respawn [delay in ticks]",
      desc = "Sets an NPC's respawn delay in ticks",
      modifiers = "respawn",
      min = 1,
      max = 2,
      permission = "citizens.npc.respawn"
   )
   public void respawn(CommandContext args, CommandSender sender, NPC npc) {
      if (args.argsLength() > 1) {
         int delay = args.getInteger(1);
         npc.data().setPersistent("respawn-delay", delay);
         Messaging.sendTr(sender, "citizens.commands.npc.respawn.delay-set", delay);
      } else {
         Messaging.sendTr(sender, "citizens.commands.npc.respawn.describe", npc.data().get("respawn-delay", -1));
      }
   }

   @Command(
      aliases = "npc",
      usage = "scoreboard --addtag [tags] --removetag [tags]",
      desc = "Controls an NPC's scoreboard",
      modifiers = "scoreboard",
      min = 1,
      max = 1,
      permission = "citizens.npc.scoreboard"
   )
   public void scoreboard(CommandContext args, CommandSender sender, NPC npc) {
      ScoreboardTrait trait = npc.getOrAddTrait(ScoreboardTrait.class);
      String output = "";
      if (args.hasValueFlag("addtag")) {
         for (String tag : args.getFlag("addtag").split(",")) {
            trait.addTag(tag);
         }

         output = output + " " + Messaging.tr("citizens.commands.npc.scoreboard.added-tags", args.getFlag("addtag"));
      }

      if (args.hasValueFlag("removetag")) {
         for (String tag : args.getFlag("removetag").split(",")) {
            trait.removeTag(tag);
         }

         output = output + " " + Messaging.tr("citizens.commands.npc.scoreboard.removed-tags", args.getFlag("removetag"));
      }

      if (!output.isEmpty()) {
         Messaging.send(sender, output.trim());
      }
   }

   @Command(
      aliases = "npc",
      usage = "script --add [files] --remove [files]",
      desc = "Controls an NPC's scripts",
      modifiers = "script",
      min = 1,
      max = 1,
      permission = "citizens.npc.script"
   )
   public void script(CommandContext args, CommandSender sender, NPC npc) {
      ScriptTrait trait = npc.getOrAddTrait(ScriptTrait.class);
      if (args.hasValueFlag("add")) {
         List<String> files = new ArrayList<>();

         for (String file : args.getFlag("add").split(",")) {
            if (!trait.validateFile(file)) {
               Messaging.sendErrorTr(sender, "citizens.commands.npc.script.invalid-file", file);
               return;
            }

            files.add(file);
         }

         trait.addScripts(files);
      }

      if (args.hasValueFlag("remove")) {
         trait.removeScripts(Arrays.asList(args.getFlag("remove").split(",")));
      }

      Messaging.sendTr(sender, "citizens.commands.npc.script.current-scripts", npc.getName(), Joiner.on("]],[[ ").join(trait.getScripts()));
   }

   @Command(
      aliases = "npc",
      usage = "select|sel [id|name] (--r range) (--registry [name])",
      desc = "Select a NPC with the given ID or name",
      modifiers = {"select", "sel"},
      min = 1,
      max = 2,
      permission = "citizens.npc.select"
   )
   @Requirements
   public void select(CommandContext args, final CommandSender sender, final NPC npc) throws CommandException {
      NPCCommandSelector.Callback callback = new NPCCommandSelector.Callback() {
         @Override
         public void run(NPC toSelect) throws CommandException {
            if (toSelect == null) {
               throw new CommandException("citizens.notifications.npc-not-found");
            } else if (npc != null && toSelect.getId() == npc.getId()) {
               throw new CommandException("citizens.commands.npc.select.already-selected");
            } else {
               NPCCommands.this.selector.select(sender, toSelect);
               Messaging.sendWithNPC(sender, Settings.Setting.SELECTION_MESSAGE.asString(), toSelect);
            }
         }
      };
      NPCRegistry registry = args.hasValueFlag("registry") ? CitizensAPI.getNamedNPCRegistry(args.getFlag("registry")) : CitizensAPI.getNPCRegistry();
      if (args.argsLength() <= 1) {
         if (!(sender instanceof Player)) {
            throw new ServerCommandException();
         }

         double range = Math.abs(args.getFlagDouble("r", 10.0));
         Entity player = (Player)sender;
         final Location location = args.getSenderLocation();
         List<Entity> search = player.getNearbyEntities(range, range, range);
         Collections.sort(search, new Comparator<Entity>() {
            public int compare(Entity o1, Entity o2) {
               double d = o1.getLocation().distanceSquared(location) - o2.getLocation().distanceSquared(location);
               return d > 0.0 ? 1 : (d < 0.0 ? -1 : 0);
            }
         });

         for (Entity possibleNPC : search) {
            NPC test = registry.getNPC(possibleNPC);
            if (test != null) {
               if (test.hasTrait(ClickRedirectTrait.class)) {
                  test = test.getTraitNullable(ClickRedirectTrait.class).getRedirectNPC();
               }

               callback.run(test);
               break;
            }
         }
      } else {
         NPCCommandSelector.startWithCallback(callback, registry, sender, args, args.getString(1));
      }
   }

   @Command(
      aliases = "npc",
      usage = "sheep (--color [color]) (--sheared [sheared])",
      desc = "Sets sheep modifiers",
      modifiers = "sheep",
      min = 1,
      max = 1,
      permission = "citizens.npc.sheep"
   )
   @Requirements(selected = true, ownership = true, types = EntityType.SHEEP)
   public void sheep(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      SheepTrait trait = npc.getOrAddTrait(SheepTrait.class);
      boolean hasArg = false;
      if (args.hasValueFlag("sheared")) {
         trait.setSheared(Boolean.valueOf(args.getFlag("sheared")));
         hasArg = true;
      }

      if (args.hasValueFlag("color")) {
         DyeColor color = Util.matchEnum(DyeColor.values(), args.getFlag("color"));
         if (color != null) {
            trait.setColor(color);
            Messaging.sendTr(sender, "citizens.commands.npc.sheep.color-set", color.toString().toLowerCase());
         } else {
            Messaging.sendErrorTr(sender, "citizens.commands.npc.sheep.invalid-color", Util.listValuesPretty(DyeColor.values()));
         }

         hasArg = true;
      }

      if (!hasArg) {
         throw new CommandException();
      }
   }

   @Command(
      aliases = "npc",
      usage = "skin (-c -l(atest)) [name] (or --url [url] or -t [uuid/name] [data] [signature])",
      desc = "Sets an NPC's skin name. Use -l to set the skin to always update to the latest",
      modifiers = "skin",
      min = 1,
      max = 4,
      flags = "ctl",
      permission = "citizens.npc.skin"
   )
   @Requirements(types = EntityType.PLAYER, selected = true, ownership = true)
   public void skin(CommandContext args, final CommandSender sender, final NPC npc) throws CommandException {
      String skinName = npc.getName();
      final SkinTrait trait = npc.getOrAddTrait(SkinTrait.class);
      if (args.hasFlag('c')) {
         trait.clearTexture();
      } else {
         if (args.hasValueFlag("url")) {
            final String url = args.getFlag("url");
            Bukkit.getScheduler().runTaskAsynchronously(CitizensAPI.getPlugin(), new Runnable() {
               @Override
               public void run() {
                  DataOutputStream out = null;
                  BufferedReader reader = null;

                  try {
                     URL target = new URL("https://api.mineskin.org/generate/url");
                     HttpURLConnection con = (HttpURLConnection)target.openConnection();
                     con.setRequestMethod("POST");
                     con.setDoOutput(true);
                     con.setConnectTimeout(1000);
                     con.setReadTimeout(30000);
                     out = new DataOutputStream(con.getOutputStream());
                     out.writeBytes("url=" + URLEncoder.encode(url, "UTF-8"));
                     out.close();
                     reader = new BufferedReader(new InputStreamReader(con.getInputStream()));
                     JSONObject output = (JSONObject)new JSONParser().parse(reader);
                     JSONObject data = (JSONObject)output.get("data");
                     final String uuid = (String)data.get("uuid");
                     JSONObject texture = (JSONObject)data.get("texture");
                     final String textureEncoded = (String)texture.get("value");
                     final String signature = (String)texture.get("signature");
                     con.disconnect();
                     Bukkit.getScheduler().runTask(CitizensAPI.getPlugin(), new Runnable() {
                        @Override
                        public void run() {
                           try {
                              trait.setSkinPersistent(uuid, signature, textureEncoded);
                              Messaging.sendTr(sender, "citizens.commands.npc.skin.skin-url-set", npc.getName(), url);
                           } catch (IllegalArgumentException var2) {
                              Messaging.sendErrorTr(sender, "citizens.commands.npc.skin.error-setting-url", url);
                           }
                        }
                     });
                  } catch (Throwable var23) {
                     if (Messaging.isDebugging()) {
                        var23.printStackTrace();
                     }

                     Bukkit.getScheduler().runTask(CitizensAPI.getPlugin(), new Runnable() {
                        @Override
                        public void run() {
                           Messaging.sendErrorTr(sender, "citizens.commands.npc.skin.error-setting-url", url);
                        }
                     });
                  } finally {
                     if (out != null) {
                        try {
                           out.close();
                        } catch (IOException var22) {
                        }
                     }

                     if (reader != null) {
                        try {
                           reader.close();
                        } catch (IOException var21) {
                        }
                     }
                  }
               }
            });
            return;
         }

         if (args.hasFlag('t')) {
            if (args.argsLength() != 4) {
               throw new CommandException("citizens.commands.npc.skin.missing-skin");
            }

            trait.setSkinPersistent(args.getString(1), args.getString(3), args.getString(2));
            Messaging.sendTr(sender, "citizens.commands.npc.skin.set", npc.getName(), args.getString(1));
            return;
         }

         if (args.argsLength() != 2) {
            throw new CommandException("citizens.commands.npc.skin.missing-skin");
         }

         if (args.hasFlag('l')) {
            trait.setShouldUpdateSkins(true);
         }

         skinName = args.getString(1);
      }

      Messaging.sendTr(sender, "citizens.commands.npc.skin.set", npc.getName(), skinName);
      trait.setSkinName(skinName, true);
   }

   @Command(
      aliases = "npc",
      usage = "skinlayers (--cape [true|false]) (--hat [true|false]) (--jacket [true|false]) (--sleeves [true|false]) (--pants [true|false])",
      desc = "Sets an NPC's skin layers visibility.",
      modifiers = "skinlayers",
      min = 1,
      max = 5,
      permission = "citizens.npc.skinlayers"
   )
   @Requirements(types = EntityType.PLAYER, selected = true, ownership = true)
   public void skinLayers(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      SkinLayers trait = npc.getOrAddTrait(SkinLayers.class);
      if (args.hasValueFlag("cape")) {
         trait.setVisible(SkinLayers.Layer.CAPE, Boolean.valueOf(args.getFlag("cape")));
      }

      if (args.hasValueFlag("hat")) {
         trait.setVisible(SkinLayers.Layer.HAT, Boolean.valueOf(args.getFlag("hat")));
      }

      if (args.hasValueFlag("jacket")) {
         trait.setVisible(SkinLayers.Layer.JACKET, Boolean.valueOf(args.getFlag("jacket")));
      }

      if (args.hasValueFlag("sleeves")) {
         boolean hasSleeves = Boolean.valueOf(args.getFlag("sleeves"));
         trait.setVisible(SkinLayers.Layer.LEFT_SLEEVE, hasSleeves);
         trait.setVisible(SkinLayers.Layer.RIGHT_SLEEVE, hasSleeves);
      }

      if (args.hasValueFlag("pants")) {
         boolean hasPants = Boolean.valueOf(args.getFlag("pants"));
         trait.setVisible(SkinLayers.Layer.LEFT_PANTS, hasPants);
         trait.setVisible(SkinLayers.Layer.RIGHT_PANTS, hasPants);
      }

      Messaging.sendTr(
         sender,
         "citizens.commands.npc.skin.layers-set",
         npc.getName(),
         trait.isVisible(SkinLayers.Layer.CAPE),
         trait.isVisible(SkinLayers.Layer.HAT),
         trait.isVisible(SkinLayers.Layer.JACKET),
         trait.isVisible(SkinLayers.Layer.LEFT_SLEEVE) || trait.isVisible(SkinLayers.Layer.RIGHT_SLEEVE),
         trait.isVisible(SkinLayers.Layer.LEFT_PANTS) || trait.isVisible(SkinLayers.Layer.RIGHT_PANTS)
      );
   }

   @Command(aliases = "npc", usage = "size [size]", desc = "Sets the NPC's size", modifiers = "size", min = 1, max = 2, permission = "citizens.npc.size")
   @Requirements(selected = true, ownership = true, types = {EntityType.MAGMA_CUBE, EntityType.SLIME})
   public void slimeSize(CommandContext args, CommandSender sender, NPC npc) {
      SlimeSize trait = npc.getOrAddTrait(SlimeSize.class);
      if (args.argsLength() <= 1) {
         trait.describe(sender);
      } else {
         int size = Math.max(-2, args.getInteger(1));
         trait.setSize(size);
         Messaging.sendTr(sender, "citizens.commands.npc.size.set", npc.getName(), size);
      }
   }

   @Command(
      aliases = "npc",
      usage = "sound (--death [death sound|d]) (--ambient [ambient sound|d]) (--hurt [hurt sound|d]) (-n(one)/-s(ilent)) (-d(efault))",
      desc = "Sets an NPC's played sounds",
      modifiers = "sound",
      flags = "dns",
      min = 1,
      max = 1,
      permission = "citizens.npc.sound"
   )
   @Requirements(selected = true, ownership = true, livingEntity = true, excludedTypes = EntityType.PLAYER)
   public void sound(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      String ambientSound = npc.data().get("ambient-sound");
      String deathSound = npc.data().get("death-sound");
      String hurtSound = npc.data().get("hurt-sound");
      if (args.getValueFlags().size() == 0 && args.getFlags().size() == 0) {
         Messaging.sendTr(sender, "citizens.commands.npc.sound.info", npc.getName(), ambientSound, hurtSound, deathSound);
      } else {
         if (args.hasFlag('n')) {
            hurtSound = "";
            deathSound = "";
            ambientSound = "";
            npc.data().setPersistent("silent-sounds", true);
         }

         if (args.hasFlag('s')) {
            npc.data().setPersistent("silent-sounds", !npc.data().get("silent-sounds", false));
         }

         if (args.hasFlag('d')) {
            hurtSound = null;
            deathSound = null;
            ambientSound = null;
            npc.data().setPersistent("silent-sounds", false);
         } else {
            if (args.hasValueFlag("death")) {
               deathSound = args.getFlag("death").equals("d") ? null : NMS.getSound(args.getFlag("death"));
            }

            if (args.hasValueFlag("ambient")) {
               ambientSound = args.getFlag("ambient").equals("d") ? null : NMS.getSound(args.getFlag("ambient"));
            }

            if (args.hasValueFlag("hurt")) {
               hurtSound = args.getFlag("hurt").equals("d") ? null : NMS.getSound(args.getFlag("hurt"));
            }
         }

         if (deathSound == null) {
            npc.data().remove("death-sound");
         } else {
            npc.data().setPersistent("death-sound", deathSound);
         }

         if (hurtSound == null) {
            npc.data().remove("hurt-sound");
         } else {
            npc.data().setPersistent("hurt-sound", hurtSound);
         }

         if (ambientSound == null) {
            npc.data().remove("ambient-sound");
         } else {
            npc.data().setPersistent("ambient-sound", ambientSound);
         }

         if (ambientSound != null && ambientSound.isEmpty()) {
            ambientSound = "none";
         }

         if (hurtSound != null && hurtSound.isEmpty()) {
            hurtSound = "none";
         }

         if (deathSound != null && deathSound.isEmpty()) {
            deathSound = "none";
         }

          if ((ambientSound != null && !ambientSound.isEmpty() && !"none".equals(ambientSound))
                  || (deathSound != null && !deathSound.isEmpty() && !"none".equals(deathSound))
                  || (hurtSound != null && !hurtSound.isEmpty() && !"none".equals(hurtSound))) {
              npc.data().setPersistent("silent-sounds", false);
          }

         Messaging.sendTr(sender, "citizens.commands.npc.sound.set", npc.getName(), ambientSound, hurtSound, deathSound);
      }
   }

   @Command(
      aliases = "npc",
      usage = "spawn (id|name) -l(oad chunks)",
      desc = "Spawn an existing NPC",
      modifiers = "spawn",
      min = 1,
      max = 2,
      flags = "l",
      permission = "citizens.npc.spawn"
   )
   @Requirements(ownership = true)
   public void spawn(final CommandContext args, final CommandSender sender, NPC npc) throws CommandException {
      NPCCommandSelector.Callback callback = new NPCCommandSelector.Callback() {
         @Override
         public void run(NPC respawn) throws CommandException {
            if (respawn == null) {
               if (args.argsLength() > 1) {
                  throw new CommandException("citizens.commands.npc.spawn.missing-npc-id", args.getString(1));
               } else {
                  throw new CommandException("citizens.commands.requirements.must-have-selected");
               }
            } else if (respawn.isSpawned()) {
               throw new CommandException("citizens.commands.npc.spawn.already-spawned", respawn.getName());
            } else {
               Location location = respawn.getOrAddTrait(CurrentLocation.class).getLocation();
               if (location == null || args.hasValueFlag("location")) {
                  if (args.getSenderLocation() == null) {
                     throw new CommandException("citizens.commands.npc.spawn.no-location");
                  }

                  location = args.getSenderLocation();
               }

               if (args.hasFlag('l') && !Util.isLoaded(location)) {
                  location.getChunk().load();
               }

               if (respawn.spawn(location, SpawnReason.COMMAND)) {
                  NPCCommands.this.selector.select(sender, respawn);
                  Messaging.sendTr(sender, "citizens.commands.npc.spawn.spawned", respawn.getName());
               }
            }
         }
      };
      if (args.argsLength() > 1) {
         NPCCommandSelector.startWithCallback(callback, CitizensAPI.getNPCRegistry(), sender, args, args.getString(1));
      } else {
         callback.run(npc);
      }
   }

   @Command(
      aliases = "npc",
      usage = "speak message to speak --target npcid|player_name --type vocal_type",
      desc = "Uses the NPCs SpeechController to talk",
      modifiers = "speak",
      min = 2,
      permission = "citizens.npc.speak"
   )
   public void speak(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      String type = npc.getOrAddTrait(Speech.class).getDefaultVocalChord();
      String message = Colorizer.parseColors(args.getJoinedStrings(1));
      if (message.length() <= 0) {
         Messaging.send(sender, "Default Vocal Chord for " + npc.getName() + ": " + npc.getOrAddTrait(Speech.class).getDefaultVocalChord());
      } else {
         SpeechContext context = new SpeechContext(message);
         if (args.hasValueFlag("target")) {
            if (args.getFlag("target").matches("\\d+")) {
               NPC target = CitizensAPI.getNPCRegistry().getById(Integer.valueOf(args.getFlag("target")));
               if (target != null) {
                  context.addRecipient(target.getEntity());
               }
            } else {
               Player player = Bukkit.getPlayerExact(args.getFlag("target"));
               if (player != null) {
                  context.addRecipient(player);
               }
            }
         }

         if (args.hasValueFlag("type") && CitizensAPI.getSpeechFactory().isRegistered(args.getFlag("type"))) {
            type = args.getFlag("type");
         }

         npc.getDefaultSpeechController().speak(context, type);
      }
   }

   @Command(
      aliases = "npc",
      usage = "speed [speed]",
      desc = "Sets the movement speed of an NPC as a percentage",
      modifiers = "speed",
      min = 2,
      max = 2,
      permission = "citizens.npc.speed"
   )
   public void speed(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      float newSpeed = (float)Math.abs(args.getDouble(1));
      if (newSpeed >= Settings.Setting.MAX_SPEED.asDouble()) {
         throw new CommandException("citizens.commands.npc.speed.modifier-above-limit");
      } else {
         npc.getNavigator().getDefaultParameters().speedModifier(newSpeed);
         Messaging.sendTr(sender, "citizens.commands.npc.speed.set", newSpeed);
      }
   }

   @Command(
      aliases = "npc",
      usage = "swim (--set [true|false])",
      desc = "Sets an NPC to swim or not",
      modifiers = "swim",
      min = 1,
      max = 1,
      permission = "citizens.npc.swim"
   )
   public void swim(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      boolean swim = args.hasValueFlag("set") ? Boolean.parseBoolean(args.getFlag("set")) : !npc.data().get("swim", true);
      npc.data().setPersistent("swim", swim);
      Messaging.sendTr(sender, swim ? "citizens.commands.npc.swim.set" : "citizens.commands.npc.swim.unset", npc.getName());
   }

   @Command(
      aliases = "npc",
      usage = "targetable",
      desc = "Toggles an NPC's targetability",
      modifiers = "targetable",
      min = 1,
      max = 1,
      permission = "citizens.npc.targetable"
   )
   public void targetable(CommandContext args, CommandSender sender, NPC npc) {
      boolean targetable = !npc.data().get("protected-target", npc.data().get("protected", true));
      if (args.hasFlag('t')) {
         npc.data().set("protected-target", targetable);
      } else {
         npc.data().setPersistent("protected-target", targetable);
      }

      Messaging.sendTr(sender, targetable ? "citizens.commands.npc.targetable.set" : "citizens.commands.npc.targetable.unset", npc.getName());
   }

   @Command(aliases = "npc", usage = "tp", desc = "Teleport to a NPC", modifiers = {"tp", "teleport"}, min = 1, max = 1, permission = "citizens.npc.tp")
   public void tp(CommandContext args, Player player, NPC npc) {
      Location to = npc.getOrAddTrait(CurrentLocation.class).getLocation();
      if (to == null) {
         Messaging.sendError(player, "citizens.commands.npc.tp.location-not-found");
      } else {
         player.teleport(to, TeleportCause.COMMAND);
         Messaging.sendTr(player, "citizens.commands.npc.tp.teleported", npc.getName());
      }
   }

   @Command(
      aliases = "npc",
      usage = "tphere (cursor) (-c(enter))",
      desc = "Teleport a NPC to your location",
      flags = "c",
      modifiers = {"tphere", "tph", "move"},
      min = 1,
      max = 2,
      permission = "citizens.npc.tphere"
   )
   public void tphere(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      Location to = args.getSenderLocation();
      if (to == null) {
         throw new ServerCommandException();
      } else {
         if (args.argsLength() > 1 && args.getString(1).equalsIgnoreCase("cursor")) {
            if (!(sender instanceof Player)) {
               throw new ServerCommandException();
            }

            Block target = ((Player)sender).getTargetBlock((HashSet<Byte>) null, 64);
            if (target == null) {
               throw new CommandException("citizens.commands.npc.tphere.missing-cursor-block");
            }

            to = target.getRelative(BlockFace.UP).getLocation();
         }

         if (!sender.hasPermission("citizens.npc.tphere.multiworld") && npc.getStoredLocation().getWorld() != args.getSenderLocation().getWorld()) {
            throw new CommandException("citizens.commands.npc.tphere.multiworld-not-allowed");
         } else {
            if (args.hasFlag('c')) {
               to = to.getBlock().getLocation();
               to.setX(to.getX() + 0.5);
               to.setZ(to.getZ() + 0.5);
            }

            if (!npc.isSpawned()) {
               npc.spawn(to, SpawnReason.COMMAND);
            } else {
               npc.teleport(to, TeleportCause.COMMAND);
            }

            Messaging.sendTr(sender, "citizens.commands.npc.tphere.teleported", npc.getName(), Util.prettyPrintLocation(args.getSenderLocation()));
         }
      }
   }

   @Command(
      aliases = "npc",
      usage = "tpto [player name|npc id] [player name|npc id]",
      desc = "Teleport an NPC or player to another NPC or player",
      modifiers = "tpto",
      min = 2,
      max = 3,
      permission = "citizens.npc.tpto"
   )
   @Requirements
   public void tpto(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      Entity from = null;
      Entity to = null;
      boolean firstWasPlayer = false;
      if (npc != null) {
         from = npc.getEntity();
      }

      try {
         int id = args.getInteger(1);
         NPC fromNPC = CitizensAPI.getNPCRegistry().getById(id);
         if (fromNPC != null) {
            if (args.argsLength() == 2) {
               to = fromNPC.getEntity();
            } else {
               from = fromNPC.getEntity();
            }
         }
      } catch (NumberFormatException var10) {
         if (args.argsLength() == 2) {
            to = Bukkit.getPlayerExact(args.getString(1));
         } else {
            from = Bukkit.getPlayerExact(args.getString(1));
         }

         firstWasPlayer = true;
      }

      if (args.argsLength() == 3) {
         try {
            int id = args.getInteger(2);
            NPC toNPC = CitizensAPI.getNPCRegistry().getById(id);
            if (toNPC != null) {
               to = toNPC.getEntity();
            }
         } catch (NumberFormatException var9) {
            if (!firstWasPlayer) {
               to = Bukkit.getPlayerExact(args.getString(2));
            }
         }
      }

      if (from == null) {
         throw new CommandException("citizens.commands.npc.tpto.from-not-found");
      } else if (to == null) {
         throw new CommandException("citizens.commands.npc.tpto.to-not-found");
      } else {
         from.teleport(to);
         Messaging.sendTr(sender, "citizens.commands.npc.tpto.success");
      }
   }

   @Command(aliases = "npc", usage = "type [type]", desc = "Sets an NPC's entity type", modifiers = "type", min = 2, max = 2, permission = "citizens.npc.type")
   public void type(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      EntityType type = Util.matchEntityType(args.getString(1));
      if (type == null) {
         throw new CommandException("citizens.commands.npc.type.invalid", args.getString(1));
      } else {
         npc.setBukkitEntityType(type);
         Messaging.sendTr(sender, "citizens.commands.npc.type.set", npc.getName(), args.getString(1));
      }
   }

   @Command(
      aliases = "npc",
      usage = "vulnerable (-t)",
      desc = "Toggles an NPC's vulnerability",
      modifiers = "vulnerable",
      min = 1,
      max = 1,
      flags = "t",
      permission = "citizens.npc.vulnerable"
   )
   public void vulnerable(CommandContext args, CommandSender sender, NPC npc) {
      boolean vulnerable = !npc.data().get("protected", true);
      if (args.hasFlag('t')) {
         npc.data().set("protected", vulnerable);
      } else {
         npc.data().setPersistent("protected", vulnerable);
      }

      String key = vulnerable ? "citizens.commands.npc.vulnerable.stopped" : "citizens.commands.npc.vulnerable.set";
      Messaging.sendTr(sender, key, npc.getName());
   }

   @Command(
      aliases = "npc",
      usage = "wither (--charged [charged])",
      desc = "Sets wither modifiers",
      modifiers = "wither",
      min = 1,
      requiresFlags = true,
      max = 1,
      permission = "citizens.npc.wither"
   )
   @Requirements(selected = true, ownership = true, types = EntityType.WITHER)
   public void wither(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      WitherTrait trait = npc.getOrAddTrait(WitherTrait.class);
      if (args.hasValueFlag("charged")) {
         trait.setCharged(Boolean.valueOf(args.getFlag("charged")));
      }
   }

   @Command(
      aliases = "npc",
      usage = "wolf (-s(itting) a(ngry) t(amed) i(nfo)) --collar [hex rgb color|name]",
      desc = "Sets wolf modifiers",
      modifiers = "wolf",
      min = 1,
      max = 1,
      requiresFlags = true,
      flags = "sati",
      permission = "citizens.npc.wolf"
   )
   @Requirements(selected = true, ownership = true, types = EntityType.WOLF)
   public void wolf(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      WolfModifiers trait = npc.getOrAddTrait(WolfModifiers.class);
      if (args.hasFlag('a')) {
         trait.setAngry(!trait.isAngry());
      }

      if (args.hasFlag('s')) {
         trait.setSitting(!trait.isSitting());
      }

      if (args.hasFlag('t')) {
         trait.setTamed(!trait.isTamed());
      }

      if (args.hasValueFlag("collar")) {
         String unparsed = args.getFlag("collar");
         DyeColor color = null;

         try {
            color = DyeColor.valueOf(unparsed.toUpperCase().replace(' ', '_'));
         } catch (IllegalArgumentException var10) {
            try {
               int rgb = Integer.parseInt(unparsed.replace("#", ""), 16);
               color = DyeColor.getByColor(org.bukkit.Color.fromRGB(rgb));
            } catch (NumberFormatException var9) {
               throw new CommandException("citizens.commands.npc.wolf.unknown-collar-color", unparsed);
            }
         }

         if (color == null) {
            throw new CommandException("citizens.commands.npc.wolf.collar-color-unsupported", unparsed);
         }

         trait.setCollarColor(color);
      }

      Messaging.sendTr(
         sender, "citizens.commands.wolf.traits-updated", npc.getName(), trait.isAngry(), trait.isSitting(), trait.isTamed(), trait.getCollarColor().name()
      );
   }
}
