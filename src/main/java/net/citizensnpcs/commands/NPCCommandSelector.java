package net.citizensnpcs.commands;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.UUID;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.command.exception.CommandUsageException;
import net.citizensnpcs.api.command.exception.ServerCommandException;
import net.citizensnpcs.api.command.exception.UnhandledCommandException;
import net.citizensnpcs.api.command.exception.WrappedCommandException;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.util.Util;
import org.bukkit.command.CommandSender;
import org.bukkit.conversations.Conversable;
import org.bukkit.conversations.Conversation;
import org.bukkit.conversations.ConversationContext;
import org.bukkit.conversations.ConversationFactory;
import org.bukkit.conversations.NumericPrompt;
import org.bukkit.conversations.Prompt;

public class NPCCommandSelector extends NumericPrompt {
   private final NPCCommandSelector.Callback callback;
   private final List<NPC> choices;

   public NPCCommandSelector(NPCCommandSelector.Callback callback, List<NPC> possible) {
      this.callback = callback;
      this.choices = possible;
   }

   protected Prompt acceptValidatedInput(ConversationContext context, Number input) {
      boolean found = false;

      for (NPC npc : this.choices) {
         if (input.intValue() == npc.getId()) {
            found = true;
            break;
         }
      }

      CommandSender sender = (CommandSender)context.getForWhom();
      if (!found) {
         Messaging.sendErrorTr(sender, "citizens.conversations.selection.invalid-choice", input);
         return this;
      } else {
         NPC toSelect = CitizensAPI.getNPCRegistry().getById(input.intValue());

         try {
            this.callback.run(toSelect);
         } catch (ServerCommandException var7) {
            Messaging.sendTr(sender, "citizens.commands.requirements.must-be-ingame");
         } catch (CommandUsageException var8) {
            Messaging.sendError(sender, var8.getMessage());
            Messaging.sendError(sender, var8.getUsage());
         } catch (UnhandledCommandException var9) {
            var9.printStackTrace();
         } catch (WrappedCommandException var10) {
            var10.getCause().printStackTrace();
         } catch (CommandException var11) {
            Messaging.sendError(sender, Messaging.tryTranslate(var11.getMessage()));
         } catch (NumberFormatException var12) {
            Messaging.sendErrorTr(sender, "citizens.commands.invalid-number");
         }

         return null;
      }
   }

   public String getPromptText(ConversationContext context) {
      String text = Messaging.tr("citizens.editors.selection.start-prompt");

      for (NPC npc : this.choices) {
         text = text + "\n    - " + npc.getId();
      }

      return text;
   }

   public static void start(NPCCommandSelector.Callback callback, Conversable player, List<NPC> possible) {
      Conversation conversation = new ConversationFactory(CitizensAPI.getPlugin())
         .withLocalEcho(false)
         .withEscapeSequence("exit")
         .withModality(false)
         .withFirstPrompt(new NPCCommandSelector(callback, possible))
         .buildConversation(player);
      conversation.begin();
   }

   public static void startWithCallback(NPCCommandSelector.Callback callback, NPCRegistry npcRegistry, CommandSender sender, CommandContext args, String raw) throws CommandException {
      try {
         UUID uuid = UUID.fromString(raw);
         callback.run(npcRegistry.getByUniqueIdGlobal(uuid));
      } catch (IllegalArgumentException var13) {
         try {
            int id = Integer.parseInt(raw);
            callback.run(npcRegistry.getById(id));
         } catch (NumberFormatException var12) {
            String name = args.getString(1);
            List<NPC> possible = Lists.newArrayList();
            double range = -1.0;
            if (args.hasValueFlag("r")) {
               range = Math.abs(args.getFlagDouble("r"));
            }

            for (NPC test : npcRegistry) {
               if (test.getName().equalsIgnoreCase(name)
                  && (!(range > 0.0) || !test.isSpawned() || Util.locationWithinRange(args.getSenderLocation(), test.getEntity().getLocation(), range))) {
                  possible.add(test);
               }
            }

            if (possible.size() == 1) {
               callback.run(possible.get(0));
            } else if (possible.size() > 1) {
               start(callback, (Conversable)sender, possible);
               return;
            }
         }
      }
   }

   public interface Callback {
      void run(NPC var1) throws CommandException;
   }
}
