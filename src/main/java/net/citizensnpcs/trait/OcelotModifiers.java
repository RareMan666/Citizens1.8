package net.citizensnpcs.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.util.NMS;
import org.bukkit.entity.Ocelot;
import org.bukkit.entity.Ocelot.Type;

@TraitName("ocelotmodifiers")
public class OcelotModifiers extends Trait {
   @Persist("sitting")
   private boolean sitting;
   @Persist("type")
   private Type type = Type.WILD_OCELOT;
   private static boolean SUPPORTS_CAT_TYPE = true;

   public OcelotModifiers() {
      super("ocelotmodifiers");
   }

   private void migrateToCat() {
   }

   @Override
   public void onSpawn() {
      this.updateModifiers();
   }

   public void setSitting(boolean sit) {
      this.sitting = sit;
      this.updateModifiers();
   }

   public void setType(Type type) {
      this.type = type;
      this.updateModifiers();
   }

   public boolean supportsOcelotType() {
      return SUPPORTS_CAT_TYPE;
   }

   private void updateModifiers() {
      if (this.npc.getEntity() instanceof Ocelot) {
         Ocelot ocelot = (Ocelot)this.npc.getEntity();
         NMS.setSitting(ocelot, this.sitting);
         if (!SUPPORTS_CAT_TYPE) {
            this.migrateToCat();
         } else {
            try {
               ocelot.setCatType(this.type);
            } catch (UnsupportedOperationException var3) {
               this.migrateToCat();
               SUPPORTS_CAT_TYPE = false;
            }
         }
      }
   }
}
