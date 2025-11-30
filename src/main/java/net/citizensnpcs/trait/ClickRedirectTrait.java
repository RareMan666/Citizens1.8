package net.citizensnpcs.trait;

import java.util.UUID;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;

@TraitName("clickredirecttrait")
public class ClickRedirectTrait extends Trait {
   private NPC redirectNPC;

   public ClickRedirectTrait() {
      super("clickredirecttrait");
   }

   public ClickRedirectTrait(NPC npc) {
      this();
      this.redirectNPC = npc;
   }

   public NPC getRedirectNPC() {
      return this.redirectNPC;
   }

   @Override
   public void load(DataKey key) {
      this.redirectNPC = CitizensAPI.getNPCRegistry().getByUniqueIdGlobal(UUID.fromString(key.getString("uuid")));
   }

   @Override
   public void save(DataKey key) {
      key.removeKey("uuid");
      if (this.redirectNPC != null) {
         key.setString("uuid", this.redirectNPC.getUniqueId().toString());
      }
   }
}
