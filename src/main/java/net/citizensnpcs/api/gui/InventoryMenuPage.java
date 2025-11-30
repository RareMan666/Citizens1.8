package net.citizensnpcs.api.gui;

import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;

public abstract class InventoryMenuPage implements Runnable {
   public InventoryType getInventoryType() {
      return null;
   }

   public abstract void initialise(MenuContext var1);

   public void onClick(InventoryMenuSlot slot, InventoryClickEvent event) {
   }

   public void onClose(HumanEntity player) {
   }

   @Override
   public void run() {
   }
}
