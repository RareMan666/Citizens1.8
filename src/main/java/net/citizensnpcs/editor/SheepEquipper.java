package net.citizensnpcs.editor;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.trait.SheepTrait;
import net.citizensnpcs.trait.WoolColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.inventory.ItemStack;
import org.bukkit.material.Dye;

public class SheepEquipper implements Equipper {
   @Override
   public void equip(Player equipper, NPC toEquip) {
      ItemStack hand = equipper.getInventory().getItemInHand();
      Sheep sheep = (Sheep)toEquip.getEntity();
      if (hand.getType() == Material.SHEARS) {
         Messaging.sendTr(
            equipper,
            toEquip.getOrAddTrait(SheepTrait.class).toggleSheared() ? "citizens.editors.equipment.sheared-set" : "citizens.editors.equipment.sheared-stopped",
            toEquip.getName()
         );
      } else if (hand.getType() != null && hand.getType().name().contains("INK_SAC")) {
         Dye dye = (Dye)hand.getData();
         if (sheep.getColor() == dye.getColor()) {
            return;
         }

         DyeColor color = dye.getColor();
         toEquip.getOrAddTrait(WoolColor.class).setColor(color);
         Messaging.sendTr(equipper, "citizens.editors.equipment.sheep-coloured", toEquip.getName(), color.name().toLowerCase().replace("_", " "));
         hand.setAmount(hand.getAmount() - 1);
      } else {
         toEquip.getOrAddTrait(WoolColor.class).setColor(DyeColor.WHITE);
         Messaging.sendTr(equipper, "citizens.editors.equipment.sheep-coloured", toEquip.getName(), "white");
      }

      equipper.getInventory().setItemInHand(hand);
   }
}
