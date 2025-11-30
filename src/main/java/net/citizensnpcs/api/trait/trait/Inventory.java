package net.citizensnpcs.api.trait.trait;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.ItemStorage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.StorageMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

@TraitName("inventory")
public class Inventory extends Trait {
   private ItemStack[] contents;
   private org.bukkit.inventory.Inventory view;
   private final Set<InventoryView> views = new HashSet<>();
   private static boolean SUPPORT_ABSTRACT_HORSE = true;

   public Inventory() {
      super("inventory");
      this.contents = new ItemStack[72];
   }

   public ItemStack[] getContents() {
      return this.view != null && !this.views.isEmpty() ? this.view.getContents() : this.contents;
   }

   public org.bukkit.inventory.Inventory getInventoryView() {
      return this.view;
   }

   @EventHandler(ignoreCancelled = true)
   public void inventoryCloseEvent(InventoryCloseEvent event) {
      if (this.views.contains(event.getView())) {
         ItemStack[] contents = event.getInventory().getContents();

         for (int i = 0; i < contents.length; i++) {
            this.contents[i] = contents[i];
            if (i == 0) {
               this.npc.getOrAddTrait(Equipment.class).setItemInHand(contents[i]);
            }
         }

         if (this.npc.getEntity() instanceof InventoryHolder) {
               int maxSizex = ((InventoryHolder)this.npc.getEntity()).getInventory().getContents().length;
               ((InventoryHolder)this.npc.getEntity()).getInventory().setContents(Arrays.copyOf(contents, maxSizex));
         }

         this.views.remove(event.getView());
      }
   }

   @Override
   public void load(DataKey key) throws NPCLoadException {
      this.contents = this.parseContents(key);
   }

   @Override
   public void onDespawn() {
      this.saveContents(this.npc.getEntity());
   }

   @Override
   public void onSpawn() {
      this.setContents(this.contents);
      int size = this.npc.getEntity() instanceof Player
         ? 36
         : (this.npc.getEntity() instanceof InventoryHolder ? ((InventoryHolder)this.npc.getEntity()).getInventory().getSize() : this.contents.length);
      int rem = size % 9;
      if (rem != 0) {
         size += 9 - rem;
      }

      if (size > 54) {
         size = 54;
      }

      if (size < 9) {
         size = 9;
      }

      String name = this.npc.getName().length() >= 19 ? this.npc.getName().substring(0, 19) + "~" : this.npc.getName();
      this.view = Bukkit.createInventory(
         this.npc.getEntity() instanceof InventoryHolder ? (InventoryHolder)this.npc.getEntity() : null, size, name + "'s Inventory"
      );

      for (int i = 0; i < this.view.getSize(); i++) {
         this.view.setItem(i, this.contents[i]);
      }
   }

   public void openInventory(Player sender) {
      for (int i = 0; i < this.view.getSize() && i < this.contents.length; i++) {
         this.view.setItem(i, this.contents[i]);
      }

      this.views.add(sender.openInventory(this.view));
   }

   private ItemStack[] parseContents(DataKey key) throws NPCLoadException {
      ItemStack[] contents = new ItemStack[72];

      for (DataKey slotKey : key.getIntegerSubKeys()) {
         contents[Integer.parseInt(slotKey.name())] = ItemStorage.loadItemStack(slotKey);
      }

      return contents;
   }

   @Override
   public void run() {
      this.saveContents(this.npc.getEntity());
      if (!this.views.isEmpty()) {
         Iterator<InventoryView> itr = this.views.iterator();

         while (itr.hasNext()) {
            InventoryView iview = itr.next();
            if (!iview.getPlayer().isValid()) {
               iview.close();
               itr.remove();
            }
         }
      }
   }

   @Override
   public void save(DataKey key) {
      int slot = 0;

      for (ItemStack item : this.contents) {
         key.removeKey(String.valueOf(slot));
         if (item != null) {
            ItemStorage.saveItem(key.getRelative(String.valueOf(slot)), item);
         }

         slot++;
      }
   }

   private void saveContents(Entity entity) {
      if (this.view != null && !this.views.isEmpty()) {
         this.contents = this.view.getContents();
      } else if (entity instanceof InventoryHolder) {
         this.contents = ((InventoryHolder)entity).getInventory().getContents();
      }

      if (entity instanceof Player) {
         this.npc.getOrAddTrait(Equipment.class).setItemInHand(this.contents[0]);
      }
   }

   public void setContents(ItemStack[] contents) {
      this.contents = Arrays.copyOf(contents, 72);
      org.bukkit.inventory.Inventory dest = null;
      int maxCopySize = -1;
      if (this.npc.getEntity() instanceof Player) {
         dest = ((Player)this.npc.getEntity()).getInventory();
         maxCopySize = 36;
      } else if (this.npc.getEntity() instanceof StorageMinecart) {
         dest = ((StorageMinecart)this.npc.getEntity()).getInventory();
      }

      if (SUPPORT_ABSTRACT_HORSE) {
            SUPPORT_ABSTRACT_HORSE = false;
            if (this.npc.getEntity() instanceof Horse) {
               dest = ((Horse)this.npc.getEntity()).getInventory();
            }
      } else if (this.npc.getEntity() instanceof Horse) {
         dest = ((Horse)this.npc.getEntity()).getInventory();
      }

      if (dest != null) {
         if (maxCopySize == -1) {
            maxCopySize = dest.getSize();
         }

         for (int i = 0; i < maxCopySize; i++) {
            if (i < contents.length) {
               dest.setItem(i, contents[i]);
            }
         }

         if (this.view != null) {
            for (int ix = 0; ix < maxCopySize; ix++) {
               if (ix < contents.length && ix < this.view.getSize()) {
                  this.view.setItem(ix, contents[ix]);
               }
            }
         }
      }
   }

   public void setItem(int slot, ItemStack item) {
      if (item != null) {
         item = item.clone();
      }

      if (this.view != null && this.view.getSize() > slot) {
         this.view.setItem(slot, item);
      } else {
         if (this.contents.length <= slot) {
            throw new IndexOutOfBoundsException();
         }

         this.contents[slot] = item;
      }

      if (slot == 0) {
         this.npc.getOrAddTrait(Equipment.class).setItemInHand(item);
      }
   }

   void setItemInHand(ItemStack item) {
      if (item != null) {
         item = item.clone();
      }

      if (this.view != null && this.view.getSize() > 0) {
         this.view.setItem(0, item);
      } else if (this.contents.length > 0) {
         this.contents[0] = item;
      }
   }

   @Override
   public String toString() {
      return "Inventory{" + Arrays.toString((Object[])this.contents) + "}";
   }
}
