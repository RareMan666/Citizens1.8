package net.citizensnpcs.nms.v1_8_R3.util;

import com.google.common.base.Function;
import com.google.common.base.Preconditions;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.GameProfileRepository;
import com.mojang.authlib.HttpAuthenticationService;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import com.mojang.authlib.yggdrasil.YggdrasilMinecraftSessionService;
import com.mojang.authlib.yggdrasil.response.MinecraftProfilePropertiesResponse;
import com.mojang.util.UUIDTypeAdapter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.SocketAddress;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import io.netty.channel.embedded.EmbeddedChannel;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.ai.NavigatorParameters;
import net.citizensnpcs.api.ai.event.CancelReason;
import net.citizensnpcs.api.command.CommandManager;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.npc.BlockBreaker;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.util.BoundingBox;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.nms.v1_8_R3.entity.BatController;
import net.citizensnpcs.nms.v1_8_R3.entity.BlazeController;
import net.citizensnpcs.nms.v1_8_R3.entity.CaveSpiderController;
import net.citizensnpcs.nms.v1_8_R3.entity.ChickenController;
import net.citizensnpcs.nms.v1_8_R3.entity.CowController;
import net.citizensnpcs.nms.v1_8_R3.entity.CreeperController;
import net.citizensnpcs.nms.v1_8_R3.entity.EnderDragonController;
import net.citizensnpcs.nms.v1_8_R3.entity.EndermanController;
import net.citizensnpcs.nms.v1_8_R3.entity.EndermiteController;
import net.citizensnpcs.nms.v1_8_R3.entity.EntityHumanNPC;
import net.citizensnpcs.nms.v1_8_R3.entity.GhastController;
import net.citizensnpcs.nms.v1_8_R3.entity.GiantController;
import net.citizensnpcs.nms.v1_8_R3.entity.GuardianController;
import net.citizensnpcs.nms.v1_8_R3.entity.HorseController;
import net.citizensnpcs.nms.v1_8_R3.entity.HumanController;
import net.citizensnpcs.nms.v1_8_R3.entity.IronGolemController;
import net.citizensnpcs.nms.v1_8_R3.entity.MagmaCubeController;
import net.citizensnpcs.nms.v1_8_R3.entity.MushroomCowController;
import net.citizensnpcs.nms.v1_8_R3.entity.OcelotController;
import net.citizensnpcs.nms.v1_8_R3.entity.PigController;
import net.citizensnpcs.nms.v1_8_R3.entity.PigZombieController;
import net.citizensnpcs.nms.v1_8_R3.entity.RabbitController;
import net.citizensnpcs.nms.v1_8_R3.entity.SheepController;
import net.citizensnpcs.nms.v1_8_R3.entity.SilverfishController;
import net.citizensnpcs.nms.v1_8_R3.entity.SkeletonController;
import net.citizensnpcs.nms.v1_8_R3.entity.SlimeController;
import net.citizensnpcs.nms.v1_8_R3.entity.SnowmanController;
import net.citizensnpcs.nms.v1_8_R3.entity.SpiderController;
import net.citizensnpcs.nms.v1_8_R3.entity.SquidController;
import net.citizensnpcs.nms.v1_8_R3.entity.VillagerController;
import net.citizensnpcs.nms.v1_8_R3.entity.WitchController;
import net.citizensnpcs.nms.v1_8_R3.entity.WitherController;
import net.citizensnpcs.nms.v1_8_R3.entity.WolfController;
import net.citizensnpcs.nms.v1_8_R3.entity.ZombieController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.ArmorStandController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.BoatController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.EggController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.EnderCrystalController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.EnderPearlController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.EnderSignalController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.FallingBlockController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.FireworkController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.FishingHookController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.ItemController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.ItemFrameController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.LargeFireballController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.LeashController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.MinecartChestController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.MinecartCommandController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.MinecartFurnaceController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.MinecartHopperController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.MinecartRideableController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.MinecartTNTController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.PaintingController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.SmallFireballController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.SnowballController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.TNTPrimedController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.ThrownExpBottleController;
import net.citizensnpcs.nms.v1_8_R3.entity.nonliving.WitherSkullController;
import net.citizensnpcs.nms.v1_8_R3.network.EmptyChannel;
import net.citizensnpcs.npc.EntityControllers;
import net.citizensnpcs.npc.ai.MCNavigationStrategy;
import net.citizensnpcs.npc.ai.MCTargetStrategy;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.npc.skin.SkinnableEntity;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.NMSBridge;
import net.citizensnpcs.util.PlayerAnimation;
import net.citizensnpcs.util.PlayerUpdateTask;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.AttributeInstance;
import net.minecraft.server.v1_8_R3.AxisAlignedBB;
import net.minecraft.server.v1_8_R3.BlockPosition;
import net.minecraft.server.v1_8_R3.ControllerJump;
import net.minecraft.server.v1_8_R3.CrashReport;
import net.minecraft.server.v1_8_R3.CrashReportSystemDetails;
import net.minecraft.server.v1_8_R3.DamageSource;
import net.minecraft.server.v1_8_R3.EnchantmentManager;
import net.minecraft.server.v1_8_R3.EntityEnderDragon;
import net.minecraft.server.v1_8_R3.EntityFishingHook;
import net.minecraft.server.v1_8_R3.EntityHorse;
import net.minecraft.server.v1_8_R3.EntityHuman;
import net.minecraft.server.v1_8_R3.EntityInsentient;
import net.minecraft.server.v1_8_R3.EntityLiving;
import net.minecraft.server.v1_8_R3.EntityMinecartAbstract;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import net.minecraft.server.v1_8_R3.EntityTameableAnimal;
import net.minecraft.server.v1_8_R3.EntityTracker;
import net.minecraft.server.v1_8_R3.EntityTrackerEntry;
import net.minecraft.server.v1_8_R3.EntityTypes;
import net.minecraft.server.v1_8_R3.EntityWither;
import net.minecraft.server.v1_8_R3.GenericAttributes;
import net.minecraft.server.v1_8_R3.MathHelper;
import net.minecraft.server.v1_8_R3.Navigation;
import net.minecraft.server.v1_8_R3.NavigationAbstract;
import net.minecraft.server.v1_8_R3.NetworkManager;
import net.minecraft.server.v1_8_R3.Packet;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityTeleport;
import net.minecraft.server.v1_8_R3.PacketPlayOutPlayerInfo;
import net.minecraft.server.v1_8_R3.PacketPlayOutScoreboardTeam;
import net.minecraft.server.v1_8_R3.PathEntity;
import net.minecraft.server.v1_8_R3.PathPoint;
import net.minecraft.server.v1_8_R3.PathfinderGoalSelector;
import net.minecraft.server.v1_8_R3.ReportedException;
import net.minecraft.server.v1_8_R3.ScoreboardTeam;
import net.minecraft.server.v1_8_R3.WorldServer;
import net.minecraft.server.v1_8_R3.PacketPlayOutPlayerInfo.EnumPlayerInfoAction;
import net.minecraft.server.v1_8_R3.ScoreboardTeamBase.EnumNameTagVisibility;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.CraftSound;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftWither;
import org.bukkit.craftbukkit.v1_8_R3.util.CraftMagicNumbers;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Ocelot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wither;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.PluginLoadOrder;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;

public class NMSImpl implements NMSBridge {
   private static final Set<EntityType> BAD_CONTROLLER_LOOK = EnumSet.of(
      EntityType.SILVERFISH,
      EntityType.ENDERMITE,
      EntityType.ENDER_DRAGON,
      EntityType.BAT,
      EntityType.SLIME,
      EntityType.MAGMA_CUBE,
      EntityType.HORSE,
      EntityType.GHAST
   );
   private static final float DEFAULT_SPEED = 1.0F;
   private static Map<Class<?>, Integer> ENTITY_CLASS_TO_INT;
   private static Map<Class<?>, String> ENTITY_CLASS_TO_NAME;
   private static final Location FROM_LOCATION = new Location(null, 0.0, 0.0, 0.0);
   public static Field GOAL_FIELD = NMS.getField(PathfinderGoalSelector.class, "b");
   private static final Field JUMP_FIELD = NMS.getField(EntityLiving.class, "aY");
   private static Method MAKE_REQUEST;
   private static Field NAVIGATION_WORLD_FIELD = NMS.getField(NavigationAbstract.class, "c");
   public static Field NETWORK_ADDRESS = NMS.getField(NetworkManager.class, "l");
   public static final Location PACKET_CACHE_LOCATION = new Location(null, 0.0, 0.0, 0.0);
   private static Field PATHFINDING_RANGE = NMS.getField(NavigationAbstract.class, "a");
   private static final Random RANDOM = Util.getFastRandom();
   private static Field SKULL_PROFILE_FIELD;
   private static Field TEAM_FIELD;
   private static Field TRACKED_ENTITY_SET = NMS.getField(EntityTracker.class, "c");

   public NMSImpl() {
      this.loadEntityTypes();
   }

   @Override
   public boolean addEntityToWorld(Entity entity, SpawnReason custom) {
      return getHandle(entity).world.addEntity(getHandle(entity), custom);
   }

   @Override
   public void addOrRemoveFromPlayerList(Entity entity, boolean remove) {
      if (entity != null) {
         EntityHuman handle = (EntityHuman)getHandle(entity);
         if (handle.world != null) {
            if (remove) {
               handle.world.players.remove(handle);
            } else if (!handle.world.players.contains(handle)) {
               handle.world.players.add(handle);
            }

            PlayerUpdateTask.addOrRemove(entity, remove);
         }
      }
   }

   @Override
   public void attack(LivingEntity attacker, LivingEntity btarget) {
      EntityLiving handle = getHandle(attacker);
      EntityLiving target = getHandle(btarget);
      if (handle instanceof EntityPlayer) {
         EntityPlayer humanHandle = (EntityPlayer)handle;
         humanHandle.attack(target);
         PlayerAnimation.ARM_SWING.play(humanHandle.getBukkitEntity());
      } else {
         AttributeInstance attackDamage = handle.getAttributeInstance(GenericAttributes.ATTACK_DAMAGE);
         float f = (float)(attackDamage == null ? 1.0 : attackDamage.getValue());
         int i = 0;
         if (target instanceof EntityLiving) {
            f += EnchantmentManager.a(handle.bA(), target.getMonsterType());
            i += EnchantmentManager.a(handle);
         }

         boolean flag = target.damageEntity(DamageSource.mobAttack(handle), f);
         if (flag) {
            if (i > 0) {
               target.g(-Math.sin(handle.yaw * Math.PI / 180.0) * i * 0.5, 0.1, Math.cos(handle.yaw * Math.PI / 180.0) * i * 0.5);
               handle.motX *= 0.6;
               handle.motZ *= 0.6;
            }

            int fireAspectLevel = EnchantmentManager.getFireAspectEnchantmentLevel(handle);
            if (fireAspectLevel > 0) {
               target.setOnFire(fireAspectLevel * 4);
            }
         }
      }
   }

   @Override
   public GameProfile fillProfileProperties(GameProfile profile, boolean requireSecure) throws Exception {
      if (Bukkit.isPrimaryThread()) {
         throw new IllegalStateException("NMS.fillProfileProperties cannot be invoked from the main thread.");
      } else {
         MinecraftSessionService sessionService = ((CraftServer)Bukkit.getServer()).getServer().aD();
         if (!(sessionService instanceof YggdrasilMinecraftSessionService)) {
            return sessionService.fillProfileProperties(profile, requireSecure);
         } else {
            YggdrasilAuthenticationService auth = ((YggdrasilMinecraftSessionService)sessionService).getAuthenticationService();
            URL url = HttpAuthenticationService.constantURL(this.getAuthServerBaseUrl() + UUIDTypeAdapter.fromUUID(profile.getId()));
            url = HttpAuthenticationService.concatenateURL(url, "unsigned=" + !requireSecure);
            MinecraftProfilePropertiesResponse response = (MinecraftProfilePropertiesResponse)MAKE_REQUEST.invoke(
               auth, url, null, MinecraftProfilePropertiesResponse.class
            );
            if (response == null) {
               return profile;
            } else {
               GameProfile result = new GameProfile(response.getId(), response.getName());
               result.getProperties().putAll(response.getProperties());
               profile.getProperties().putAll(response.getProperties());
               return result;
            }
         }
      }
   }

   public String getAuthServerBaseUrl() {
      return Settings.Setting.AUTH_SERVER_URL.asString();
   }

   @Override
   public BlockBreaker getBlockBreaker(Entity entity, Block targetBlock, BlockBreaker.BlockBreakerConfiguration config) {
      return new CitizensBlockBreaker(entity, targetBlock, config);
   }

   @Override
   public Object getBossBar(Entity entity) {
      return null;
   }

   @Override
   public BoundingBox getBoundingBox(Entity handle) {
      AxisAlignedBB bb = getHandle(handle).getBoundingBox();
      return new BoundingBox(bb.a, bb.b, bb.c, bb.d, bb.e, bb.f);
   }

   @Override
   public BoundingBox getCollisionBox(Block block) {
      WorldServer world = ((CraftWorld)block.getWorld()).getHandle();
      net.minecraft.server.v1_8_R3.Block type = CraftMagicNumbers.getBlock(block);
      BlockPosition pos = new BlockPosition(block.getX(), block.getY(), block.getZ());
      AxisAlignedBB aabb = type.a(world, pos, world.getType(pos));
      return new BoundingBox(aabb.a, aabb.b, aabb.c, aabb.d, aabb.e, aabb.f);
   }

   private float getDragonYaw(net.minecraft.server.v1_8_R3.Entity handle, double tX, double tZ) {
      if (handle.locZ > tZ) {
         return (float)(-Math.toDegrees(Math.atan((handle.locX - tX) / (handle.locZ - tZ))));
      } else {
         return handle.locZ < tZ ? (float)(-Math.toDegrees(Math.atan((handle.locX - tX) / (handle.locZ - tZ)))) + 180.0F : handle.yaw;
      }
   }

   @Override
   public GameProfileRepository getGameProfileRepository() {
      return ((CraftServer)Bukkit.getServer()).getServer().getGameProfileRepository();
   }

   @Override
   public float getHeadYaw(Entity entity) {
      return !(entity instanceof LivingEntity) ? entity.getLocation().getYaw() : getHandle((LivingEntity)entity).aK;
   }

   @Override
   public double getHeight(Entity entity) {
      return getHandle(entity).length;
   }

   @Override
   public float getHorizontalMovement(Entity entity) {
      if (!entity.getType().isAlive()) {
         return Float.NaN;
      } else {
         EntityLiving handle = getHandle((LivingEntity)entity);
         return handle.ba;
      }
   }

   @Override
   public NPC getNPC(Entity entity) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      return handle instanceof NPCHolder ? ((NPCHolder)handle).getNPC() : null;
   }

   @Override
   public List<Entity> getPassengers(Entity entity) {
      net.minecraft.server.v1_8_R3.Entity passenger = getHandle(entity).passenger;
      return (List<Entity>)(passenger == null ? Collections.emptyList() : Lists.newArrayList(new Entity[]{passenger.getBukkitEntity()}));
   }

   @Override
   public GameProfile getProfile(SkullMeta meta) {
      if (SKULL_PROFILE_FIELD == null) {
         try {
            SKULL_PROFILE_FIELD = meta.getClass().getDeclaredField("profile");
            SKULL_PROFILE_FIELD.setAccessible(true);
         } catch (Exception var4) {
            return null;
         }
      }

      try {
         return (GameProfile)SKULL_PROFILE_FIELD.get(meta);
      } catch (Exception var3) {
         return null;
      }
   }

   @Override
   public String getSound(String flag) throws CommandException {
      try {
         String ret = CraftSound.getSound(Sound.valueOf(flag.toUpperCase()));
         if (ret == null) {
            throw new CommandException("citizens.commands.npc.sound.invalid-sound");
         } else {
            return ret;
         }
      } catch (Exception var3) {
         throw new CommandException("citizens.commands.npc.sound.invalid-sound");
      }
   }

   @Override
   public float getSpeedFor(NPC npc) {
      if (npc.isSpawned() && npc.getEntity() instanceof LivingEntity) {
         EntityLiving handle = getHandle((LivingEntity)npc.getEntity());
         return handle == null ? 1.0F : 1.0F;
      } else {
         return 1.0F;
      }
   }

   @Override
   public float getStepHeight(Entity entity) {
      return getHandle(entity).S;
   }

   @Override
   public MCNavigationStrategy.MCNavigator getTargetNavigator(Entity entity, Iterable<Vector> dest, final NavigatorParameters params) {
      final PathEntity path = new PathEntity((PathPoint[])Iterables.toArray(Iterables.transform(dest, new Function<Vector, PathPoint>() {
         public PathPoint apply(Vector input) {
            return new PathPoint(input.getBlockX(), input.getBlockY(), input.getBlockZ());
         }
      }), PathPoint.class));
      return this.getTargetNavigator(entity, params, new Function<NavigationAbstract, Boolean>() {
         public Boolean apply(NavigationAbstract input) {
            return input.a(path, params.speed());
         }
      });
   }

   @Override
   public MCNavigationStrategy.MCNavigator getTargetNavigator(Entity entity, final Location dest, final NavigatorParameters params) {
      return this.getTargetNavigator(entity, params, new Function<NavigationAbstract, Boolean>() {
         public Boolean apply(NavigationAbstract input) {
            return input.a(dest.getX(), dest.getY(), dest.getZ(), params.speed());
         }
      });
   }

   private MCNavigationStrategy.MCNavigator getTargetNavigator(
      final Entity entity, final NavigatorParameters params, final Function<NavigationAbstract, Boolean> function
   ) {
      net.minecraft.server.v1_8_R3.Entity raw = getHandle(entity);
      raw.onGround = true;
      final NavigationAbstract navigation = getNavigation(entity);
      final boolean oldAvoidsWater = navigation instanceof Navigation ? ((Navigation)navigation).e() : false;
      if (navigation instanceof Navigation) {
         ((Navigation)navigation).a(params.avoidWater());
      }

      return new MCNavigationStrategy.MCNavigator() {
         float lastSpeed;
         CancelReason reason;

         @Override
         public CancelReason getCancelReason() {
            return this.reason;
         }

         @Override
         public Iterable<Vector> getPath() {
            return new NMSImpl.NavigationIterable(navigation);
         }

         @Override
         public void stop() {
            if (navigation instanceof Navigation) {
               ((Navigation)navigation).a(oldAvoidsWater);
            }

            NMSImpl.stopNavigation(navigation);
         }

         @Override
         public boolean update() {
            if (params.speed() != this.lastSpeed) {
               if (Messaging.isDebugging() && this.lastSpeed > 0.0F) {
                  Messaging.debug("Repathfinding " + ((NPCHolder)entity).getNPC().getId() + " due to speed change");
               }

               net.minecraft.server.v1_8_R3.Entity handle = NMSImpl.getHandle(entity);
               float oldWidth = handle.width;
               if (handle instanceof EntityHorse) {
                  handle.width = Math.min(0.99F, oldWidth);
               }

               if (!(Boolean)function.apply(navigation)) {
                  this.reason = CancelReason.STUCK;
               }

               handle.width = oldWidth;
               this.lastSpeed = params.speed();
            }

            navigation.a(params.speed());
            return NMSImpl.isNavigationFinished(navigation);
         }
      };
   }

   @Override
   public MCTargetStrategy.TargetNavigator getTargetNavigator(Entity entity, Entity target, NavigatorParameters parameters) {
      NavigationAbstract navigation = getNavigation(entity);
      return navigation == null ? null : new NMSImpl.NavigationFieldWrapper(navigation, target, parameters);
   }

   @Override
   public Entity getVehicle(Entity entity) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      if (handle == null) {
         return null;
      } else {
         net.minecraft.server.v1_8_R3.Entity e = handle.vehicle;
         return e != handle && e != null ? e.getBukkitEntity() : null;
      }
   }

   @Override
   public float getVerticalMovement(Entity entity) {
      if (!entity.getType().isAlive()) {
         return Float.NaN;
      } else {
         EntityLiving handle = getHandle((LivingEntity)entity);
         return handle.aZ;
      }
   }

   @Override
   public double getWidth(Entity entity) {
      return getHandle(entity).width;
   }

   @Override
   public float getYaw(Entity entity) {
      return getHandle(entity).yaw;
   }

   @Override
   public boolean isOnGround(Entity entity) {
      return getHandle(entity).onGround;
   }

   @Override
   public boolean isValid(Entity entity) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      return handle.valid && handle.isAlive();
   }

   @Override
   public void load(CommandManager commands) {
   }

   private void loadEntityTypes() {
      EntityControllers.setEntityControllerForType(EntityType.ARMOR_STAND, ArmorStandController.class);
      EntityControllers.setEntityControllerForType(EntityType.BAT, BatController.class);
      EntityControllers.setEntityControllerForType(EntityType.BLAZE, BlazeController.class);
      EntityControllers.setEntityControllerForType(EntityType.BOAT, BoatController.class);
      EntityControllers.setEntityControllerForType(EntityType.CAVE_SPIDER, CaveSpiderController.class);
      EntityControllers.setEntityControllerForType(EntityType.CHICKEN, ChickenController.class);
      EntityControllers.setEntityControllerForType(EntityType.COW, CowController.class);
      EntityControllers.setEntityControllerForType(EntityType.CREEPER, CreeperController.class);
      EntityControllers.setEntityControllerForType(EntityType.DROPPED_ITEM, ItemController.class);
      EntityControllers.setEntityControllerForType(EntityType.EGG, EggController.class);
      EntityControllers.setEntityControllerForType(EntityType.ENDER_CRYSTAL, EnderCrystalController.class);
      EntityControllers.setEntityControllerForType(EntityType.ENDER_DRAGON, EnderDragonController.class);
      EntityControllers.setEntityControllerForType(EntityType.ENDER_PEARL, EnderPearlController.class);
      EntityControllers.setEntityControllerForType(EntityType.ENDER_SIGNAL, EnderSignalController.class);
      EntityControllers.setEntityControllerForType(EntityType.ENDERMAN, EndermanController.class);
      EntityControllers.setEntityControllerForType(EntityType.ENDERMITE, EndermiteController.class);
      EntityControllers.setEntityControllerForType(EntityType.FALLING_BLOCK, FallingBlockController.class);
      EntityControllers.setEntityControllerForType(EntityType.FIREWORK, FireworkController.class);
      EntityControllers.setEntityControllerForType(EntityType.FIREBALL, LargeFireballController.class);
      EntityControllers.setEntityControllerForType(EntityType.FISHING_HOOK, FishingHookController.class);
      EntityControllers.setEntityControllerForType(EntityType.GHAST, GhastController.class);
      EntityControllers.setEntityControllerForType(EntityType.GIANT, GiantController.class);
      EntityControllers.setEntityControllerForType(EntityType.GUARDIAN, GuardianController.class);
      EntityControllers.setEntityControllerForType(EntityType.HORSE, HorseController.class);
      EntityControllers.setEntityControllerForType(EntityType.IRON_GOLEM, IronGolemController.class);
      EntityControllers.setEntityControllerForType(EntityType.ITEM_FRAME, ItemFrameController.class);
      EntityControllers.setEntityControllerForType(EntityType.LEASH_HITCH, LeashController.class);
      EntityControllers.setEntityControllerForType(EntityType.MAGMA_CUBE, MagmaCubeController.class);
      EntityControllers.setEntityControllerForType(EntityType.MINECART, MinecartRideableController.class);
      EntityControllers.setEntityControllerForType(EntityType.MINECART_CHEST, MinecartChestController.class);
      EntityControllers.setEntityControllerForType(EntityType.MINECART_COMMAND, MinecartCommandController.class);
      EntityControllers.setEntityControllerForType(EntityType.MINECART_FURNACE, MinecartFurnaceController.class);
      EntityControllers.setEntityControllerForType(EntityType.MINECART_HOPPER, MinecartHopperController.class);
      EntityControllers.setEntityControllerForType(EntityType.MINECART_TNT, MinecartTNTController.class);
      EntityControllers.setEntityControllerForType(EntityType.MUSHROOM_COW, MushroomCowController.class);
      EntityControllers.setEntityControllerForType(EntityType.OCELOT, OcelotController.class);
      EntityControllers.setEntityControllerForType(EntityType.PAINTING, PaintingController.class);
      EntityControllers.setEntityControllerForType(EntityType.PIG, PigController.class);
      EntityControllers.setEntityControllerForType(EntityType.PIG_ZOMBIE, PigZombieController.class);
      EntityControllers.setEntityControllerForType(EntityType.PLAYER, HumanController.class);
      EntityControllers.setEntityControllerForType(EntityType.RABBIT, RabbitController.class);
      EntityControllers.setEntityControllerForType(EntityType.SHEEP, SheepController.class);
      EntityControllers.setEntityControllerForType(EntityType.SILVERFISH, SilverfishController.class);
      EntityControllers.setEntityControllerForType(EntityType.SKELETON, SkeletonController.class);
      EntityControllers.setEntityControllerForType(EntityType.SLIME, SlimeController.class);
      EntityControllers.setEntityControllerForType(EntityType.SMALL_FIREBALL, SmallFireballController.class);
      EntityControllers.setEntityControllerForType(EntityType.SNOWBALL, SnowballController.class);
      EntityControllers.setEntityControllerForType(EntityType.SNOWMAN, SnowmanController.class);
      EntityControllers.setEntityControllerForType(EntityType.SPIDER, SpiderController.class);
      EntityControllers.setEntityControllerForType(EntityType.SQUID, SquidController.class);
      EntityControllers.setEntityControllerForType(EntityType.THROWN_EXP_BOTTLE, ThrownExpBottleController.class);
      EntityControllers.setEntityControllerForType(EntityType.PRIMED_TNT, TNTPrimedController.class);
      EntityControllers.setEntityControllerForType(EntityType.VILLAGER, VillagerController.class);
      EntityControllers.setEntityControllerForType(EntityType.WOLF, WolfController.class);
      EntityControllers.setEntityControllerForType(EntityType.WITCH, WitchController.class);
      EntityControllers.setEntityControllerForType(EntityType.WITHER, WitherController.class);
      EntityControllers.setEntityControllerForType(EntityType.WITHER_SKULL, WitherSkullController.class);
      EntityControllers.setEntityControllerForType(EntityType.ZOMBIE, ZombieController.class);
   }

   @Override
   public void loadPlugins() {
      ((CraftServer)Bukkit.getServer()).enablePlugins(PluginLoadOrder.POSTWORLD);
   }

   @Override
   public void look(Entity entity, float yaw, float pitch) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      if (handle != null) {
         yaw = Util.clampYaw(yaw);
         handle.yaw = yaw;
         this.setHeadYaw(entity, yaw);
         handle.pitch = pitch;
      }
   }

   @Override
   public void look(Entity entity, Location to, boolean headOnly, boolean immediate) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      if (!immediate
         && !headOnly
         && !BAD_CONTROLLER_LOOK.contains(handle.getBukkitEntity().getType())
         && (handle instanceof EntityInsentient || handle instanceof EntityHumanNPC)) {
         if (handle instanceof EntityInsentient) {
            ((EntityInsentient)handle).getControllerLook().a(to.getX(), to.getY(), to.getZ(), 10.0F, ((EntityInsentient)handle).bQ());

            while (((EntityInsentient)handle).aK >= 180.0F) {
               ((EntityInsentient)handle).aK -= 360.0F;
            }

            while (((EntityInsentient)handle).aK < -180.0F) {
               ((EntityInsentient)handle).aK += 360.0F;
            }
         } else if (handle instanceof EntityHumanNPC) {
            ((EntityHumanNPC)handle).setTargetLook(to);
         }
      } else {
         Location fromLocation = entity.getLocation(FROM_LOCATION);
         double xDiff = to.getX() - fromLocation.getX();
         double yDiff = to.getY() - fromLocation.getY();
         double zDiff = to.getZ() - fromLocation.getZ();
         double distanceXZ = Math.sqrt(xDiff * xDiff + zDiff * zDiff);
         double distanceY = Math.sqrt(distanceXZ * distanceXZ + yDiff * yDiff);
         double yaw = Math.toDegrees(Math.acos(xDiff / distanceXZ));
         double pitch = Math.toDegrees(Math.acos(yDiff / distanceY)) - 90.0;
         if (zDiff < 0.0) {
            yaw += Math.abs(180.0 - yaw) * 2.0;
         }

         if (handle instanceof EntityEnderDragon) {
            yaw = this.getDragonYaw(handle, to.getX(), to.getZ());
         } else {
            yaw -= 90.0;
         }

         if (headOnly) {
            this.setHeadYaw(entity, (float)yaw);
         } else {
            this.look(entity, (float)yaw, (float)pitch);
         }
      }
   }

   @Override
   public void look(Entity from, Entity to) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(from);
      net.minecraft.server.v1_8_R3.Entity target = getHandle(to);
      if (BAD_CONTROLLER_LOOK.contains(handle.getBukkitEntity().getType())) {
         if (to instanceof LivingEntity) {
            this.look(from, ((LivingEntity)to).getEyeLocation(), false, true);
         } else {
            this.look(from, to.getLocation(), false, true);
         }
      } else if (handle instanceof EntityInsentient) {
         ((EntityInsentient)handle).getControllerLook().a(target, 10.0F, ((EntityInsentient)handle).bQ());

         while (((EntityLiving)handle).aK >= 180.0F) {
            ((EntityLiving)handle).aK -= 360.0F;
         }

         while (((EntityLiving)handle).aK < -180.0F) {
            ((EntityLiving)handle).aK += 360.0F;
         }
      } else if (handle instanceof EntityHumanNPC) {
         ((EntityHumanNPC)handle).setTargetLook(target, 10.0F, 40.0F);
      }
   }

   @Override
   public void mount(Entity entity, Entity passenger) {
      if (getHandle(passenger) != null) {
         getHandle(passenger).mount(getHandle(entity));
      }
   }

   @Override
   public void openHorseScreen(Tameable horse, Player equipper) {
      EntityLiving handle = getHandle((LivingEntity)horse);
      EntityLiving equipperHandle = getHandle(equipper);
      if (handle != null && equipperHandle != null) {
         boolean wasTamed = horse.isTamed();
         horse.setTamed(true);
         ((EntityHorse)handle).g((EntityHuman)equipperHandle);
         horse.setTamed(wasTamed);
      }
   }

   @Override
   public void playAnimation(PlayerAnimation animation, Player player, int radius) {
      PlayerAnimationImpl.play(animation, player, radius);
   }

   @Override
   public void playerTick(Player entity) {
      ((EntityPlayer)getHandle(entity)).l();
   }

   @Override
   public void registerEntityClass(Class<?> clazz) {
      if (ENTITY_CLASS_TO_INT != null && !ENTITY_CLASS_TO_INT.containsKey(clazz)) {
         Class<?> search = clazz;

         while ((search = search.getSuperclass()) != null && net.minecraft.server.v1_8_R3.Entity.class.isAssignableFrom(search)) {
            if (ENTITY_CLASS_TO_INT.containsKey(search)) {
               int code = ENTITY_CLASS_TO_INT.get(search);
               ENTITY_CLASS_TO_INT.put(clazz, code);
               ENTITY_CLASS_TO_NAME.put(clazz, ENTITY_CLASS_TO_NAME.get(search));
               return;
            }
         }

         throw new IllegalArgumentException("unable to find valid entity superclass for class " + clazz.toString());
      }
   }

   @Override
   public void remove(Entity entity) {
      getHandle(entity).die();
   }

   @Override
   public void removeFromServerPlayerList(Player player) {
      EntityPlayer handle = (EntityPlayer)getHandle(player);
      ((CraftServer)Bukkit.getServer()).getHandle().players.remove(handle);
   }

   @Override
   public void removeFromWorld(Entity entity) {
      Preconditions.checkNotNull(entity);
      net.minecraft.server.v1_8_R3.Entity nmsEntity = ((CraftEntity)entity).getHandle();
      nmsEntity.world.removeEntity(nmsEntity);
   }

   @Override
   public void removeHookIfNecessary(NPCRegistry npcRegistry, FishHook entity) {
      EntityFishingHook hook = (EntityFishingHook)getHandle(entity);
      if (hook.hooked != null) {
         NPC npc = npcRegistry.getNPC(hook.hooked.getBukkitEntity());
         if (npc != null) {
            if (npc.isProtected()) {
               hook.hooked = null;
               hook.die();
            }
         }
      }
   }

   @Override
   public void replaceTrackerEntry(Player player) {
      WorldServer server = (WorldServer)getHandle(player).getWorld();
      EntityTrackerEntry entry = (EntityTrackerEntry)server.getTracker().trackedEntities.get(player.getEntityId());
      if (entry != null) {
         PlayerlistTrackerEntry replace = new PlayerlistTrackerEntry(entry);
         server.getTracker().trackedEntities.a(player.getEntityId(), replace);
         if (TRACKED_ENTITY_SET != null) {
            try {
               Set<Object> set = (Set<Object>)TRACKED_ENTITY_SET.get(server.getTracker());
               set.remove(entry);
               set.add(replace);
            } catch (IllegalArgumentException var6) {
               var6.printStackTrace();
            } catch (IllegalAccessException var7) {
               var7.printStackTrace();
            }
         }

         if (getHandle(player) instanceof EntityHumanNPC) {
            ((EntityHumanNPC)getHandle(player)).setTracked(replace);
         }
      }
   }

   @Override
   public void sendPositionUpdate(Player excluding, Entity from, Location storedLocation) {
      sendPacketNearby(excluding, storedLocation, new PacketPlayOutEntityTeleport(getHandle(from)));
   }

   @Override
   public void sendTabListAdd(Player recipient, Player listPlayer) {
      Preconditions.checkNotNull(recipient);
      Preconditions.checkNotNull(listPlayer);
      EntityPlayer entity = ((CraftPlayer)listPlayer).getHandle();
      sendPacket(recipient, new PacketPlayOutPlayerInfo(EnumPlayerInfoAction.ADD_PLAYER, new EntityPlayer[]{entity}));
   }

   @Override
   public void sendTabListRemove(Player recipient, Collection<? extends SkinnableEntity> skinnableNPCs) {
      Preconditions.checkNotNull(recipient);
      Preconditions.checkNotNull(skinnableNPCs);
      EntityPlayer[] entities = new EntityPlayer[skinnableNPCs.size()];
      int i = 0;

      for (SkinnableEntity skinnable : skinnableNPCs) {
         entities[i] = (EntityPlayer)skinnable;
         i++;
      }

      sendPacket(recipient, new PacketPlayOutPlayerInfo(EnumPlayerInfoAction.REMOVE_PLAYER, entities));
   }

   @Override
   public void sendTabListRemove(Player recipient, Player listPlayer) {
      Preconditions.checkNotNull(recipient);
      Preconditions.checkNotNull(listPlayer);
      EntityPlayer entity = ((CraftPlayer)listPlayer).getHandle();
      sendPacket(recipient, new PacketPlayOutPlayerInfo(EnumPlayerInfoAction.REMOVE_PLAYER, new EntityPlayer[]{entity}));
   }

   @Override
   public void sendTeamPacket(Player recipient, Team team, int mode) {
      Preconditions.checkNotNull(recipient);
      Preconditions.checkNotNull(team);
      if (TEAM_FIELD == null) {
         TEAM_FIELD = NMS.getField(team.getClass(), "team");
      }

      try {
         ScoreboardTeam nmsTeam = (ScoreboardTeam)TEAM_FIELD.get(team);
         sendPacket(recipient, new PacketPlayOutScoreboardTeam(nmsTeam, mode));
      } catch (Throwable var5) {
         var5.printStackTrace();
      }
   }

   @Override
   public void setBodyYaw(Entity entity, float yaw) {
      getHandle(entity).yaw = yaw;
   }

   @Override
   public void setDestination(Entity entity, double x, double y, double z, float speed) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      if (handle != null) {
         if (handle instanceof EntityInsentient) {
            ((EntityInsentient)handle).getControllerMove().a(x, y, z, speed);
         } else if (handle instanceof EntityHumanNPC) {
            ((EntityHumanNPC)handle).setMoveDestination(x, y, z, speed);
         }
      }
   }

   @Override
   public void setEndermanAngry(Enderman enderman, boolean angry) {
      getHandle(enderman).getDataWatcher().watch(17, (byte)(angry ? 1 : 0));
   }

   @Override
   public void setHeadYaw(Entity entity, float yaw) {
      if (entity instanceof LivingEntity) {
         EntityLiving handle = (EntityLiving)getHandle(entity);
         yaw = Util.clampYaw(yaw);
         handle.aJ = yaw;
         if (!(handle instanceof EntityHuman)) {
            handle.aI = yaw;
         }

         handle.aK = yaw;
      }
   }

   @Override
   public void setKnockbackResistance(LivingEntity entity, double d) {
      EntityLiving handle = getHandle(entity);
      handle.getAttributeInstance(GenericAttributes.c).setValue(d);
   }

   @Override
   public void setLyingDown(Entity cat, boolean lying) {
   }

   @Override
   public void setNavigationTarget(Entity handle, Entity target, float speed) {
      getNavigation(handle).a(getHandle(target), speed);
   }

   @Override
   public void setNoGravity(Entity entity, boolean enabled) {
      if (enabled) {
         if (!((NPCHolder)entity).getNPC().getNavigator().isNavigating()) {
            Vector vector = entity.getVelocity();
            vector.setY(Math.max(0.0, vector.getY()));
            entity.setVelocity(vector);
         }
      }
   }

   @Override
   public void setPandaSitting(Entity entity, boolean sitting) {
   }

   @Override
   public void setPeekShulker(Entity shulker, int peek) {
      throw new UnsupportedOperationException();
   }

   @Override
   public void setPolarBearRearing(Entity entity, boolean rearing) {
      throw new UnsupportedOperationException();
   }

   @Override
   public void setProfile(SkullMeta meta, GameProfile profile) {
      if (SKULL_PROFILE_FIELD == null) {
         try {
            SKULL_PROFILE_FIELD = meta.getClass().getDeclaredField("profile");
            SKULL_PROFILE_FIELD.setAccessible(true);
         } catch (Exception var5) {
            return;
         }
      }

      try {
         SKULL_PROFILE_FIELD.set(meta, profile);
      } catch (Exception var4) {
      }
   }

   @Override
   public void setShouldJump(Entity entity) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      if (handle != null) {
         if (handle instanceof EntityInsentient) {
            ControllerJump controller = ((EntityInsentient)handle).getControllerJump();
            controller.a();
         } else if (handle instanceof EntityHumanNPC) {
            ((EntityHumanNPC)handle).setShouldJump();
         }
      }
   }

   @Override
   public void setSitting(Ocelot ocelot, boolean sitting) {
      this.setSitting((Tameable)ocelot, sitting);
   }

   @Override
   public void setSitting(Tameable tameable, boolean sitting) {
      ((EntityTameableAnimal)getHandle((LivingEntity)tameable)).setSitting(sitting);
   }

   @Override
   public void setStepHeight(Entity entity, float height) {
      getHandle(entity).S = height;
   }

   @Override
   public void setTeamNameTagVisible(Team team, boolean visible) {
      if (TEAM_FIELD == null) {
         TEAM_FIELD = NMS.getField(team.getClass(), "team");
      }

      try {
         ScoreboardTeam nmsTeam = (ScoreboardTeam)TEAM_FIELD.get(team);
         nmsTeam.setNameTagVisibility(visible ? EnumNameTagVisibility.ALWAYS : EnumNameTagVisibility.NEVER);
      } catch (Throwable var5) {
         var5.printStackTrace();
      }
   }

   @Override
   public void setVerticalMovement(Entity bukkitEntity, double d) {
      if (bukkitEntity.getType().isAlive()) {
         EntityLiving handle = getHandle((LivingEntity)bukkitEntity);
         handle.aZ = (float)d;
      }
   }

   @Override
   public void setWitherCharged(Wither wither, boolean charged) {
      EntityWither handle = ((CraftWither)wither).getHandle();
      handle.r(charged ? 20 : 0);
   }

   @Override
   public boolean shouldJump(Entity entity) {
      if (JUMP_FIELD != null && entity instanceof LivingEntity) {
         try {
            return JUMP_FIELD.getBoolean(getHandle(entity));
         } catch (IllegalArgumentException var3) {
            var3.printStackTrace();
         } catch (IllegalAccessException var4) {
            var4.printStackTrace();
         }

         return false;
      } else {
         return false;
      }
   }

   @Override
   public void shutdown() {
   }

   @Override
   public boolean tick(Entity next) {
      net.minecraft.server.v1_8_R3.Entity entity = getHandle(next);
      if (!entity.dead) {
         try {
            entity.world.g(entity);
         } catch (Throwable var6) {
            CrashReport crashreport = CrashReport.a(var6, "Ticking player");
            CrashReportSystemDetails crashreportsystemdetails = crashreport.a("Player being ticked");
            entity.appendEntityCrashDetails(crashreportsystemdetails);
            throw new ReportedException(crashreport);
         }
      }

      boolean removeFromPlayerList = ((NPCHolder)entity)
         .getNPC()
         .data()
         .get("removefromplayerlist", Settings.Setting.REMOVE_PLAYERS_FROM_PLAYER_LIST.asBoolean());
      if (entity.dead) {
         entity.world.removeEntity(entity);
         return true;
      } else if (!removeFromPlayerList) {
         if (!entity.world.players.contains(entity)) {
            entity.world.players.add((EntityHuman)entity);
         }

         return true;
      } else {
         entity.world.players.remove(entity);
         return false;
      }
   }

   @Override
   public void trySwim(Entity entity) {
      this.trySwim(entity, 0.04F);
   }

   @Override
   public void trySwim(Entity entity, float power) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      if (handle != null) {
         if (RANDOM.nextFloat() < 0.8F && (handle.W() || handle.ab())) {
            handle.motY += power;
         }
      }
   }

   @Override
   public void updateNavigationWorld(Entity entity, World world) {
      if (NAVIGATION_WORLD_FIELD != null) {
         net.minecraft.server.v1_8_R3.Entity en = getHandle(entity);
         if (en != null && en instanceof EntityInsentient) {
            EntityInsentient handle = (EntityInsentient)en;
            WorldServer worldHandle = ((CraftWorld)world).getHandle();

            try {
               NAVIGATION_WORLD_FIELD.set(handle.getNavigation(), worldHandle);
            } catch (Exception var7) {
               Messaging.logTr("citizens.nms-errors.updating-navigation-world", var7.getMessage());
            }
         }
      }
   }

   @Override
   public void updatePathfindingRange(NPC npc, float pathfindingRange) {
      if (npc.isSpawned() && npc.getEntity().getType().isAlive()) {
         EntityLiving en = getHandle((LivingEntity)npc.getEntity());
         if (!(en instanceof EntityInsentient)) {
            if (en instanceof EntityHumanNPC) {
               ((EntityHumanNPC)en).updatePathfindingRange(pathfindingRange);
            }
         } else if (PATHFINDING_RANGE != null) {
            EntityInsentient handle = (EntityInsentient)en;
            NavigationAbstract navigation = handle.getNavigation();

            try {
               AttributeInstance inst = (AttributeInstance)PATHFINDING_RANGE.get(navigation);
               inst.setValue(pathfindingRange);
            } catch (IllegalArgumentException var7) {
               var7.printStackTrace();
            } catch (IllegalAccessException var8) {
               var8.printStackTrace();
            }
         }
      }
   }

   public static void clearGoals(PathfinderGoalSelector... goalSelectors) {
      if (GOAL_FIELD != null && goalSelectors != null) {
         for (PathfinderGoalSelector selector : goalSelectors) {
            try {
               Collection<?> list = (Collection<?>)GOAL_FIELD.get(selector);
               list.clear();
            } catch (Exception var6) {
               Messaging.logTr("citizens.nms-errors.clearing-goals", var6.getLocalizedMessage());
            }
         }
      }
   }

   public static void flyingMoveLogic(EntityLiving entity, float f, float f1) {
      if (entity.bM()) {
         if (entity.V()) {
            double d0 = entity.locY;
            float f3 = 0.8F;
            float f4 = 0.02F;
            float f2 = EnchantmentManager.b(entity);
            if (f2 > 3.0F) {
               f2 = 3.0F;
            }

            if (!entity.onGround) {
               f2 *= 0.5F;
            }

            if (f2 > 0.0F) {
               f3 += (0.54600006F - f3) * f2 / 3.0F;
               f4 += (entity.bI() * 1.0F - f4) * f2 / 3.0F;
            }

            entity.a(f, f1, f4);
            entity.move(entity.motX, entity.motY, entity.motZ);
            entity.motX *= f3;
            entity.motY *= 0.8F;
            entity.motZ *= f3;
            entity.motY -= 0.02;
            if (entity.positionChanged && entity.c(entity.motX, entity.motY + 0.6F - entity.locY + d0, entity.motZ)) {
               entity.motY = 0.3F;
            }
         } else if (entity.ab()) {
            double d0x = entity.locY;
            entity.a(f, f1, 0.02F);
            entity.move(entity.motX, entity.motY, entity.motZ);
            entity.motX *= 0.5;
            entity.motY *= 0.5;
            entity.motZ *= 0.5;
            entity.motY -= 0.02;
            if (entity.positionChanged && entity.c(entity.motX, entity.motY + 0.6F - entity.locY + d0x, entity.motZ)) {
               entity.motY = 0.3F;
            }
         } else {
            float f5 = 0.91F;
            if (entity.onGround) {
               f5 = entity.world
                     .getType(new BlockPosition(MathHelper.floor(entity.locX), MathHelper.floor(entity.getBoundingBox().b) - 1, MathHelper.floor(entity.locZ)))
                     .getBlock()
                     .frictionFactor
                  * 0.91F;
            }

            float f6 = 0.16277136F / (f5 * f5 * f5);
            float f3x;
            if (entity.onGround) {
               f3x = entity.bI() * f6;
            } else {
               f3x = entity.aM;
            }

            entity.a(f, f1, f3x);
            f5 = 0.91F;
            if (entity.onGround) {
               f5 = entity.world
                     .getType(new BlockPosition(MathHelper.floor(entity.locX), MathHelper.floor(entity.getBoundingBox().b) - 1, MathHelper.floor(entity.locZ)))
                     .getBlock()
                     .frictionFactor
                  * 0.91F;
            }

            if (entity.k_()) {
               float f4x = 0.15F;
               entity.motX = MathHelper.a(entity.motX, -f4x, f4x);
               entity.motZ = MathHelper.a(entity.motZ, -f4x, f4x);
               entity.fallDistance = 0.0F;
               if (entity.motY < -0.15) {
                  entity.motY = -0.15;
               }

               boolean flag = entity.isSneaking() && entity instanceof EntityHuman;
               if (flag && entity.motY < 0.0) {
                  entity.motY = 0.0;
               }
            }

            entity.move(entity.motX, entity.motY, entity.motZ);
            if (entity.positionChanged && entity.k_()) {
               entity.motY = 0.2;
            }

            if (entity.world.isClientSide
               && (
                  !entity.world.isLoaded(new BlockPosition((int)entity.locX, 0, (int)entity.locZ))
                     || !entity.world.getChunkAtWorldCoords(new BlockPosition((int)entity.locX, 0, (int)entity.locZ)).o()
               )) {
               if (entity.locY > 0.0) {
                  entity.motY = -0.1;
               } else {
                  entity.motY = 0.0;
               }
            } else {
               entity.motY -= 0.08;
            }

            entity.motY *= 0.98F;
            entity.motX *= f5;
            entity.motZ *= f5;
         }
      }

      entity.aA = entity.aB;
      double d0x = entity.locX - entity.lastX;
      double d1 = entity.locZ - entity.lastZ;
      float f2x = MathHelper.sqrt(d0x * d0x + d1 * d1) * 4.0F;
      if (f2x > 1.0F) {
         f2x = 1.0F;
      }

      entity.aB = entity.aB + (f2x - entity.aB) * 0.4F;
      entity.aC = entity.aC + entity.aB;
   }

   private static EntityLiving getHandle(LivingEntity entity) {
      return (EntityLiving)getHandle((Entity)entity);
   }

   public static net.minecraft.server.v1_8_R3.Entity getHandle(Entity entity) {
      return !(entity instanceof CraftEntity) ? null : ((CraftEntity)entity).getHandle();
   }

   public static float getHeadYaw(EntityLiving handle) {
      return handle.aJ;
   }

   public static NavigationAbstract getNavigation(Entity entity) {
      net.minecraft.server.v1_8_R3.Entity handle = getHandle(entity);
      return handle instanceof EntityInsentient
         ? ((EntityInsentient)handle).getNavigation()
         : (handle instanceof EntityHumanNPC ? ((EntityHumanNPC)handle).getNavigation() : null);
   }

   public static String getSoundEffect(NPC npc, String snd, String meta) {
      return npc != null && npc.data().has(meta) ? npc.data().get(meta, snd == null ? "" : snd.toString()) : snd;
   }

   public static void initNetworkManager(NetworkManager network) {
      if (NETWORK_ADDRESS != null) {
         try {
            network.channel = new EmbeddedChannel();
            NETWORK_ADDRESS.set(network, new SocketAddress() {
               private static final long serialVersionUID = 8207338859896320185L;
            });
         } catch (IllegalArgumentException var2) {
            var2.printStackTrace();
         } catch (IllegalAccessException var3) {
            var3.printStackTrace();
         }
      }
   }

   public static boolean isNavigationFinished(NavigationAbstract navigation) {
      return navigation.m();
   }

   public static void minecartItemLogic(EntityMinecartAbstract minecart) {
      NPC npc = ((NPCHolder)minecart).getNPC();
      if (npc != null) {
         Material mat = Material.getMaterial(npc.data().get("minecart-item-name", ""));
         int data = npc.data().get("minecart-item-data", 0);
         int offset = npc.data().get("minecart-item-offset", 0);
         minecart.a(mat != null);
         if (mat != null) {
            minecart.setDisplayBlock(net.minecraft.server.v1_8_R3.Block.getById(mat.getId()).fromLegacyData(data));
         }

         minecart.SetDisplayBlockOffset(offset);
      }
   }

   public static void sendPacket(Player player, Packet<?> packet) {
      if (packet != null) {
         ((EntityPlayer)getHandle(player)).playerConnection.sendPacket(packet);
      }
   }

   public static void sendPacketNearby(Player from, Location location, Packet<?> packet) {
      sendPacketNearby(from, location, packet, 64.0);
   }

   public static void sendPacketNearby(Player from, Location location, Packet<?> packet, double radius) {
      List<Packet<?>> list = new ArrayList<>();
      list.add(packet);
      sendPacketsNearby(from, location, list, radius);
   }

   public static void sendPacketsNearby(Player from, Location location, Collection<Packet<?>> packets, double radius) {
      radius *= radius;
      World world = location.getWorld();

      for (Player ply : Bukkit.getServer().getOnlinePlayers()) {
         if (ply != null
            && world == ply.getWorld()
            && (from == null || ply.canSee(from))
            && !(location.distanceSquared(ply.getLocation(PACKET_CACHE_LOCATION)) > radius)) {
            for (Packet<?> packet : packets) {
               sendPacket(ply, packet);
            }
         }
      }
   }

   public static void sendPacketsNearby(Player from, Location location, Packet<?>... packets) {
      sendPacketsNearby(from, location, Arrays.asList(packets), 64.0);
   }

   public static void setSize(net.minecraft.server.v1_8_R3.Entity entity, float f, float f1, boolean justCreated) {
      if (f != entity.width || f1 != entity.length) {
         float f2 = entity.width;
         entity.width = f;
         entity.length = f1;
         entity.a(
            new AxisAlignedBB(
               entity.getBoundingBox().a,
               entity.getBoundingBox().b,
               entity.getBoundingBox().c,
               entity.getBoundingBox().a + entity.width,
               entity.getBoundingBox().b + entity.length,
               entity.getBoundingBox().c + entity.width
            )
         );
         if (entity.width > f2 && !justCreated && !entity.world.isClientSide) {
            entity.move((f2 - entity.width) / 2.0F, 0.0, (f2 - entity.width) / 2.0F);
         }
      }
   }

   public static void stopNavigation(NavigationAbstract navigation) {
      navigation.n();
   }

   public static void updateAI(EntityLiving entity) {
      if (entity instanceof EntityInsentient) {
         EntityInsentient handle = (EntityInsentient)entity;
         handle.getEntitySenses().a();
         updateNavigation(handle.getNavigation());
         handle.getControllerMove().c();
         handle.getControllerLook().a();
         handle.getControllerJump().b();
      } else if (entity instanceof EntityHumanNPC) {
         ((EntityHumanNPC)entity).updateAI();
      }
   }

   public static void updateNavigation(NavigationAbstract navigation) {
      navigation.k();
   }

   static {
      try {
         Field field = NMS.getField(EntityTypes.class, "f");
         ENTITY_CLASS_TO_INT = (Map<Class<?>, Integer>)field.get(null);
         field = NMS.getField(EntityTypes.class, "d");
         ENTITY_CLASS_TO_NAME = (Map<Class<?>, String>)field.get(null);
      } catch (Exception var2) {
         Messaging.logTr("citizens.nms-errors.getting-id-mapping", var2.getMessage());
      }

      try {
         MAKE_REQUEST = YggdrasilAuthenticationService.class.getDeclaredMethod("makeRequest", URL.class, Object.class, Class.class);
         MAKE_REQUEST.setAccessible(true);
      } catch (Exception var1) {
         var1.printStackTrace();
      }
   }

   private static class NavigationFieldWrapper implements MCTargetStrategy.TargetNavigator {
      private final NavigationAbstract navigation;
      private final NavigatorParameters parameters;
      private final Entity target;

      private NavigationFieldWrapper(NavigationAbstract navigation, Entity target, NavigatorParameters parameters) {
         this.navigation = navigation;
         this.target = target;
         this.parameters = parameters;
      }

      @Override
      public Iterable<Vector> getPath() {
         return new NMSImpl.NavigationIterable(this.navigation);
      }

      @Override
      public void setPath() {
         Location location = (Location)this.parameters.entityTargetLocationMapper().apply(this.target);
         if (location == null) {
            throw new IllegalStateException("mapper should not return null");
         } else {
            this.navigation.a(location.getX(), location.getY(), location.getZ(), this.parameters.speed());
         }
      }

      @Override
      public void stop() {
         NMSImpl.stopNavigation(this.navigation);
      }

      @Override
      public void update() {
         NMSImpl.updateNavigation(this.navigation);
      }
   }

   private static class NavigationIterable implements Iterable<Vector> {
      private final NavigationAbstract navigation;

      public NavigationIterable(NavigationAbstract nav) {
         this.navigation = nav;
      }

      @Override
      public Iterator<Vector> iterator() {
         final int npoints = this.navigation.j() == null ? 0 : this.navigation.j().d();
         return new Iterator<Vector>() {
            PathPoint curr = npoints > 0 ? NavigationIterable.this.navigation.j().a(0) : null;
            int i = 0;

            @Override
            public boolean hasNext() {
               return this.curr != null;
            }

            public Vector next() {
               PathPoint old = this.curr;
               this.curr = this.i + 1 < npoints ? NavigationIterable.this.navigation.j().a(++this.i) : null;
               return new Vector(old.a, old.b, old.c);
            }

            @Override
            public void remove() {
               throw new UnsupportedOperationException();
            }
         };
      }
   }
}
