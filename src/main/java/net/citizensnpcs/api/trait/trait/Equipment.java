package net.citizensnpcs.api.trait.trait;

import com.google.common.collect.Maps;
import java.util.Map;
import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.ItemStorage;
import net.citizensnpcs.api.util.SpigotUtil;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;

@TraitName("equipment")
public class Equipment extends Trait {
   private final ItemStack[] equipment = new ItemStack[6];

   public Equipment() {
      super("equipment");
   }

   public ItemStack get(Equipment.EquipmentSlot slot) {
      return this.get(slot.getIndex());
   }

   public ItemStack get(int slot) {
      if (this.npc.getEntity() instanceof Enderman && slot != 0) {
         throw new IllegalArgumentException("Slot must be 0 for enderman");
      } else if (slot >= 0 && slot <= 5) {
         return this.equipment[slot];
      } else {
         throw new IllegalArgumentException("Slot must be between 0 and 5");
      }
   }

   public ItemStack[] getEquipment() {
      return this.equipment;
   }

   public Map<Equipment.EquipmentSlot, ItemStack> getEquipmentBySlot() {
      Map<Equipment.EquipmentSlot, ItemStack> map = Maps.newEnumMap(Equipment.EquipmentSlot.class);
      map.put(Equipment.EquipmentSlot.HAND, this.equipment[0]);
      map.put(Equipment.EquipmentSlot.HELMET, this.equipment[1]);
      map.put(Equipment.EquipmentSlot.CHESTPLATE, this.equipment[2]);
      map.put(Equipment.EquipmentSlot.LEGGINGS, this.equipment[3]);
      map.put(Equipment.EquipmentSlot.BOOTS, this.equipment[4]);
      map.put(Equipment.EquipmentSlot.OFF_HAND, this.equipment[5]);
      return map;
   }

   private EntityEquipment getEquipmentFromEntity(Entity entity) {
      if (entity instanceof LivingEntity) {
         return ((LivingEntity)entity).getEquipment();
      } else {
         throw new RuntimeException("Unsupported entity equipment");
      }
   }

   @Override
   public void load(DataKey key) throws NPCLoadException {
      if (key.keyExists("hand")) {
         this.equipment[0] = ItemStorage.loadItemStack(key.getRelative("hand"));
      }

      if (key.keyExists("helmet")) {
         this.equipment[1] = ItemStorage.loadItemStack(key.getRelative("helmet"));
      }

      if (key.keyExists("chestplate")) {
         this.equipment[2] = ItemStorage.loadItemStack(key.getRelative("chestplate"));
      }

      if (key.keyExists("leggings")) {
         this.equipment[3] = ItemStorage.loadItemStack(key.getRelative("leggings"));
      }

      if (key.keyExists("boots")) {
         this.equipment[4] = ItemStorage.loadItemStack(key.getRelative("boots"));
      }

      if (key.keyExists("offhand")) {
         this.equipment[5] = ItemStorage.loadItemStack(key.getRelative("offhand"));
      }
   }

   @Override
   public void onSpawn() {
      if (this.npc.getEntity() instanceof LivingEntity || this.npc.getEntity() instanceof ArmorStand) {
         if (this.npc.getEntity() instanceof Enderman) {
            Enderman enderman = (Enderman)this.npc.getEntity();
            if (this.equipment[0] != null) {
                enderman.setCarriedMaterial(this.equipment[0].getData());
            }
         } else {
            EntityEquipment equip = this.getEquipmentFromEntity(this.npc.getEntity());
            if (this.equipment[0] != null) {
               equip.setItemInHand(this.equipment[0]);
            }

            equip.setHelmet(this.equipment[1]);
            equip.setChestplate(this.equipment[2]);
            equip.setLeggings(this.equipment[3]);
            equip.setBoots(this.equipment[4]);

            try {
            } catch (NoSuchMethodError var3) {
            }
         }

         if (this.npc.getEntity() instanceof Player) {
            ((Player)this.npc.getEntity()).updateInventory();
         }
      }
   }

   @Override
   public void save(DataKey key) {
      this.saveOrRemove(key.getRelative("hand"), this.equipment[0]);
      this.saveOrRemove(key.getRelative("helmet"), this.equipment[1]);
      this.saveOrRemove(key.getRelative("chestplate"), this.equipment[2]);
      this.saveOrRemove(key.getRelative("leggings"), this.equipment[3]);
      this.saveOrRemove(key.getRelative("boots"), this.equipment[4]);
      this.saveOrRemove(key.getRelative("offhand"), this.equipment[5]);
   }

   private void saveOrRemove(DataKey key, ItemStack item) {
      if (item != null) {
         ItemStorage.saveItem(key, item);
      } else if (key.keyExists("")) {
         key.removeKey("");
      }
   }

   public void set(Equipment.EquipmentSlot slot, ItemStack item) {
      this.set(slot.getIndex(), item);
   }

   public void set(int slot, ItemStack item) {
      if (item != null) {
         item = item.clone();
      }

      this.equipment[slot] = item;
      if (slot == 0) {
         this.npc.getOrAddTrait(Inventory.class).setItemInHand(item);
      }

      if (this.npc.getEntity() instanceof LivingEntity || this.npc.getEntity() instanceof ArmorStand) {
         if (this.npc.getEntity() instanceof Enderman) {
            if (slot != 0) {
               throw new UnsupportedOperationException("Slot can only be 0 for enderman");
            }

               ((Enderman)this.npc.getEntity()).setCarriedMaterial(item.getData());
         } else {
            EntityEquipment equip = this.getEquipmentFromEntity(this.npc.getEntity());
            switch (slot) {
               case 0:
                  equip.setItemInHand(item);
                  break;
               case 1:
                  equip.setHelmet(item);
                  break;
               case 2:
                  equip.setChestplate(item);
                  break;
               case 3:
                  equip.setLeggings(item);
                  break;
               case 4:
                  equip.setBoots(item);
                  break;
               case 5:
                  break;
               default:
                  throw new IllegalArgumentException("Slot must be between 0 and 5");
            }
         }

         if (this.npc.getEntity() instanceof Player) {
            ((Player)this.npc.getEntity()).updateInventory();
         }
      }
   }

   void setItemInHand(ItemStack item) {
      this.equipment[0] = item;
   }

   @Override
   public String toString() {
      return "{hand="
         + this.equipment[0]
         + ",helmet="
         + this.equipment[1]
         + ",chestplate="
         + this.equipment[2]
         + ",leggings="
         + this.equipment[3]
         + ",boots="
         + this.equipment[4]
         + ",offhand="
         + this.equipment[5]
         + "}";
   }

   public static enum EquipmentSlot {
      BOOTS(4),
      CHESTPLATE(2),
      HAND(0),
      HELMET(1),
      LEGGINGS(3),
      OFF_HAND(5);

      private int index;

      private EquipmentSlot(int index) {
         this.index = index;
      }

      int getIndex() {
         return this.index;
      }
   }
}
