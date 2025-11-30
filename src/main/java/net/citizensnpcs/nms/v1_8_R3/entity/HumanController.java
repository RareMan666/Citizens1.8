package net.citizensnpcs.nms.v1_8_R3.entity;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.npc.AbstractEntityController;
import net.citizensnpcs.npc.skin.Skin;
import net.citizensnpcs.npc.skin.SkinnableEntity;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.PlayerInteractManager;
import net.minecraft.server.v1_8_R3.WorldServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.NameTagVisibility;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class HumanController extends AbstractEntityController {
   @Override
   protected Entity createEntity(Location at, final NPC npc) {
      WorldServer nmsWorld = ((CraftWorld)at.getWorld()).getHandle();
      String coloredName = npc.getFullName();
      String name = coloredName.length() > 16 ? coloredName.substring(0, 16) : coloredName;
      UUID uuid = npc.getUniqueId();
      if (uuid.version() == 4) {
         long msb = uuid.getMostSignificantBits();
         msb &= -16385L;
         msb |= 8192L;
         uuid = new UUID(msb, uuid.getLeastSignificantBits());
      }

      final String teamName = Util.getTeamName(uuid);
      if (npc.requiresNameHologram()) {
         name = teamName;
      }

      GameProfile profile = new GameProfile(uuid, name);
      final EntityHumanNPC handle = new EntityHumanNPC(nmsWorld.getServer().getServer(), nmsWorld, profile, new PlayerInteractManager(nmsWorld), npc);
      Skin skin = handle.getSkinTracker().getSkin();
      if (skin != null) {
         skin.apply(handle);
      }

      Bukkit.getScheduler()
         .scheduleSyncDelayedTask(
            CitizensAPI.getPlugin(),
            new Runnable() {
               @Override
               public void run() {
                  if (HumanController.this.getBukkitEntity() != null
                     && HumanController.this.getBukkitEntity().isValid()
                     && HumanController.this.getBukkitEntity() == handle.getBukkitEntity()) {
                     boolean removeFromPlayerList = npc.data().get("removefromplayerlist", Settings.Setting.REMOVE_PLAYERS_FROM_PLAYER_LIST.asBoolean());
                     NMS.addOrRemoveFromPlayerList(HumanController.this.getBukkitEntity(), removeFromPlayerList);
                     if (Settings.Setting.USE_SCOREBOARD_TEAMS.asBoolean()) {
                        Scoreboard scoreboard = Util.getDummyScoreboard();
                        Team team = scoreboard.getTeam(teamName);
                        int mode = 2;
                        if (team == null) {
                           team = scoreboard.registerNewTeam(teamName);
                           if (npc.requiresNameHologram()) {
                              team.setNameTagVisibility(NameTagVisibility.NEVER);
                           }

                           mode = 0;
                        }

                        team.addPlayer(handle.getBukkitEntity());
                        handle.getNPC().data().set("fake-scoreboard-team-name", teamName);
                        Util.sendTeamPacketToOnlinePlayers(team, mode);
                     }
                  }
               }
            },
            20L
         );
      handle.getBukkitEntity().setSleepingIgnored(true);
      return handle.getBukkitEntity();
   }

   public Player getBukkitEntity() {
      return (Player)super.getBukkitEntity();
   }

   @Override
   public void remove() {
      Player entity = this.getBukkitEntity();
      if (entity != null) {
         NMS.removeFromWorld(entity);
         SkinnableEntity npc = entity instanceof SkinnableEntity ? (SkinnableEntity)entity : null;
         npc.getSkinTracker().onRemoveNPC();
      }

      super.remove();
   }
}
