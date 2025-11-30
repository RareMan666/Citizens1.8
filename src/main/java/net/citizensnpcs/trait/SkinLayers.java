package net.citizensnpcs.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.npc.skin.SkinnableEntity;

@TraitName("skinlayers")
public class SkinLayers extends Trait {
   @Persist("cape")
   private boolean cape = true;
   @Persist("hat")
   private boolean hat = true;
   @Persist("jacket")
   private boolean jacket = true;
   @Persist("left-pants")
   private boolean leftPants = true;
   @Persist("left-sleeve")
   private boolean leftSleeve = true;
   @Persist("right-pants")
   private boolean rightPants = true;
   @Persist("right-sleeve")
   private boolean rightSleeve = true;

   public SkinLayers() {
      super("skinlayers");
   }

   public SkinLayers hide() {
      this.cape = false;
      this.hat = false;
      this.jacket = false;
      this.leftSleeve = false;
      this.rightSleeve = false;
      this.leftPants = false;
      this.rightPants = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hideCape() {
      this.cape = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hideHat() {
      this.hat = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hideJacket() {
      this.jacket = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hideLeftPants() {
      this.leftPants = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hideLeftSleeve() {
      this.leftSleeve = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hidePants() {
      this.leftPants = false;
      this.rightPants = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hideRightPants() {
      this.rightPants = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hideRightSleeve() {
      this.rightSleeve = false;
      this.setFlags();
      return this;
   }

   public SkinLayers hideSleeves() {
      this.leftSleeve = false;
      this.rightSleeve = false;
      this.setFlags();
      return this;
   }

   public boolean isVisible(SkinLayers.Layer layer) {
      switch (layer) {
         case CAPE:
            return this.cape;
         case JACKET:
            return this.jacket;
         case LEFT_SLEEVE:
            return this.leftSleeve;
         case RIGHT_SLEEVE:
            return this.rightSleeve;
         case LEFT_PANTS:
            return this.leftPants;
         case RIGHT_PANTS:
            return this.rightPants;
         case HAT:
            return this.hat;
         default:
            return false;
      }
   }

   @Override
   public void onAttach() {
      this.setFlags();
   }

   @Override
   public void onSpawn() {
      this.setFlags();
   }

   private void setFlags() {
      if (this.npc.isSpawned()) {
         SkinnableEntity skinnable = this.npc.getEntity() instanceof SkinnableEntity ? (SkinnableEntity)this.npc.getEntity() : null;
         if (skinnable != null) {
            int flags = 255;

            for (SkinLayers.Layer layer : SkinLayers.Layer.values()) {
               if (!this.isVisible(layer)) {
                  flags &= ~layer.flag;
               }
            }

            skinnable.setSkinFlags((byte)flags);
         }
      }
   }

   public SkinLayers setVisible(SkinLayers.Layer layer, boolean isVisible) {
      switch (layer) {
         case CAPE:
            this.cape = isVisible;
            break;
         case JACKET:
            this.jacket = isVisible;
            break;
         case LEFT_SLEEVE:
            this.leftSleeve = isVisible;
            break;
         case RIGHT_SLEEVE:
            this.rightSleeve = isVisible;
            break;
         case LEFT_PANTS:
            this.leftPants = isVisible;
            break;
         case RIGHT_PANTS:
            this.rightPants = isVisible;
            break;
         case HAT:
            this.hat = isVisible;
      }

      this.setFlags();
      return this;
   }

   public SkinLayers show() {
      this.cape = true;
      this.hat = true;
      this.jacket = true;
      this.leftSleeve = true;
      this.rightSleeve = true;
      this.leftPants = true;
      this.rightPants = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showCape() {
      this.cape = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showHat() {
      this.hat = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showJacket() {
      this.jacket = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showLeftPants() {
      this.leftPants = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showLeftSleeve() {
      this.leftSleeve = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showPants() {
      this.leftPants = true;
      this.rightPants = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showRightPants() {
      this.rightPants = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showRightSleeve() {
      this.rightSleeve = true;
      this.setFlags();
      return this;
   }

   public SkinLayers showSleeves() {
      this.leftSleeve = true;
      this.rightSleeve = true;
      this.setFlags();
      return this;
   }

   @Override
   public String toString() {
      return "SkinLayers{cape:"
         + this.cape
         + ", hat:"
         + this.hat
         + ", jacket:"
         + this.jacket
         + ", leftSleeve:"
         + this.leftSleeve
         + ", rightSleeve:"
         + this.rightSleeve
         + ", leftPants:"
         + this.leftPants
         + ", rightPants:"
         + this.rightPants
         + "}";
   }

   public static enum Layer {
      CAPE(0),
      HAT(6),
      JACKET(1),
      LEFT_PANTS(4),
      LEFT_SLEEVE(2),
      RIGHT_PANTS(5),
      RIGHT_SLEEVE(3);

      final int flag;

      private Layer(int offset) {
         this.flag = 1 << offset;
      }
   }
}
