package net.citizensnpcs.trait;

import com.google.common.base.Charsets;
import com.google.common.base.Preconditions;
import com.google.common.io.BaseEncoding;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Placeholders;
import net.citizensnpcs.npc.skin.SkinnableEntity;
import net.md_5.bungee.api.ChatColor;

@TraitName("skintrait")
public class SkinTrait extends Trait {
   @Persist
   private boolean fetchDefaultSkin = true;
   private String filledPlaceholder;
   @Persist
   private String signature;
   @Persist
   private String skinName;
   @Persist
   private String textureRaw;
   private int timer;
   @Persist
   private boolean updateSkins = Settings.Setting.NPC_SKIN_USE_LATEST.asBoolean();

   public SkinTrait() {
      super("skintrait");
   }

   private void checkPlaceholder(boolean update) {
      if (this.skinName != null) {
         String filled = ChatColor.stripColor(Placeholders.replace(this.skinName, null, this.npc).toLowerCase());
         if (!filled.equalsIgnoreCase(this.skinName)) {
            this.filledPlaceholder = filled;
            if (update) {
               this.onSkinChange(true);
            }
         }
      }
   }

   public void clearTexture() {
      this.textureRaw = null;
      this.signature = null;
      this.skinName = null;
   }

   public boolean fetchDefaultSkin() {
      return this.fetchDefaultSkin;
   }

   public String getSignature() {
      return this.signature;
   }

   public String getSkinName() {
      return this.filledPlaceholder != null && this.skinName != null ? this.filledPlaceholder : this.skinName;
   }

   public String getTexture() {
      return this.textureRaw;
   }

   @Override
   public void load(DataKey key) {
      this.checkPlaceholder(false);
   }

   private void migrate() {
      boolean update = false;
      if (this.npc.data().has("player-skin-textures")) {
         this.textureRaw = this.npc.data().get("player-skin-textures");
         this.npc.data().remove("player-skin-textures");
         update = true;
      }

      if (this.npc.data().has("player-skin-signature")) {
         this.signature = this.npc.data().get("player-skin-signature");
         this.npc.data().remove("player-skin-signature");
         update = true;
      }

      if (this.npc.data().has("player-skin-name")) {
         this.skinName = this.npc.data().get("player-skin-name");
         this.npc.data().remove("player-skin-name");
         update = true;
      }

      if (this.npc.data().has("player-skin-use-latest-skin")) {
         this.updateSkins = this.npc.data().<Boolean>get("player-skin-use-latest-skin");
         this.npc.data().remove("player-skin-use-latest-skin");
      }

      if (update) {
         this.onSkinChange(false);
      }
   }

   private void onSkinChange(boolean forceUpdate) {
      if (this.npc.isSpawned() && this.npc.getEntity() instanceof SkinnableEntity) {
         ((SkinnableEntity)this.npc.getEntity()).getSkinTracker().notifySkinChange(forceUpdate);
      }
   }

   @Override
   public void run() {
      this.migrate();
      if (this.timer-- <= 0) {
         this.timer = Settings.Setting.PLACEHOLDER_SKIN_UPDATE_FREQUENCY.asInt();
         if (this.filledPlaceholder != null) {
            this.checkPlaceholder(true);
         }
      }
   }

   public void setFetchDefaultSkin(boolean fetch) {
      this.fetchDefaultSkin = fetch;
   }

   public void setShouldUpdateSkins(boolean update) {
      this.updateSkins = update;
   }

   public void setSkinName(String name) {
      this.setSkinName(name, false);
   }

   public void setSkinName(String name, boolean forceUpdate) {
      Preconditions.checkNotNull(name);
      this.setSkinNameInternal(name);
      this.onSkinChange(forceUpdate);
   }

   private void setSkinNameInternal(String name) {
      this.skinName = ChatColor.stripColor(name.toLowerCase());
      this.checkPlaceholder(false);
      String filled = ChatColor.stripColor(Placeholders.replace(this.skinName, null, this.npc).toLowerCase());
      if (!filled.equalsIgnoreCase(this.skinName)) {
         this.filledPlaceholder = filled;
      } else {
         this.filledPlaceholder = null;
      }
   }

   public void setSkinPersistent(String skinName, String signature, String data) {
      Preconditions.checkNotNull(skinName);
      Preconditions.checkNotNull(signature);
      Preconditions.checkNotNull(data);
      this.setSkinNameInternal(skinName);
      String json = new String(BaseEncoding.base64().decode(data), Charsets.UTF_8);
      if (!json.contains("textures")) {
         throw new IllegalArgumentException("Invalid texture data");
      } else {
         this.signature = signature;
         this.textureRaw = data;
         this.updateSkins = false;
         this.npc.data().setPersistent("cached-skin-uuid-name", skinName.toLowerCase());
         this.onSkinChange(false);
      }
   }

   public void setTexture(String value, String signature) {
      this.textureRaw = value;
      this.signature = signature;
   }

   public boolean shouldUpdateSkins() {
      return this.updateSkins;
   }
}
