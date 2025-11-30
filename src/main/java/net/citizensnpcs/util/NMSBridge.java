package net.citizensnpcs.util;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.GameProfileRepository;
import java.util.Collection;
import java.util.List;
import net.citizensnpcs.api.ai.NavigatorParameters;
import net.citizensnpcs.api.command.CommandManager;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.npc.BlockBreaker;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.util.BoundingBox;
import net.citizensnpcs.npc.ai.MCNavigationStrategy;
import net.citizensnpcs.npc.ai.MCTargetStrategy;
import net.citizensnpcs.npc.skin.SkinnableEntity;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Ocelot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wither;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;

public interface NMSBridge {
   boolean addEntityToWorld(Entity var1, SpawnReason var2);

   void addOrRemoveFromPlayerList(Entity var1, boolean var2);

   void attack(LivingEntity var1, LivingEntity var2);

   GameProfile fillProfileProperties(GameProfile var1, boolean var2) throws Throwable;

   BlockBreaker getBlockBreaker(Entity var1, Block var2, BlockBreaker.BlockBreakerConfiguration var3);

   Object getBossBar(Entity var1);

   BoundingBox getBoundingBox(Entity var1);

   BoundingBox getCollisionBox(Block var1);

   GameProfileRepository getGameProfileRepository();

   float getHeadYaw(Entity var1);

   double getHeight(Entity var1);

   float getHorizontalMovement(Entity var1);

   NPC getNPC(Entity var1);

   List<Entity> getPassengers(Entity var1);

   GameProfile getProfile(SkullMeta var1);

   String getSound(String var1) throws CommandException;

   float getSpeedFor(NPC var1);

   float getStepHeight(Entity var1);

   MCTargetStrategy.TargetNavigator getTargetNavigator(Entity var1, Entity var2, NavigatorParameters var3);

   MCNavigationStrategy.MCNavigator getTargetNavigator(Entity var1, Iterable<Vector> var2, NavigatorParameters var3);

   MCNavigationStrategy.MCNavigator getTargetNavigator(Entity var1, Location var2, NavigatorParameters var3);

   Entity getVehicle(Entity var1);

   float getVerticalMovement(Entity var1);

   double getWidth(Entity var1);

   float getYaw(Entity var1);

   boolean isOnGround(Entity var1);

   boolean isValid(Entity var1);

   void load(CommandManager var1);

   void loadPlugins();

   void look(Entity var1, Entity var2);

   void look(Entity var1, float var2, float var3);

   void look(Entity var1, Location var2, boolean var3, boolean var4);

   void mount(Entity var1, Entity var2);

   void openHorseScreen(Tameable var1, Player var2);

   void playAnimation(PlayerAnimation var1, Player var2, int var3);

   void playerTick(Player var1);

   void registerEntityClass(Class<?> var1);

   void remove(Entity var1);

   void removeFromServerPlayerList(Player var1);

   void removeFromWorld(Entity var1);

   void removeHookIfNecessary(NPCRegistry var1, FishHook var2);

   void replaceTrackerEntry(Player var1);

   void sendPositionUpdate(Player var1, Entity var2, Location var3);

   void sendTabListAdd(Player var1, Player var2);

   void sendTabListRemove(Player var1, Collection<? extends SkinnableEntity> var2);

   void sendTabListRemove(Player var1, Player var2);

   void sendTeamPacket(Player var1, Team var2, int var3);

   void setBodyYaw(Entity var1, float var2);

   void setDestination(Entity var1, double var2, double var4, double var6, float var8);

   void setEndermanAngry(Enderman var1, boolean var2);

   void setHeadYaw(Entity var1, float var2);

   void setKnockbackResistance(LivingEntity var1, double var2);

   void setLyingDown(Entity var1, boolean var2);

   void setNavigationTarget(Entity var1, Entity var2, float var3);

   void setNoGravity(Entity var1, boolean var2);

   void setPandaSitting(Entity var1, boolean var2);

   void setPeekShulker(Entity var1, int var2);

   void setPolarBearRearing(Entity var1, boolean var2);

   void setProfile(SkullMeta var1, GameProfile var2);

   void setShouldJump(Entity var1);

   void setSitting(Ocelot var1, boolean var2);

   void setSitting(Tameable var1, boolean var2);

   void setStepHeight(Entity var1, float var2);

   void setTeamNameTagVisible(Team var1, boolean var2);

   void setVerticalMovement(Entity var1, double var2);

   void setWitherCharged(Wither var1, boolean var2);

   boolean shouldJump(Entity var1);

   void shutdown();

   boolean tick(Entity var1);

   void trySwim(Entity var1);

   void trySwim(Entity var1, float var2);

   void updateNavigationWorld(Entity var1, World var2);

   void updatePathfindingRange(NPC var1, float var2);
}
