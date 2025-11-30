package net.citizensnpcs.api.npc;

import java.util.UUID;
import net.citizensnpcs.api.ai.GoalController;
import net.citizensnpcs.api.ai.Navigator;
import net.citizensnpcs.api.ai.speech.SpeechController;
import net.citizensnpcs.api.astar.Agent;
import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.event.SpawnReason;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.util.DataKey;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

public interface NPC extends Agent, Cloneable {
   String ALWAYS_USE_NAME_HOLOGRAM_METADATA = "always-use-name-hologram";
   String AMBIENT_SOUND_METADATA = "ambient-sound";
   String COLLIDABLE_METADATA = "collidable";
   String DAMAGE_OTHERS_METADATA = "damage-others";
   String DEATH_SOUND_METADATA = "death-sound";
   String DEFAULT_PROTECTED_METADATA = "protected";
   String DISABLE_DEFAULT_STUCK_ACTION_METADATA = "disable-default-stuck-action";
   String DROPS_ITEMS_METADATA = "drops-items";
   String FLYABLE_METADATA = "flyable";
   String GLOWING_COLOR_METADATA = "glowing-color";
   String GLOWING_METADATA = "glowing";
   String HURT_SOUND_METADATA = "hurt-sound";
   String ITEM_DATA_METADATA = "item-type-data";
   String ITEM_ID_METADATA = "item-type-id";
   String LEASH_PROTECTED_METADATA = "protected-leash";
   String MINECART_ITEM_DATA_METADATA = "minecart-item-data";
   String MINECART_ITEM_METADATA = "minecart-item-name";
   String MINECART_OFFSET_METADATA = "minecart-item-offset";
   String NAMEPLATE_VISIBLE_METADATA = "nameplate-visible";
   String PATHFINDER_OPEN_DOORS_METADATA = "pathfinder-open-doors";
   @Deprecated
   String PLAYER_SKIN_TEXTURE_PROPERTIES_METADATA = "player-skin-textures";
   @Deprecated
   String PLAYER_SKIN_TEXTURE_PROPERTIES_SIGN_METADATA = "player-skin-signature";
   @Deprecated
   String PLAYER_SKIN_USE_LATEST = "player-skin-use-latest-skin";
   @Deprecated
   String PLAYER_SKIN_UUID_METADATA = "player-skin-name";
   String RESPAWN_DELAY_METADATA = "respawn-delay";
   String SCOREBOARD_FAKE_TEAM_NAME_METADATA = "fake-scoreboard-team-name";
   String SHOULD_SAVE_METADATA = "should-save";
   String SILENT_METADATA = "silent-sounds";
   String SWIMMING_METADATA = "swim";
   String TARGETABLE_METADATA = "protected-target";
   String USE_MINECRAFT_AI_METADATA = "minecraft-ai";

   void addTrait(Class<? extends Trait> var1);

   void addTrait(Trait var1);

   NPC clone();

   NPC copy();

   MetadataStore data();

   boolean despawn();

   boolean despawn(DespawnReason var1);

   void destroy();

   void destroy(CommandSender var1);

   void faceLocation(Location var1);

   BlockBreaker getBlockBreaker(Block var1, BlockBreaker.BlockBreakerConfiguration var2);

   GoalController getDefaultGoalController();

   SpeechController getDefaultSpeechController();

   Entity getEntity();

   String getFullName();

   int getId();

   String getName();

   Navigator getNavigator();

   <T extends Trait> T getOrAddTrait(Class<T> var1);

   NPCRegistry getOwningRegistry();

   Location getStoredLocation();

   @Deprecated
   <T extends Trait> T getTrait(Class<T> var1);

   <T extends Trait> T getTraitNullable(Class<T> var1);

   Iterable<Trait> getTraits();

   UUID getUniqueId();

   boolean hasTrait(Class<? extends Trait> var1);

   boolean isFlyable();

   boolean isProtected();

   boolean isSpawned();

   void load(DataKey var1);

   void removeTrait(Class<? extends Trait> var1);

   boolean requiresNameHologram();

   void save(DataKey var1);

   void setAlwaysUseNameHologram(boolean var1);

   void setBukkitEntityType(EntityType var1);

   void setFlyable(boolean var1);

   void setName(String var1);

   void setProtected(boolean var1);

   void setUseMinecraftAI(boolean var1);

   boolean spawn(Location var1);

   boolean spawn(Location var1, SpawnReason var2);

   void teleport(Location var1, TeleportCause var2);

   boolean useMinecraftAI();
}
