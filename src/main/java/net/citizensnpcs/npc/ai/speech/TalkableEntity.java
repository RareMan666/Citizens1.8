package net.citizensnpcs.npc.ai.speech;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.speech.SpeechContext;
import net.citizensnpcs.api.ai.speech.Talkable;
import net.citizensnpcs.api.ai.speech.VocalChord;
import net.citizensnpcs.api.ai.speech.event.SpeechBystanderEvent;
import net.citizensnpcs.api.ai.speech.event.SpeechTargetedEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.util.Messaging;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class TalkableEntity implements Talkable {
   Entity entity;

   public TalkableEntity(Entity entity) {
      this.entity = entity;
   }

   public TalkableEntity(NPC npc) {
      this.entity = npc.getEntity();
   }

   public TalkableEntity(Player player) {
      this.entity = player;
   }

   @Override
   public int compareTo(Object o) {
      if (!(o instanceof Entity)) {
         return -1;
      } else if (CitizensAPI.getNPCRegistry().isNPC((Entity)o)
         && CitizensAPI.getNPCRegistry().isNPC(this.entity)
         && CitizensAPI.getNPCRegistry().getNPC((Entity)o).getUniqueId().equals(CitizensAPI.getNPCRegistry().getNPC(this.entity).getUniqueId())) {
         return 0;
      } else {
         return this.entity.equals(o) ? 0 : 1;
      }
   }

   @Override
   public Entity getEntity() {
      return this.entity;
   }

   @Override
   public String getName() {
      if (CitizensAPI.getNPCRegistry().isNPC(this.entity)) {
         return CitizensAPI.getNPCRegistry().getNPC(this.entity).getName();
      } else {
         return this.entity instanceof Player ? ((Player)this.entity).getName() : this.entity.getType().name().replace("_", " ");
      }
   }

   private void talk(NPC npc, String message) {
      if (this.entity instanceof Player && !CitizensAPI.getNPCRegistry().isNPC(this.entity)) {
         Messaging.sendWithNPC(this.entity, message, npc);
      }
   }

   @Override
   public void talkNear(SpeechContext context, String text, VocalChord vocalChord) {
      SpeechBystanderEvent event = new SpeechBystanderEvent(this, context, text, vocalChord);
      Bukkit.getServer().getPluginManager().callEvent(event);
      if (!event.isCancelled()) {
         NPC npc = CitizensAPI.getNPCRegistry().getNPC(event.getContext().getTalker().getEntity());
         this.talk(npc, event.getMessage());
      }
   }

   @Override
   public void talkTo(SpeechContext context, String text, VocalChord vocalChord) {
      SpeechTargetedEvent event = new SpeechTargetedEvent(this, context, text, vocalChord);
      Bukkit.getServer().getPluginManager().callEvent(event);
      if (!event.isCancelled()) {
         NPC npc = CitizensAPI.getNPCRegistry().getNPC(event.getContext().getTalker().getEntity());
         this.talk(npc, event.getMessage());
      }
   }
}
