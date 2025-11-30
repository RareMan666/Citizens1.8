package net.citizensnpcs.trait;

import java.lang.invoke.MethodHandle;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.util.NMS;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Horse.Color;
import org.bukkit.entity.Horse.Style;
import org.bukkit.inventory.ItemStack;

@TraitName("horsemodifiers")
public class HorseModifiers extends Trait {
   @Persist("armor")
   private ItemStack armor = null;
   @Persist("carryingChest")
   private boolean carryingChest;
   @Persist("color")
   private Color color = Color.CREAMY;
   @Persist("saddle")
   private ItemStack saddle = null;
   @Persist("style")
   private Style style = Style.NONE;
   private static MethodHandle CARRYING_CHEST_METHOD;

   public HorseModifiers() {
      super("horsemodifiers");
   }

   public ItemStack getArmor() {
      return this.armor;
   }

   public Color getColor() {
      return this.color;
   }

   public ItemStack getSaddle() {
      return this.saddle;
   }

   public Style getStyle() {
      return this.style;
   }

   @Override
   public void onSpawn() {
      this.updateModifiers();
   }

   @Override
   public void run() {
      if (this.npc.getEntity() instanceof Horse) {
         Horse horse = (Horse)this.npc.getEntity();
         this.saddle = horse.getInventory().getSaddle();
         this.armor = horse.getInventory().getArmor();
      }
   }

   public void setArmor(ItemStack armor) {
      this.armor = armor;
   }

   public void setCarryingChest(boolean carryingChest) {
      this.carryingChest = carryingChest;
      this.updateModifiers();
   }

   public void setColor(Color color) {
      this.color = color;
      this.updateModifiers();
   }

   public void setSaddle(ItemStack saddle) {
      this.saddle = saddle;
   }

   public void setStyle(Style style) {
      this.style = style;
      this.updateModifiers();
   }

   private void updateModifiers() {
      if (this.npc.getEntity() instanceof Horse) {
         Horse horse = (Horse)this.npc.getEntity();
         horse.setColor(this.color);
         horse.setStyle(this.style);
         horse.getInventory().setArmor(this.armor);
         horse.getInventory().setSaddle(this.saddle);
      }

      EntityType type = this.npc.getEntity().getType();
      if (type.name().equals("LLAMA") || type.name().equals("TRADER_LLAMA") || type.name().equals("DONKEY") || type.name().equals("MULE")) {
         try {
            CARRYING_CHEST_METHOD.invoke((Entity)this.npc.getEntity(), (boolean)this.carryingChest);
         } catch (Throwable var3) {
         }
      }
   }

   static {
      try {
         CARRYING_CHEST_METHOD = NMS.getMethodHandle(Class.forName("org.bukkit.entity.ChestedHorse"), "setCarryingChest", false, boolean.class);
      } catch (Throwable var1) {
      }
   }
}
