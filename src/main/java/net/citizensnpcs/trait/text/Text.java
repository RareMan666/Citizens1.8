package net.citizensnpcs.trait.text;

import com.google.common.collect.Maps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.speech.SpeechContext;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.exception.NPCLoadException;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.api.util.Paginator;
import net.citizensnpcs.editor.Editor;
import net.citizensnpcs.trait.Toggleable;
import net.citizensnpcs.util.Util;
import org.bukkit.GameMode;
import org.bukkit.conversations.Conversation;
import org.bukkit.conversations.ConversationAbandonedEvent;
import org.bukkit.conversations.ConversationAbandonedListener;
import org.bukkit.conversations.ConversationFactory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

@TraitName("text")
public class Text extends Trait implements Runnable, Toggleable, Listener, ConversationAbandonedListener {
   private final Map<UUID, Long> cooldowns = Maps.newHashMap();
   private int currentIndex;
   private int delay = -1;
   private String itemInHandPattern = "default";
   private final Plugin plugin;
   private boolean randomTalker = Settings.Setting.DEFAULT_RANDOM_TALKER.asBoolean();
   private double range = Settings.Setting.DEFAULT_TALK_CLOSE_RANGE.asDouble();
   private boolean realisticLooker = Settings.Setting.DEFAULT_REALISTIC_LOOKING.asBoolean();
   private boolean talkClose = Settings.Setting.DEFAULT_TALK_CLOSE.asBoolean();
   private final List<String> text = new ArrayList<>();
   private static Random RANDOM = Util.getFastRandom();

   public Text() {
      super("text");
      this.plugin = CitizensAPI.getPlugin();
   }

   public void add(String string) {
      this.text.add(string);
   }

   public void conversationAbandoned(ConversationAbandonedEvent event) {
   }

   public void edit(int index, String newText) {
      this.text.set(index, newText);
   }

   public Editor getEditor(final Player player) {
      final Conversation conversation = new ConversationFactory(this.plugin)
         .addConversationAbandonedListener(this)
         .withLocalEcho(false)
         .withEscapeSequence("/npc text")
         .withEscapeSequence("exit")
         .withModality(false)
         .withFirstPrompt(new TextStartPrompt(this))
         .buildConversation(player);
      return new Editor() {
         @Override
         public void begin() {
            Messaging.sendTr(player, "citizens.editors.text.begin");
            conversation.begin();
         }

         @Override
         public void end() {
            Messaging.sendTr(player, "citizens.editors.text.end");
            conversation.abandon();
         }
      };
   }

   public boolean hasIndex(int index) {
      return index >= 0 && this.text.size() > index;
   }

   @Override
   public void load(DataKey key) throws NPCLoadException {
      this.text.clear();

      for (DataKey sub : key.getIntegerSubKeys()) {
         this.text.add(sub.getString(""));
      }

      for (DataKey sub : key.getRelative("text").getIntegerSubKeys()) {
         this.text.add(sub.getString(""));
      }

      if (this.text.isEmpty()) {
         this.populateDefaultText();
      }

      this.talkClose = key.getBoolean("talk-close", this.talkClose);
      this.realisticLooker = key.getBoolean("realistic-looking", this.realisticLooker);
      this.randomTalker = key.getBoolean("random-talker", this.randomTalker);
      this.range = key.getDouble("range", this.range);
      this.delay = key.getInt("delay", this.delay);
      this.itemInHandPattern = key.getString("talkitem", this.itemInHandPattern);
   }

   @EventHandler
   private void onRightClick(NPCRightClickEvent event) {
      if (event.getNPC().equals(this.npc)) {
         String localPattern = this.itemInHandPattern.equals("default") ? Settings.Setting.TALK_ITEM.asString() : this.itemInHandPattern;
         if (Util.matchesItemInHand(event.getClicker(), localPattern) && !this.shouldTalkClose()) {
            this.sendText(event.getClicker());
            event.setCancelled(true);
         }
      }
   }

   private void populateDefaultText() {
      this.text.addAll(Settings.Setting.DEFAULT_TEXT.asList());
   }

   public void remove(int index) {
      this.text.remove(index);
   }

   @Override
   public void run() {
      if (this.talkClose && this.npc.isSpawned()) {
         for (Entity search : this.npc.getEntity().getNearbyEntities(this.range, this.range, this.range)) {
            if (search instanceof Player && ((Player)search).getGameMode() != GameMode.SPECTATOR) {
               Player player = (Player)search;
               Long cooldown = this.cooldowns.get(player.getUniqueId());
               if (cooldown != null) {
                  if (System.currentTimeMillis() < cooldown) {
                     return;
                  }

                  this.cooldowns.remove(player.getUniqueId());
               }

               this.sendText(player);
               int secondsDelta = this.delay != -1
                  ? this.delay
                  : RANDOM.nextInt(Settings.Setting.TALK_CLOSE_MAXIMUM_COOLDOWN.asInt()) + Settings.Setting.TALK_CLOSE_MINIMUM_COOLDOWN.asInt();
               if (secondsDelta <= 0) {
                  return;
               }

               long millisecondsDelta = TimeUnit.MILLISECONDS.convert(secondsDelta, TimeUnit.SECONDS);
               this.cooldowns.put(player.getUniqueId(), System.currentTimeMillis() + millisecondsDelta);
            }
         }
      }
   }

   @Override
   public void save(DataKey key) {
      key.setInt("delay", this.delay);
      key.setBoolean("talk-close", this.talkClose);
      key.setBoolean("random-talker", this.randomTalker);
      key.setBoolean("realistic-looking", this.realisticLooker);
      key.setDouble("range", this.range);
      key.setString("talkitem", this.itemInHandPattern);

      for (int i = 0; i < 100; i++) {
         key.removeKey(String.valueOf(i));
      }

      key.removeKey("text");

      for (int i = 0; i < this.text.size(); i++) {
         key.setString("text." + String.valueOf(i), this.text.get(i));
      }
   }

   boolean sendPage(Player player, int page) {
      Paginator paginator = new Paginator().header(this.npc.getName() + "'s Text Entries");

      for (int i = 0; i < this.text.size(); i++) {
         paginator.addLine("<a>" + i + " <7>- <e>" + this.text.get(i));
      }

      return paginator.sendPage(player, page);
   }

   private boolean sendText(Player player) {
      if (this.text.size() == 0) {
         return false;
      } else {
         int index = 0;
         if (this.randomTalker) {
            index = RANDOM.nextInt(this.text.size());
         } else {
            if (this.currentIndex > this.text.size() - 1) {
               this.currentIndex = 0;
            }

            index = this.currentIndex++;
         }

         this.npc.getDefaultSpeechController().speak(new SpeechContext(this.text.get(index), player));
         return true;
      }
   }

   public void setDelay(int delay) {
      this.delay = delay;
   }

   void setItemInHandPattern(String pattern) {
      this.itemInHandPattern = pattern;
   }

   public void setRange(double range) {
      this.range = range;
   }

   boolean shouldTalkClose() {
      return this.talkClose;
   }

   @Override
   public boolean toggle() {
      return this.talkClose = !this.talkClose;
   }

   public boolean toggleRandomTalker() {
      return this.randomTalker = !this.randomTalker;
   }

   public boolean toggleRealisticLooking() {
      return this.realisticLooker = !this.realisticLooker;
   }

   @Override
   public String toString() {
      StringBuilder builder = new StringBuilder();
      builder.append("Text{talk-close=" + this.talkClose + ",text=");

      for (String line : this.text) {
         builder.append(line + ",");
      }

      builder.append("}");
      return builder.toString();
   }
}
