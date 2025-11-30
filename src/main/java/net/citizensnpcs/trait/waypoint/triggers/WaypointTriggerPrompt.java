package net.citizensnpcs.trait.waypoint.triggers;

import org.bukkit.conversations.ConversationContext;
import org.bukkit.conversations.Prompt;

public interface WaypointTriggerPrompt extends Prompt {
   String CREATED_TRIGGER_KEY = "created-trigger";
   String RETURN_PROMPT_KEY = "return-to";

   WaypointTrigger createFromShortInput(ConversationContext var1, String var2);
}
