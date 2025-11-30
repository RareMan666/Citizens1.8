package net.citizensnpcs.trait;

import com.google.common.collect.Maps;
import java.util.Map;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.event.SpawnReason;
import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.api.util.Paginator;
import net.citizensnpcs.util.Pose;
import net.citizensnpcs.util.Util;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;

@TraitName("poses")
public class Poses extends Trait {
   @Persist
   private String defaultPose;
   private final Map<String, Pose> poses = Maps.newHashMap();

   public Poses() {
      super("poses");
   }

   public boolean addPose(String name, Location location) {
      return this.addPose(name, location, false);
   }

   public boolean addPose(String name, Location location, boolean isDefault) {
      name = name.toLowerCase();
      Pose newPose = new Pose(name, location.getPitch(), location.getYaw());
      if (!this.poses.containsValue(newPose) && !this.poses.containsKey(name)) {
         this.poses.put(name, newPose);
         if (isDefault) {
            this.defaultPose = name;
         }

         return true;
      } else {
         return false;
      }
   }

   private void assumePose(float yaw, float pitch) {
      if (!this.npc.isSpawned()) {
         this.npc.spawn(this.npc.getOrAddTrait(CurrentLocation.class).getLocation(), SpawnReason.COMMAND);
      }

      Util.assumePose(this.npc.getEntity(), yaw, pitch);
   }

   public void assumePose(Location location) {
      this.assumePose(location.getYaw(), location.getPitch());
   }

   public void assumePose(String flag) {
      if (flag != null) {
         Pose pose = this.poses.get(flag.toLowerCase());
         this.assumePose(pose.getYaw(), pose.getPitch());
      }
   }

   public void describe(CommandSender sender, int page) throws CommandException {
      Paginator paginator = new Paginator().header("Pose").console(sender instanceof ConsoleCommandSender);
      paginator.addLine("<e>Key: <a>ID  <b>Name  <c>Pitch/Yaw");
      int i = 0;

      for (Pose pose : this.poses.values()) {
         String line = "<a>" + i + "<b>  " + pose.getName() + "<c>  " + pose.getPitch() + "/" + pose.getYaw();
         paginator.addLine(line);
         i++;
      }

      if (!paginator.sendPage(sender, page)) {
         throw new CommandException("citizens.commands.page-missing");
      }
   }

   public Pose getPose(String name) {
      return name == null ? null : this.poses.get(name.toLowerCase());
   }

   public boolean hasPose(String pose) {
      return pose == null ? false : this.poses.containsKey(pose.toLowerCase());
   }

   @Override
   public void load(DataKey key) throws NPCLoadException {
      this.poses.clear();

      for (DataKey sub : key.getRelative("list").getIntegerSubKeys()) {
         try {
            String[] parts = sub.getString("").split(";");
            this.poses.put(parts[0].toLowerCase(), new Pose(parts[0], Float.valueOf(parts[1]), Float.valueOf(parts[2])));
         } catch (NumberFormatException var5) {
            Messaging.logTr("citizens.notifications.skipping-invalid-pose", sub.name(), var5.getMessage());
         }
      }
   }

   public boolean removePose(String pose) {
      return pose == null ? false : this.poses.remove(pose.toLowerCase()) != null;
   }

   @Override
   public void run() {
      if (this.hasPose(this.defaultPose)) {
         if (!this.npc.getNavigator().isNavigating() && (!this.npc.hasTrait(LookClose.class) || !this.npc.getOrAddTrait(LookClose.class).canSeeTarget())) {
            this.assumePose(this.defaultPose);
         }
      }
   }

   @Override
   public void save(DataKey key) {
      key.removeKey("list");
      int i = 0;

      for (Pose pose : this.poses.values()) {
         key.setString("list." + i, pose.stringValue());
         i++;
      }
   }

   public void setDefaultPose(String pose) {
      this.defaultPose = pose;
   }
}
