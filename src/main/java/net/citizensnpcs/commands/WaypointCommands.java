package net.citizensnpcs.commands;

import java.util.List;
import net.citizensnpcs.Citizens;
import net.citizensnpcs.api.command.Command;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.command.Requirements;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.editor.Editor;
import net.citizensnpcs.trait.waypoint.LinearWaypointProvider;
import net.citizensnpcs.trait.waypoint.Waypoint;
import net.citizensnpcs.trait.waypoint.WaypointProvider;
import net.citizensnpcs.trait.waypoint.Waypoints;
import net.citizensnpcs.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@Requirements(ownership = true, selected = true)
public class WaypointCommands {
   public WaypointCommands(Citizens plugin) {
   }

   @Command(
      aliases = {"waypoints", "waypoint", "wp"},
      usage = "add [x] [y] [z] (world) (--index idx)",
      desc = "Adds a waypoint at a point",
      modifiers = "add",
      min = 4,
      max = 5,
      permission = "citizens.waypoints.add"
   )
   public void add(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      WaypointProvider provider = npc.getOrAddTrait(Waypoints.class).getCurrentProvider();
      if (!(provider instanceof LinearWaypointProvider)) {
         throw new CommandException();
      } else {
         List<Waypoint> waypoints = (List<Waypoint>)((LinearWaypointProvider)provider).waypoints();
         World world = args.argsLength() > 4 ? Bukkit.getWorld(args.getString(4)) : npc.getStoredLocation().getWorld();
         if (world == null) {
            throw new CommandException("citizens.commands.errors.missing-world");
         } else {
            Location loc = new Location(world, args.getInteger(1), args.getInteger(2), args.getInteger(3));
            int index = args.getFlagInteger("index", waypoints.size());
            waypoints.add(index, new Waypoint(loc));
            Messaging.sendTr(sender, "citizens.commands.waypoints.add.waypoint-added", Util.prettyPrintLocation(loc), index);
         }
      }
   }

   @Command(
      aliases = {"waypoints", "waypoint", "wp"},
      usage = "disableteleport",
      desc = "Disables teleportation when stuck (temporary command)",
      modifiers = "disableteleport",
      min = 1,
      max = 1,
      permission = "citizens.waypoints.disableteleport"
   )
   public void disableTeleporting(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      npc.getNavigator().getDefaultParameters().stuckAction(null);
      npc.data().setPersistent("disable-default-stuck-action", true);
      Messaging.sendTr(sender, "citizens.commands.waypoints.disableteleporting.disabled");
   }

   @Command(
      aliases = {"waypoints", "waypoint", "wp"},
      usage = "opendoors",
      desc = "Enables opening doors when pathfinding (temporary command)",
      modifiers = "opendoors",
      min = 1,
      max = 1,
      permission = "citizens.waypoints.opendoors"
   )
   public void openDoors(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      boolean opensDoors = !npc.data().get("pathfinder-open-doors", false);
      npc.data().setPersistent("pathfinder-open-doors", opensDoors);
      Messaging.sendTr(sender, opensDoors ? "citizens.commands.waypoints.opendoors.enabled" : "citizens.commands.waypoints.opendoors.disabled", npc.getName());
   }

   @Command(
      aliases = {"waypoints", "waypoint", "wp"},
      usage = "provider [provider name] (-d)",
      desc = "Sets the current waypoint provider",
      modifiers = "provider",
      min = 1,
      max = 2,
      flags = "d",
      permission = "citizens.waypoints.provider"
   )
   public void provider(CommandContext args, CommandSender sender, NPC npc) throws CommandException {
      Waypoints waypoints = npc.getOrAddTrait(Waypoints.class);
      if (args.argsLength() == 1) {
         if (args.hasFlag('d')) {
            waypoints.describeProviders(sender);
         } else {
            Messaging.sendTr(sender, "citizens.waypoints.current-provider", waypoints.getCurrentProviderName());
         }
      } else {
         if (sender instanceof Player && Editor.hasEditor((Player)sender)) {
            Editor.leave((Player)sender);
         }

         boolean success = waypoints.setWaypointProvider(args.getString(1));
         if (!success) {
            throw new CommandException("Provider not found.");
         } else {
            Messaging.sendTr(sender, "citizens.waypoints.set-provider", args.getString(1));
         }
      }
   }
}
