package net.citizensnpcs.api.ai.speech;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.speech.event.NPCSpeechEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Speech;
import org.bukkit.Bukkit;

public class SimpleSpeechController implements SpeechController {
   NPC npc;

   public SimpleSpeechController(NPC npc) {
      this.npc = npc;
   }

   @Override
   public void speak(SpeechContext context) {
      this.speak(context, this.npc.getOrAddTrait(Speech.class).getDefaultVocalChord());
   }

   @Override
   public void speak(SpeechContext context, String vocalChordName) {
      context.setTalker(this.npc.getEntity());
      NPCSpeechEvent event = new NPCSpeechEvent(context, vocalChordName);
      Bukkit.getServer().getPluginManager().callEvent(event);
      if (!event.isCancelled()) {
         CitizensAPI.getSpeechFactory().getVocalChord(event.getVocalChordName()).talk(context);
      }
   }
}
