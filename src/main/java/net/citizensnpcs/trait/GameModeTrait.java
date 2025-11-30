package net.citizensnpcs.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

@TraitName("gamemodetrait")
public class GameModeTrait extends Trait {
   @Persist
   private GameMode mode;

   public GameModeTrait() {
      super("gamemodetrait");
   }

   public GameMode getGameMode() {
      return this.mode;
   }

   @Override
   public void run() {
      if (this.npc.isSpawned() && this.npc.getEntity() instanceof Player && this.mode != null) {
         ((Player)this.npc.getEntity()).setGameMode(this.mode);
      }
   }

   public void setGameMode(GameMode mode) {
      this.mode = mode;
   }
}
