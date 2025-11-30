package net.citizensnpcs.api.gui;

import com.google.common.collect.Maps;
import java.util.Collections;
import java.util.Map;
import org.bukkit.inventory.Inventory;

public class MenuContext implements SlotSource {
   private final Map<String, Object> data = Maps.newHashMap();
   private final Inventory inventory;
   private final InventoryMenu parent;
   private final InventoryMenuSlot[] slots;

   public MenuContext(InventoryMenu menu, InventoryMenuSlot[] slots, Inventory inventory) {
      this(menu, slots, inventory, Collections.emptyMap());
   }

   public MenuContext(InventoryMenu parent, InventoryMenuSlot[] slots, Inventory inventory, Map<String, Object> data) {
      this.inventory = inventory;
      this.slots = slots;
      this.parent = parent;
      this.data.putAll(data);
   }

   public Map<String, Object> data() {
      return this.data;
   }

   public Inventory getInventory() {
      return this.inventory;
   }

   public InventoryMenu getParent() {
      return this.parent;
   }

   @Override
   public InventoryMenuSlot getSlot(int i) {
      return this.slots[i] == null ? (this.slots[i] = new InventoryMenuSlot(this, i)) : this.slots[i];
   }
}
