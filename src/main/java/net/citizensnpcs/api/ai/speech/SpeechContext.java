package net.citizensnpcs.api.ai.speech;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

public class SpeechContext implements Iterable<Talkable> {
   private String message;
   private List<Talkable> recipients = Collections.emptyList();
   private Talkable talker = null;

   public SpeechContext() {
   }

   public SpeechContext(NPC talker, String message) {
      if (talker != null) {
         this.setTalker(talker.getEntity());
      }

      this.message = message;
   }

   public SpeechContext(NPC talker, String message, LivingEntity recipient) {
      this(talker, message);
      if (recipient != null) {
         this.addRecipient(recipient);
      }
   }

   public SpeechContext(String message) {
      this.message = message;
   }

   public SpeechContext(String message, LivingEntity recipient) {
      this.message = message;
      if (recipient != null) {
         this.addRecipient(recipient);
      }
   }

   public SpeechContext addRecipient(Entity entity) {
      if (this.recipients.isEmpty()) {
         this.recipients = new ArrayList<>();
      }

      this.recipients.add(CitizensAPI.getSpeechFactory().newTalkableEntity(entity));
      return this;
   }

   @Deprecated
   public SpeechContext addRecipient(LivingEntity entity) {
      return this.addRecipient((Entity)entity);
   }

   public SpeechContext addRecipients(List<Talkable> talkables) {
      if (this.recipients.isEmpty()) {
         this.recipients = new ArrayList<>();
      }

      this.recipients.addAll(talkables);
      return this;
   }

   public String getMessage() {
      return this.message;
   }

   public Talkable getTalker() {
      return this.talker;
   }

   public boolean hasRecipients() {
      return !this.recipients.isEmpty();
   }

   @Override
   public Iterator<Talkable> iterator() {
      return this.recipients.iterator();
   }

   public void setMessage(String message) {
      this.message = message;
   }

   public void setTalker(Entity entity) {
      this.talker = CitizensAPI.getSpeechFactory().newTalkableEntity(entity);
   }

   @Deprecated
   public void setTalker(LivingEntity entity) {
      this.setTalker((Entity)entity);
   }

   public int size() {
      return this.recipients.size();
   }
}
