package net.citizensnpcs.api.ai.speech;

import org.bukkit.entity.Entity;

public interface Talkable extends Comparable<Object> {
   Entity getEntity();

   String getName();

   void talkNear(SpeechContext var1, String var2, VocalChord var3);

   void talkTo(SpeechContext var1, String var2, VocalChord var3);
}
