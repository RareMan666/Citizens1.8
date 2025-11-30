package net.citizensnpcs.npc.ai.speech;

import com.google.common.base.Preconditions;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.citizensnpcs.api.ai.speech.SpeechFactory;
import net.citizensnpcs.api.ai.speech.Talkable;
import net.citizensnpcs.api.ai.speech.VocalChord;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

public class CitizensSpeechFactory implements SpeechFactory {
   Map<String, Class<? extends VocalChord>> registered = new HashMap<>();

   @Override
   public VocalChord getVocalChord(Class<? extends VocalChord> clazz) {
      Preconditions.checkNotNull(clazz, "class cannot be null");

      try {
         return clazz.newInstance();
      } catch (InstantiationException var3) {
         var3.printStackTrace();
      } catch (IllegalAccessException var4) {
         var4.printStackTrace();
      }

      return null;
   }

   @Override
   public VocalChord getVocalChord(String name) {
      Preconditions.checkNotNull(name, "name cannot be null");
      if (this.isRegistered(name)) {
         try {
            return this.registered.get(name.toLowerCase()).newInstance();
         } catch (InstantiationException var3) {
            var3.printStackTrace();
         } catch (IllegalAccessException var4) {
            var4.printStackTrace();
         }
      }

      return null;
   }

   @Override
   public String getVocalChordName(Class<? extends VocalChord> clazz) {
      for (Entry<String, Class<? extends VocalChord>> vocalChord : this.registered.entrySet()) {
         if (vocalChord.getValue() == clazz) {
            return vocalChord.getKey();
         }
      }

      return null;
   }

   @Override
   public boolean isRegistered(String name) {
      Preconditions.checkNotNull(name, "name cannot be null");
      return this.registered.containsKey(name.toLowerCase());
   }

   @Override
   public Talkable newTalkableEntity(Entity entity) {
      return entity == null ? null : new TalkableEntity(entity);
   }

   @Override
   public Talkable newTalkableEntity(LivingEntity entity) {
      return this.newTalkableEntity((Entity)entity);
   }

   @Override
   public void register(Class<? extends VocalChord> clazz, String name) {
      Preconditions.checkNotNull(name, "info cannot be null");
      Preconditions.checkNotNull(clazz, "vocalchord cannot be null");
      if (this.registered.containsKey(name.toLowerCase())) {
         throw new IllegalArgumentException("vocalchord name already registered");
      } else {
         this.registered.put(name.toLowerCase(), clazz);
      }
   }
}
