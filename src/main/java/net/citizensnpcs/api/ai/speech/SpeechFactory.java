package net.citizensnpcs.api.ai.speech;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

public interface SpeechFactory {
   VocalChord getVocalChord(Class<? extends VocalChord> var1);

   VocalChord getVocalChord(String var1);

   String getVocalChordName(Class<? extends VocalChord> var1);

   boolean isRegistered(String var1);

   Talkable newTalkableEntity(Entity var1);

   Talkable newTalkableEntity(LivingEntity var1);

   void register(Class<? extends VocalChord> var1, String var2);
}
