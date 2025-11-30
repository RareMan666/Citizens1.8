package net.citizensnpcs.trait;

import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Villager.Profession;

@TraitName("profession")
public class VillagerProfession extends Trait {
   private Profession profession = Profession.FARMER;

   public VillagerProfession() {
      super("profession");
   }

   public Profession getProfession() {
      return this.profession;
   }

   @Override
   public void load(DataKey key) throws NPCLoadException {
      try {
         this.profession = Profession.valueOf(key.getString(""));
         if (this.profession.name().equals("NORMAL")) {
            this.profession = Profession.FARMER;
         }
      } catch (IllegalArgumentException var3) {
         throw new NPCLoadException("Invalid profession.");
      }
   }

   @Override
   public void onSpawn() {
      if (this.npc.getEntity() instanceof Villager) {
         ((Villager)this.npc.getEntity()).setProfession(this.profession);
      }
   }

   @Override
   public void save(DataKey key) {
      key.setString("", this.profession.name());
   }

   public void setProfession(Profession profession) {
      if (profession.name().equals("NORMAL")) {
         profession = Profession.FARMER;
      }

      this.profession = profession;
      if (this.npc.getEntity() instanceof Villager) {
         ((Villager)this.npc.getEntity()).setProfession(profession);
      }
   }

   @Override
   public String toString() {
      return "Profession{" + this.profession + "}";
   }
}
