package net.citizensnpcs.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.Messaging;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Zombie;

@TraitName("age")
public class Age extends Trait implements Toggleable {
   @Persist
   private int age = 0;
   private Ageable ageable;
   @Persist
   private boolean locked = true;

   public Age() {
      super("age");
   }

   public void describe(CommandSender sender) {
      Messaging.sendTr(sender, "citizens.traits.age-description", this.npc.getName(), this.age, this.locked);
   }

   public int getAge() {
      return this.age;
   }

   private boolean isAgeable() {
      return this.ageable != null;
   }

   @Override
   public void onSpawn() {
      if (this.npc.getEntity() instanceof Ageable) {
         Ageable entity = (Ageable)this.npc.getEntity();
         entity.setAge(this.age);
         entity.setAgeLock(this.locked);
         this.ageable = entity;
      } else if (this.npc.getEntity() instanceof Zombie) {
         ((Zombie)this.npc.getEntity()).setBaby(this.age < 0);
         this.ageable = null;
      } else {
         this.ageable = null;
      }
   }

   @Override
   public void run() {
      if (!this.locked && this.isAgeable()) {
         this.age = this.ageable.getAge();
      }
   }

   public void setAge(int age) {
      this.age = age;
      if (this.isAgeable()) {
         this.ageable.setAge(age);
      } else if (this.npc.getEntity() instanceof Zombie) {
         ((Zombie)this.npc.getEntity()).setBaby(age < 0);
      }
   }

   public void setLocked(boolean locked) {
      this.locked = locked;
      if (this.isAgeable()) {
         this.ageable.setAgeLock(locked);
      }
   }

   @Override
   public boolean toggle() {
      this.locked = !this.locked;
      if (this.isAgeable()) {
         this.ageable.setAgeLock(this.locked);
      }

      return this.locked;
   }

   @Override
   public String toString() {
      return "Age{age=" + this.age + ",locked=" + this.locked + "}";
   }
}
