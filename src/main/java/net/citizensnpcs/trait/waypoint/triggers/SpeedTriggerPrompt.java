package net.citizensnpcs.trait.waypoint.triggers;

import net.citizensnpcs.api.util.Messaging;
import org.bukkit.conversations.ConversationContext;
import org.bukkit.conversations.NumericPrompt;
import org.bukkit.conversations.Prompt;

public class SpeedTriggerPrompt extends NumericPrompt implements WaypointTriggerPrompt {
   protected Prompt acceptValidatedInput(ConversationContext context, Number input) {
      float speed = (float)Math.max(input.doubleValue(), 0.0);
      context.setSessionData("created-trigger", new SpeedTrigger(speed));
      return (Prompt)context.getSessionData("return-to");
   }

   @Override
   public WaypointTrigger createFromShortInput(ConversationContext context, String input) {
      try {
         float speed = (float)Math.max(Double.parseDouble(input), 0.0);
         return new SpeedTrigger(speed);
      } catch (NumberFormatException var4) {
         return null;
      }
   }

   public String getPromptText(ConversationContext context) {
      return Messaging.tr("citizens.editors.waypoints.triggers.speed.prompt");
   }
}
