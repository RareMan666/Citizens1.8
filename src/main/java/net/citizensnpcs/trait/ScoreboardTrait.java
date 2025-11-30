package net.citizensnpcs.trait;

import java.util.HashSet;
import java.util.Set;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.Util;
import org.bukkit.ChatColor;
import org.bukkit.scoreboard.Team;

@TraitName("scoreboardtrait")
public class ScoreboardTrait extends Trait {
   @Persist
   private ChatColor color;
   private boolean justSpawned;
   private ChatColor previousGlowingColor;
   @Persist
   private final Set<String> tags = new HashSet<>();
   private static boolean SUPPORT_GLOWING_COLOR = true;
   private static boolean SUPPORT_TAGS = true;
   private static boolean SUPPORT_TEAM_SETOPTION = true;

   public ScoreboardTrait() {
      super("scoreboardtrait");
   }

   public void addTag(String tag) {
      this.tags.add(tag);
   }

   public void apply(Team team, boolean nameVisibility) {
      boolean changed = false;
      Set<String> newTags = new HashSet<>(this.tags);
      SUPPORT_TAGS = false;

      if (!SUPPORT_TEAM_SETOPTION) {
         NMS.setTeamNameTagVisible(team, nameVisibility);
      }

      if (this.npc.data().has("glowing-color")) {
         this.color = ChatColor.valueOf(this.npc.data().get("glowing-color"));
         this.npc.data().remove("glowing-color");
      }

      if (this.color != null) {
         if (SUPPORT_GLOWING_COLOR && Util.getMinecraftRevision().contains("1_12_R1")) {
            SUPPORT_GLOWING_COLOR = false;
         }

         if (team.getPrefix() == null
            || team.getPrefix().length() == 0
            || this.previousGlowingColor == null
            || this.previousGlowingColor != null && !team.getPrefix().equals(this.previousGlowingColor.toString())) {
            team.setPrefix(this.color.toString());
            this.previousGlowingColor = this.color;
            changed = true;
         }
      }

      if (changed || this.justSpawned) {
         Util.sendTeamPacketToOnlinePlayers(team, 2);
         this.justSpawned = false;
      }
   }

   public ChatColor getColor() {
      return this.color;
   }

   public Set<String> getTags() {
      return this.tags;
   }

   @Override
   public void onSpawn() {
      this.justSpawned = true;
   }

   public void removeTag(String tag) {
      this.tags.remove(tag);
   }

   public void setColor(ChatColor color) {
      this.color = color;
   }
}
