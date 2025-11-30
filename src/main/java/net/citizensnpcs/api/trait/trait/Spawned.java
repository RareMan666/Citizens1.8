package net.citizensnpcs.api.trait.trait;

import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;

@TraitName("spawned")
public class Spawned extends Trait {
   private boolean shouldSpawn = true;

   public Spawned() {
      super("spawned");
   }

   @Override
   public void load(DataKey key) throws NPCLoadException {
      this.shouldSpawn = key.getBoolean("");
   }

   @Override
   public void save(DataKey key) {
      key.setBoolean("", this.shouldSpawn);
   }

   public void setSpawned(boolean shouldSpawn) {
      this.shouldSpawn = shouldSpawn;
   }

   public boolean shouldSpawn() {
      return this.shouldSpawn;
   }

   @Override
   public String toString() {
      return "Spawned{" + this.shouldSpawn + "}";
   }
}
