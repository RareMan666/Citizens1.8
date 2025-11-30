package net.citizensnpcs.api.trait;

import java.util.Collection;
import net.citizensnpcs.api.npc.NPC;

public interface TraitFactory {
   void addDefaultTraits(NPC var1);

   void deregisterTrait(TraitInfo var1);

   Collection<TraitInfo> getRegisteredTraits();

   <T extends Trait> T getTrait(Class<T> var1);

   <T extends Trait> T getTrait(String var1);

   Class<? extends Trait> getTraitClass(String var1);

   boolean isInternalTrait(Trait var1);

   void registerTrait(TraitInfo var1);
}
