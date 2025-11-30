package net.citizensnpcs.trait.waypoint.triggers;

import net.citizensnpcs.api.util.Messaging;
import org.bukkit.conversations.ConversationContext;
import org.bukkit.conversations.NumericPrompt;
import org.bukkit.conversations.Prompt;

public class DelayTriggerPrompt extends NumericPrompt implements WaypointTriggerPrompt {
   protected Prompt acceptValidatedInput(ConversationContext context, Number input) {
      int delay = Math.max(input.intValue(), 0);
      context.setSessionData("created-trigger", new DelayTrigger(delay));
      return (Prompt)context.getSessionData("return-to");
   }

   @Override
   public WaypointTrigger createFromShortInput(ConversationContext context, String input) {
      try {
         int delay = Math.max(Integer.parseInt(input), 0);
         return new DelayTrigger(delay);
      } catch (NumberFormatException var4) {
         return null;
      }
   }

   public String getPromptText(ConversationContext context) {
      return Messaging.tr("citizens.editors.waypoints.triggers.delay.prompt");
   }
}
