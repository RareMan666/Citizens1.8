package net.citizensnpcs.util;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.GameProfileRepository;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.List;
import net.citizensnpcs.api.ai.NavigatorParameters;
import net.citizensnpcs.api.command.CommandManager;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.npc.BlockBreaker;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.util.BoundingBox;
import net.citizensnpcs.api.util.Messaging;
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

public class NMS {
   private static NMSBridge BRIDGE;
   private static Lookup LOOKUP = MethodHandles.lookup();
   private static Field MODIFIERS_FIELD = getField(Field.class, "modifiers", false);
   private static Object UNSAFE;
   private static MethodHandle UNSAFE_FIELD_OFFSET;
   private static MethodHandle UNSAFE_PUT_OBJECT;
   private static MethodHandle UNSAFE_STATIC_FIELD_OFFSET;

   private NMS() {
   }

   public static boolean addEntityToWorld(Entity entity, SpawnReason custom) {
      return BRIDGE.addEntityToWorld(entity, custom);
   }

   public static void addOrRemoveFromPlayerList(Entity entity, boolean remove) {
      BRIDGE.addOrRemoveFromPlayerList(entity, remove);
   }

   public static void attack(LivingEntity attacker, LivingEntity bukkitTarget) {
      BRIDGE.attack(attacker, bukkitTarget);
   }

   public static GameProfile fillProfileProperties(GameProfile profile, boolean requireSecure) throws Throwable {
      return BRIDGE.fillProfileProperties(profile, requireSecure);
   }

   public static BlockBreaker getBlockBreaker(Entity entity, Block targetBlock, BlockBreaker.BlockBreakerConfiguration config) {
      return BRIDGE.getBlockBreaker(entity, targetBlock, config);
   }

   public static Object getBossBar(Entity entity) {
      return BRIDGE.getBossBar(entity);
   }

   public static BoundingBox getBoundingBox(Entity handle) {
      return BRIDGE.getBoundingBox(handle);
   }

   public static BoundingBox getCollisionBox(Block block) {
      return BRIDGE.getCollisionBox(block).add(block.getX(), block.getY(), block.getZ());
   }

   public static Field getField(Class<?> clazz, String field) {
      return getField(clazz, field, true);
   }

   public static Field getField(Class<?> clazz, String field, boolean log) {
      if (clazz == null) {
         return null;
      } else {
         Field f = null;

         try {
            f = clazz.getDeclaredField(field);
            f.setAccessible(true);
            return f;
         } catch (Exception var5) {
            if (log) {
               Messaging.logTr("citizens.nms-errors.getting-field", field, var5.getLocalizedMessage());
            }

            return null;
         }
      }
   }

   public static MethodHandle getFinalSetter(Class<?> clazz, String field) {
      return getFinalSetter(clazz, field, true);
   }

   public static MethodHandle getFinalSetter(Class<?> clazz, String field, boolean log) {
      if (MODIFIERS_FIELD != null) {
         Field f = getField(clazz, field, log);
         if (f == null) {
            return null;
         } else {
            try {
               MODIFIERS_FIELD.setInt(f, f.getModifiers() & -17);
            } catch (Exception var8) {
               if (log) {
                  Messaging.logTr("citizens.nms-errors.getting-field", field, var8.getLocalizedMessage());
               }

               return null;
            }

            try {
               return LOOKUP.unreflectSetter(f);
            } catch (Exception var7) {
               if (log) {
                  Messaging.logTr("citizens.nms-errors.getting-field", field, var7.getLocalizedMessage());
               }

               return null;
            }
         }
      } else {
         if (UNSAFE == null) {
            try {
               UNSAFE = getField(Class.forName("sun.misc.Unsafe"), "theUnsafe").get(null);
            } catch (Exception var10) {
               var10.printStackTrace();
               if (log) {
                  Messaging.logTr("citizens.nms-errors.getting-field", field, var10.getLocalizedMessage());
               }

               return null;
            }

            UNSAFE_STATIC_FIELD_OFFSET = getMethodHandle(UNSAFE.getClass(), "staticFieldOffset", true, Field.class).bindTo(UNSAFE);
            UNSAFE_FIELD_OFFSET = getMethodHandle(UNSAFE.getClass(), "objectFieldOffset", true, Field.class).bindTo(UNSAFE);
            UNSAFE_PUT_OBJECT = getMethodHandle(UNSAFE.getClass(), "putObject", true, Object.class, long.class, Object.class).bindTo(UNSAFE);
         }

         Field f = getField(clazz, field, log);
         if (f == null) {
            return null;
         } else {
            try {
               boolean isStatic = Modifier.isStatic(f.getModifiers());
               long offset = (Long)(isStatic ? (Object)UNSAFE_STATIC_FIELD_OFFSET.invoke((Field)f) : (Object)UNSAFE_FIELD_OFFSET.invoke((Field)f));
               return isStatic
                  ? MethodHandles.insertArguments(UNSAFE_PUT_OBJECT, 0, clazz, offset)
                  : MethodHandles.insertArguments(UNSAFE_PUT_OBJECT, 1, offset);
            } catch (Throwable var9) {
               var9.printStackTrace();
               if (log) {
                  Messaging.logTr("citizens.nms-errors.getting-field", field, var9.getLocalizedMessage());
               }

               return null;
            }
         }
      }
   }

   public static GameProfileRepository getGameProfileRepository() {
      return BRIDGE.getGameProfileRepository();
   }

   public static MethodHandle getGetter(Class<?> clazz, String name) {
      return getGetter(clazz, name, true);
   }

   public static MethodHandle getGetter(Class<?> clazz, String name, boolean log) {
      try {
         return LOOKUP.unreflectGetter(getField(clazz, name, log));
      } catch (Exception var4) {
         if (log) {
            Messaging.logTr("citizens.nms-errors.getting-field", name, var4.getLocalizedMessage());
         }

         return null;
      }
   }

   public static float getHeadYaw(Entity entity) {
      return BRIDGE.getHeadYaw(entity);
   }

   public static double getHeight(Entity entity) {
      return BRIDGE.getHeight(entity);
   }

   public static float getHorizontalMovement(Entity bukkitEntity) {
      return BRIDGE.getHorizontalMovement(bukkitEntity);
   }

   public static Method getMethod(Class<?> clazz, String method, boolean log, Class<?>... params) {
      if (clazz == null) {
         return null;
      } else {
         Method f = null;

         try {
            f = clazz.getDeclaredMethod(method, params);
            f.setAccessible(true);
         } catch (Exception var6) {
            if (log) {
               Messaging.logTr("citizens.nms-errors.getting-method", method, var6.getLocalizedMessage());
            }
         }

         return f;
      }
   }

   public static MethodHandle getMethodHandle(Class<?> clazz, String method, boolean log, Class<?>... params) {
      if (clazz == null) {
         return null;
      } else {
         try {
            return LOOKUP.unreflect(getMethod(clazz, method, log, params));
         } catch (Exception var5) {
            if (log) {
               Messaging.logTr("citizens.nms-errors.getting-method", method, var5.getLocalizedMessage());
            }

            return null;
         }
      }
   }

   public static NPC getNPC(Entity entity) {
      return BRIDGE.getNPC(entity);
   }

   public static List<Entity> getPassengers(Entity entity) {
      return BRIDGE.getPassengers(entity);
   }

   public static GameProfile getProfile(SkullMeta meta) {
      return BRIDGE.getProfile(meta);
   }

   public static MethodHandle getSetter(Class<?> clazz, String name) {
      return getSetter(clazz, name, true);
   }

   public static MethodHandle getSetter(Class<?> clazz, String name, boolean log) {
      try {
         return LOOKUP.unreflectSetter(getField(clazz, name, log));
      } catch (Exception var4) {
         if (log) {
            Messaging.logTr("citizens.nms-errors.getting-field", name, var4.getLocalizedMessage());
         }

         return null;
      }
   }

   public static String getSound(String flag) throws CommandException {
      return BRIDGE.getSound(flag);
   }

   public static float getSpeedFor(NPC npc) {
      return BRIDGE.getSpeedFor(npc);
   }

   public static float getStepHeight(Entity entity) {
      return BRIDGE.getStepHeight(entity);
   }

   public static MCNavigationStrategy.MCNavigator getTargetNavigator(Entity entity, Iterable<Vector> dest, NavigatorParameters params) {
      return BRIDGE.getTargetNavigator(entity, dest, params);
   }

   public static MCNavigationStrategy.MCNavigator getTargetNavigator(Entity entity, Location dest, NavigatorParameters params) {
      return BRIDGE.getTargetNavigator(entity, dest, params);
   }

   public static MCTargetStrategy.TargetNavigator getTargetNavigator(Entity entity, Entity target, NavigatorParameters parameters) {
      return BRIDGE.getTargetNavigator(entity, target, parameters);
   }

   public static Entity getVehicle(Entity entity) {
      return BRIDGE.getVehicle(entity);
   }

   public static float getVerticalMovement(Entity bukkitEntity) {
      return BRIDGE.getVerticalMovement(bukkitEntity);
   }

   public static double getWidth(Entity entity) {
      return BRIDGE.getWidth(entity);
   }

   public static float getYaw(Entity entity) {
      return BRIDGE.getYaw(entity);
   }

   public static boolean isOnGround(Entity entity) {
      return BRIDGE.isOnGround(entity);
   }

   public static boolean isValid(Entity entity) {
      return BRIDGE.isValid(entity);
   }

   public static void load(CommandManager commands) {
      BRIDGE.load(commands);
   }

   public static void loadBridge(String rev) throws Exception {
      BRIDGE = (NMSBridge)Class.forName("net.citizensnpcs.nms.v" + rev + ".util.NMSImpl").getConstructor().newInstance();
   }

   public static void loadPlugins() {
      BRIDGE.loadPlugins();
   }

   public static void look(Entity entity, float yaw, float pitch) {
      BRIDGE.look(entity, yaw, pitch);
   }

   public static void look(Entity entity, Location to, boolean headOnly, boolean immediate) {
      BRIDGE.look(entity, to, headOnly, immediate);
   }

   public static void look(Entity bhandle, Entity btarget) {
      BRIDGE.look(bhandle, btarget);
   }

   public static void mount(Entity entity, Entity passenger) {
      BRIDGE.mount(entity, passenger);
   }

   public static void openHorseScreen(Tameable horse, Player equipper) {
      BRIDGE.openHorseScreen(horse, equipper);
   }

   public static void playAnimation(PlayerAnimation animation, Player player, int radius) {
      BRIDGE.playAnimation(animation, player, radius);
   }

   public static void playerTick(Player entity) {
      BRIDGE.playerTick(entity);
   }

   public static void registerEntityClass(Class<?> clazz) {
      BRIDGE.registerEntityClass(clazz);
   }

   public static void remove(Entity entity) {
      BRIDGE.remove(entity);
   }

   public static void removeFromServerPlayerList(Player player) {
      BRIDGE.removeFromServerPlayerList(player);
   }

   public static void removeFromWorld(Entity entity) {
      BRIDGE.removeFromWorld(entity);
   }

   public static void removeHookIfNecessary(NPCRegistry npcRegistry, FishHook entity) {
      BRIDGE.removeHookIfNecessary(npcRegistry, entity);
   }

   public static void replaceTrackerEntry(Player player) {
      BRIDGE.replaceTrackerEntry(player);
   }

   public static void sendPositionUpdate(Player excluding, Entity from, Location storedLocation) {
      BRIDGE.sendPositionUpdate(excluding, from, storedLocation);
   }

   public static void sendTabListAdd(Player recipient, Player listPlayer) {
      BRIDGE.sendTabListAdd(recipient, listPlayer);
   }

   public static void sendTabListRemove(Player recipient, Collection<? extends SkinnableEntity> skinnableNPCs) {
      BRIDGE.sendTabListRemove(recipient, skinnableNPCs);
   }

   public static void sendTabListRemove(Player recipient, Player listPlayer) {
      BRIDGE.sendTabListRemove(recipient, listPlayer);
   }

   public static void sendTeamPacket(Player recipient, Team team, int mode) {
      BRIDGE.sendTeamPacket(recipient, team, mode);
   }

   public static void setBodyYaw(Entity entity, float yaw) {
      BRIDGE.setBodyYaw(entity, yaw);
   }

   public static void setDestination(Entity entity, double x, double y, double z, float speed) {
      BRIDGE.setDestination(entity, x, y, z, speed);
   }

   public static void setEndermanAngry(Enderman enderman, boolean angry) {
      BRIDGE.setEndermanAngry(enderman, angry);
   }

   public static void setHeadYaw(Entity entity, float yaw) {
      BRIDGE.setHeadYaw(entity, yaw);
   }

   public static void setKnockbackResistance(LivingEntity entity, double d) {
      BRIDGE.setKnockbackResistance(entity, d);
   }

   public static void setLyingDown(Entity cat, boolean lying) {
      BRIDGE.setLyingDown(cat, lying);
   }

   public static void setNavigationTarget(Entity handle, Entity target, float speed) {
      BRIDGE.setNavigationTarget(handle, target, speed);
   }

   public static void setNoGravity(Entity entity, boolean enabled) {
      BRIDGE.setNoGravity(entity, enabled);
   }

   public static void setPandaSitting(Entity entity, boolean sitting) {
      BRIDGE.setPandaSitting(entity, sitting);
   }

   public static void setPeekShulker(Entity entity, int peek) {
      if (!entity.getType().name().equals("SHULKER")) {
         throw new IllegalArgumentException("entity must be a shulker");
      } else {
         BRIDGE.setPeekShulker(entity, peek);
      }
   }

   public static void setPolarBearRearing(Entity entity, boolean rearing) {
      BRIDGE.setPolarBearRearing(entity, rearing);
   }

   public static void setProfile(SkullMeta meta, GameProfile profile) {
      BRIDGE.setProfile(meta, profile);
   }

   public static void setShouldJump(Entity entity) {
      BRIDGE.setShouldJump(entity);
   }

   public static void setSitting(Ocelot ocelot, boolean sitting) {
      BRIDGE.setSitting(ocelot, sitting);
   }

   public static void setSitting(Tameable tameable, boolean sitting) {
      BRIDGE.setSitting(tameable, sitting);
   }

   public static void setStepHeight(Entity entity, float height) {
      BRIDGE.setStepHeight(entity, height);
   }

   public static void setTeamNameTagVisible(Team team, boolean visible) {
      BRIDGE.setTeamNameTagVisible(team, visible);
   }

   public static void setVerticalMovement(Entity bukkitEntity, double d) {
      BRIDGE.setVerticalMovement(bukkitEntity, d);
   }

   public static void setWitherCharged(Wither wither, boolean charged) {
      BRIDGE.setWitherCharged(wither, charged);
   }

   public static boolean shouldJump(Entity entity) {
      return BRIDGE.shouldJump(entity);
   }

   public static void shutdown() {
      BRIDGE.shutdown();
   }

   public static boolean tick(Entity next) {
      return BRIDGE.tick(next);
   }

   public static void trySwim(Entity entity) {
      BRIDGE.trySwim(entity);
   }

   public static void trySwim(Entity entity, float power) {
      BRIDGE.trySwim(entity, power);
   }

   public static void updateNavigationWorld(Entity entity, World world) {
      BRIDGE.updateNavigationWorld(entity, world);
   }

   public static void updatePathfindingRange(NPC npc, float pathfindingRange) {
      BRIDGE.updatePathfindingRange(npc, pathfindingRange);
   }
}
