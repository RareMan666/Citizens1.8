package net.citizensnpcs.api.ai.flocking;

import java.util.Collection;
import net.citizensnpcs.api.npc.NPC;

public interface NPCFlock {
   Collection<NPC> getNearby(NPC var1);
}
