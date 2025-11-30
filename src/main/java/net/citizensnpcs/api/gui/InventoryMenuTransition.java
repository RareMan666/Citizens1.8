package net.citizensnpcs.api.gui;

public class InventoryMenuTransition {
   private final InventoryMenuSlot slot;
   private final Class<? extends InventoryMenuPage> transition;

   public InventoryMenuTransition(InventoryMenuSlot slot, Class<? extends InventoryMenuPage> transition) {
      this.slot = slot;
      this.transition = transition;
   }

   Class<? extends InventoryMenuPage> accept(InventoryMenuSlot accept) {
      return accept.equals(this.slot) ? this.transition : null;
   }

   public InventoryMenuSlot getSlot() {
      return this.slot;
   }
}
