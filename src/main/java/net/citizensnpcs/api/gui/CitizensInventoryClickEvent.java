package net.citizensnpcs.api.gui;

import java.util.Arrays;
import net.citizensnpcs.api.util.Colorizer;
import org.bukkit.Material;
import org.bukkit.event.Event.Result;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class CitizensInventoryClickEvent extends InventoryClickEvent {
   private final InventoryClickEvent event;
   private final ItemStack result;

   public CitizensInventoryClickEvent(InventoryClickEvent event) {
      super(event.getView(), event.getSlotType(), event.getSlot(), event.getClick(), event.getAction(), event.getHotbarButton());
      this.event = event;
      this.result = this.getResult(event);
   }

   public ItemStack getCurrentItem() {
      return this.event.getCurrentItem() != null && this.event.getCurrentItem().getType() != Material.AIR ? this.event.getCurrentItem() : null;
   }

   public ItemStack getCurrentItemNonNull() {
      return this.event.getCurrentItem() == null ? new ItemStack(Material.AIR, 0) : this.event.getCurrentItem();
   }

   public ItemStack getCursor() {
      return this.event.getCursor() != null && this.event.getCursor().getType() != Material.AIR ? this.event.getCursor() : null;
   }

   public ItemStack getCursorNonNull() {
      return this.event.getCursor() == null ? new ItemStack(Material.AIR, 0) : this.event.getCursor();
   }

   private ItemStack getResult(InventoryClickEvent event) {
      ItemStack stack = event.getCurrentItem() != null && event.getCurrentItem().getType() != Material.AIR
         ? event.getCurrentItem().clone()
         : event.getCursor().clone();
      switch (event.getAction()) {
         case PICKUP_ONE:
            stack.setAmount(stack.getAmount() - 1);
            break;
         case PICKUP_HALF:
            stack.setAmount((int)Math.floor(stack.getAmount() / 2.0));
            break;
         case PICKUP_ALL:
            stack = null;
            break;
         case PLACE_ALL:
            stack.setAmount(Math.min(stack.getAmount() + event.getCursor().getAmount(), stack.getType().getMaxStackSize()));
            break;
         case PLACE_SOME:
            stack.setAmount(Math.min(stack.getAmount(), stack.getType().getMaxStackSize()));
            break;
         case PLACE_ONE:
            stack.setAmount(stack.getAmount() + 1);
            break;
         default:
            event.setCancelled(true);
            event.setResult(Result.DENY);
            return null;
      }

      return stack;
   }

   public ItemStack getResultItem() {
      return this.result;
   }

   public ItemStack getResultItemNonNull() {
      return this.result == null ? new ItemStack(Material.AIR, 0) : this.result;
   }

   public void setCancelled(boolean cancel) {
      this.event.setCancelled(cancel);
   }

   public void setCurrentItem(ItemStack item) {
      this.event.setCurrentItem(item);
   }

   public void setCurrentItemDescription(String description) {
      ItemMeta meta = this.getCurrentItem().getItemMeta();
      meta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ATTRIBUTES});
      meta.setLore(Arrays.asList(Colorizer.parseColors(description).split("\n")));
      this.event.getCurrentItem().setItemMeta(meta);
   }

   public void setCursor(ItemStack cursor) {
      this.event.setCursor(cursor);
   }

   public void setResult(Result result) {
      this.event.setResult(result);
   }
}
