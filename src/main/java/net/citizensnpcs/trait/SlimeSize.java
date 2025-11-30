package net.citizensnpcs.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.Messaging;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Slime;

@TraitName("slimesize")
public class SlimeSize extends Trait {
   @Persist
   private int size = 3;
   private boolean slime;

   public SlimeSize() {
      super("slimesize");
   }

   public void describe(CommandSender sender) {
      Messaging.sendTr(sender, "citizens.commands.npc.size.description", this.npc.getName(), this.size);
   }

   public int getSize() {
      return this.size;
   }

   @Override
   public void onSpawn() {
      if (!(this.npc.getEntity() instanceof Slime)) {
         this.slime = false;
      } else {
         ((Slime)this.npc.getEntity()).setSize(this.size);
         this.slime = true;
      }
   }

   public void setSize(int size) {
      this.size = size;
      if (this.slime) {
         ((Slime)this.npc.getEntity()).setSize(size);
      }
   }
}
