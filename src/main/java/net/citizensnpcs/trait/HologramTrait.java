package net.citizensnpcs.trait;

import com.google.common.collect.Lists;
import java.util.List;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.MemoryNPCDataStore;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.Colorizer;
import net.citizensnpcs.api.util.Placeholders;
import net.citizensnpcs.util.NMS;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

@TraitName("hologramtrait")
public class HologramTrait extends Trait {
   private Location currentLoc;
   @Persist
   private HologramTrait.HologramDirection direction = HologramTrait.HologramDirection.BOTTOM_UP;
   private final List<NPC> hologramNPCs = Lists.newArrayList();
   @Persist
   private double lineHeight = -1.0;
   @Persist
   private final List<String> lines = Lists.newArrayList();
   private NPC nameNPC;
   private final NPCRegistry registry = CitizensAPI.createCitizensBackedNPCRegistry(new MemoryNPCDataStore());

   public HologramTrait() {
      super("hologramtrait");
   }

   public void addLine(String text) {
      this.lines.add(text);
      this.unload();
      this.load();
   }

   public void clear() {
      this.unload();
      this.lines.clear();
   }

   private NPC createHologram(String line, double heightOffset) {
      NPC hologramNPC = this.registry.createNPC(EntityType.ARMOR_STAND, line);
      hologramNPC.addTrait(new ClickRedirectTrait(this.npc));
      ArmorStandTrait trait = hologramNPC.getOrAddTrait(ArmorStandTrait.class);
      trait.setVisible(false);
      trait.setSmall(true);
      trait.setMarker(true);
      trait.setGravity(false);
      trait.setHasArms(false);
      trait.setHasBaseplate(false);
      hologramNPC.spawn(
         this.currentLoc
            .clone()
            .add(
               0.0,
               this.getEntityHeight() + (this.direction == HologramTrait.HologramDirection.BOTTOM_UP ? heightOffset : this.getMaxHeight() - heightOffset),
               0.0
            )
      );
      return hologramNPC;
   }

   public HologramTrait.HologramDirection getDirection() {
      return this.direction;
   }

   private double getEntityHeight() {
      return NMS.getHeight(this.npc.getEntity());
   }

   private double getHeight(int lineNumber) {
      return (this.lineHeight == -1.0 ? Settings.Setting.DEFAULT_NPC_HOLOGRAM_LINE_HEIGHT.asDouble() : this.lineHeight) * (lineNumber + 1);
   }

   public double getLineHeight() {
      return this.lineHeight;
   }

   public List<String> getLines() {
      return this.lines;
   }

   private double getMaxHeight() {
      return (this.lineHeight == -1.0 ? Settings.Setting.DEFAULT_NPC_HOLOGRAM_LINE_HEIGHT.asDouble() : this.lineHeight)
         * (this.lines.size() + (this.npc.requiresNameHologram() ? 0 : 1));
   }

   private void load() {
      this.currentLoc = this.npc.getStoredLocation();
      int i = 0;
      if (this.npc.requiresNameHologram() && Boolean.parseBoolean(this.npc.data().get("nameplate-visible", true).toString())) {
         this.nameNPC = this.createHologram(this.npc.getFullName(), 0.0);
      }

      for (String line : this.lines) {
         this.hologramNPCs.add(this.createHologram(Placeholders.replace(line, null, this.npc), this.getHeight(i)));
         i++;
      }
   }

   @Override
   public void onDespawn() {
      this.unload();
   }

   @Override
   public void onRemove() {
      this.unload();
   }

   @Override
   public void onSpawn() {
      this.load();
   }

   public void removeLine(int idx) {
      this.lines.remove(idx);
      this.unload();
      this.load();
   }

   @Override
   public void run() {
      if (!this.npc.isSpawned()) {
         this.unload();
      } else {
         if (this.npc.requiresNameHologram()) {
            boolean visible = Boolean.parseBoolean(this.npc.data().get("nameplate-visible", true).toString());
            if (this.nameNPC != null && !visible) {
               this.nameNPC.destroy();
               this.nameNPC = null;
            } else if (this.nameNPC == null && visible) {
               this.nameNPC = this.createHologram(this.npc.getFullName(), 0.0);
            }
         }

         boolean update = this.currentLoc.getWorld() != this.npc.getStoredLocation().getWorld()
            || this.currentLoc.distanceSquared(this.npc.getStoredLocation()) >= 0.01;
         if (update) {
            this.currentLoc = this.npc.getStoredLocation();
         }

         if (this.nameNPC != null && this.nameNPC.isSpawned()) {
            if (update) {
               this.nameNPC.teleport(this.currentLoc.clone().add(0.0, this.getEntityHeight(), 0.0), TeleportCause.PLUGIN);
            }

            this.nameNPC.setName(this.npc.getFullName());
         }

         for (int i = 0; i < this.hologramNPCs.size(); i++) {
            NPC hologramNPC = this.hologramNPCs.get(i);
            if (hologramNPC.isSpawned()) {
               if (update) {
                  hologramNPC.teleport(this.currentLoc.clone().add(0.0, this.getEntityHeight() + this.getHeight(i), 0.0), TeleportCause.PLUGIN);
               }

               String text = this.lines.get(i);
               if (text != null && !ChatColor.stripColor(Colorizer.parseColors(text)).isEmpty()) {
                  hologramNPC.setName(Placeholders.replace(text, null, this.npc));
                  hologramNPC.data().set("nameplate-visible", true);
               } else {
                  hologramNPC.setName("");
                  hologramNPC.data().set("nameplate-visible", false);
               }
            }
         }
      }
   }

   public void setDirection(HologramTrait.HologramDirection direction) {
      this.direction = direction;
      this.unload();
      this.load();
   }

   public void setLine(int idx, String text) {
      if (idx == this.lines.size()) {
         this.lines.add(idx, text);
      } else {
         this.lines.set(idx, text);
      }
   }

   public void setLineHeight(double height) {
      this.lineHeight = height;
      this.unload();
      this.load();
   }

   private void unload() {
      if (this.nameNPC != null) {
         this.nameNPC.destroy();
         this.nameNPC = null;
      }

      for (NPC npc : this.hologramNPCs) {
         npc.destroy();
      }

      this.hologramNPCs.clear();
   }

   public static enum HologramDirection {
      BOTTOM_UP,
      TOP_DOWN;
   }
}
