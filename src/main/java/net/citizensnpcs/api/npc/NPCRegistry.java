package net.citizensnpcs.api.npc;

import java.util.UUID;
import net.citizensnpcs.api.event.DespawnReason;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

public interface NPCRegistry extends Iterable<NPC> {
   NPC createNPC(EntityType var1, String var2);

   NPC createNPC(EntityType var1, UUID var2, int var3, String var4);

   void deregister(NPC var1);

   void deregisterAll();

   void despawnNPCs(DespawnReason var1);

   NPC getById(int var1);

   NPC getByUniqueId(UUID var1);

   NPC getByUniqueIdGlobal(UUID var1);

   String getName();

   NPC getNPC(Entity var1);

   boolean isNPC(Entity var1);

   void saveToStore();

   Iterable<NPC> sorted();
}
