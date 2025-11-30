package net.citizensnpcs.nms.v1_8_R3.entity;

import com.mojang.authlib.GameProfile;
import gnu.trove.map.hash.TIntObjectHashMap;
import java.io.IOException;
import java.net.Socket;
import java.util.List;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.NPCEnderTeleportEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Inventory;
import net.citizensnpcs.nms.v1_8_R3.network.EmptyNetHandler;
import net.citizensnpcs.nms.v1_8_R3.network.EmptyNetworkManager;
import net.citizensnpcs.nms.v1_8_R3.network.EmptySocket;
import net.citizensnpcs.nms.v1_8_R3.util.NMSImpl;
import net.citizensnpcs.nms.v1_8_R3.util.PlayerControllerJump;
import net.citizensnpcs.nms.v1_8_R3.util.PlayerControllerLook;
import net.citizensnpcs.nms.v1_8_R3.util.PlayerControllerMove;
import net.citizensnpcs.nms.v1_8_R3.util.PlayerNavigation;
import net.citizensnpcs.nms.v1_8_R3.util.PlayerlistTrackerEntry;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.npc.skin.SkinPacketTracker;
import net.citizensnpcs.npc.skin.SkinnableEntity;
import net.citizensnpcs.trait.Gravity;
import net.citizensnpcs.trait.SkinTrait;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.AttributeInstance;
import net.minecraft.server.v1_8_R3.Block;
import net.minecraft.server.v1_8_R3.BlockPosition;
import net.minecraft.server.v1_8_R3.DamageSource;
import net.minecraft.server.v1_8_R3.DataWatcher;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import net.minecraft.server.v1_8_R3.EnumProtocolDirection;
import net.minecraft.server.v1_8_R3.GenericAttributes;
import net.minecraft.server.v1_8_R3.ItemStack;
import net.minecraft.server.v1_8_R3.MinecraftServer;
import net.minecraft.server.v1_8_R3.NavigationAbstract;
import net.minecraft.server.v1_8_R3.NetworkManager;
import net.minecraft.server.v1_8_R3.Packet;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityEquipment;
import net.minecraft.server.v1_8_R3.PlayerInteractManager;
import net.minecraft.server.v1_8_R3.WorldServer;
import net.minecraft.server.v1_8_R3.WorldSettings.EnumGamemode;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

public class EntityHumanNPC extends EntityPlayer implements NPCHolder, SkinnableEntity {
   private PlayerControllerJump controllerJump;
   private PlayerControllerLook controllerLook;
   private PlayerControllerMove controllerMove;
   private final TIntObjectHashMap<ItemStack> equipmentCache = new TIntObjectHashMap();
   private int jumpTicks = 0;
   private PlayerNavigation navigation;
   private final CitizensNPC npc;
   private final Location packetLocationCache = new Location(null, 0.0, 0.0, 0.0);
   private final SkinPacketTracker skinTracker;
   private PlayerlistTrackerEntry trackerEntry;
   private int updateCounter = 0;
   private static final float EPSILON = 0.005F;
   private static final Location LOADED_LOCATION = new Location(null, 0.0, 0.0, 0.0);

   public EntityHumanNPC(MinecraftServer minecraftServer, WorldServer world, GameProfile gameProfile, PlayerInteractManager playerInteractManager, NPC npc) {
      super(minecraftServer, world, gameProfile, playerInteractManager);
      this.npc = (CitizensNPC)npc;
      if (npc != null) {
         this.skinTracker = new SkinPacketTracker(this);
         playerInteractManager.setGameMode(EnumGamemode.SURVIVAL);
         this.initialise(minecraftServer);
      } else {
         this.skinTracker = null;
      }
   }

   protected void a(double d0, boolean flag, Block block, BlockPosition blockposition) {
      if (this.npc == null || !this.npc.isFlyable()) {
         super.a(d0, flag, block, blockposition);
      }
   }

   public boolean a(EntityPlayer entityplayer) {
      return this.npc != null && this.trackerEntry == null ? false : super.a(entityplayer);
   }

   public boolean ae() {
      return this.npc == null ? super.ae() : this.npc.data().get("collidable", true);
   }

   public void collide(Entity entity) {
      super.collide(entity);
      if (this.npc != null) {
         Util.callCollisionEvent(this.npc, entity.getBukkitEntity());
      }
   }

   public boolean damageEntity(DamageSource damagesource, float f) {
      boolean damaged = super.damageEntity(damagesource, f);
      if (damaged && this.velocityChanged) {
         this.velocityChanged = false;
         Bukkit.getScheduler().runTask(CitizensAPI.getPlugin(), new Runnable() {
            @Override
            public void run() {
               EntityHumanNPC.this.velocityChanged = true;
            }
         });
      }

      return damaged;
   }

   public void die(DamageSource damagesource) {
      if (!this.dead) {
         super.die(damagesource);
         Bukkit.getScheduler().runTaskLater(CitizensAPI.getPlugin(), new Runnable() {
            @Override
            public void run() {
               EntityHumanNPC.this.world.removeEntity(EntityHumanNPC.this);
            }
         }, 35L);
      }
   }

   public void e(float f, float f1) {
      if (this.npc == null || !this.npc.isFlyable()) {
         super.e(f, f1);
      }
   }

   public void enderTeleportTo(double d0, double d1, double d2) {
      if (this.npc == null) {
         super.enderTeleportTo(d0, d1, d2);
      }

      NPCEnderTeleportEvent event = new NPCEnderTeleportEvent(this.npc);
      Bukkit.getPluginManager().callEvent(event);
      if (!event.isCancelled()) {
         super.enderTeleportTo(d0, d1, d2);
      }
   }

   public void g(double x, double y, double z) {
      Vector vector = Util.callPushEvent(this.npc, x, y, z);
      if (vector != null) {
         super.g(vector.getX(), vector.getY(), vector.getZ());
      }
   }

   public void g(float f, float f1) {
      if (this.npc != null && this.npc.isFlyable()) {
         NMSImpl.flyingMoveLogic(this, f, f1);
      } else {
         super.g(f, f1);
      }
   }

   public CraftPlayer getBukkitEntity() {
      if (this.npc != null && this.bukkitEntity == null) {
         this.bukkitEntity = new EntityHumanNPC.PlayerNPC(this);
      }

      return super.getBukkitEntity();
   }

   public PlayerControllerJump getControllerJump() {
      return this.controllerJump;
   }

   public PlayerControllerMove getControllerMove() {
      return this.controllerMove;
   }

   public DataWatcher getDataWatcher() {
      if (this.trackerEntry != null && this.trackerEntry.isUpdating()) {
         this.trackerEntry.updateLastPlayer();
      }

      return super.getDataWatcher();
   }

   public NavigationAbstract getNavigation() {
      return this.navigation;
   }

   @Override
   public NPC getNPC() {
      return this.npc;
   }

   @Override
   public String getSkinName() {
      String skinName = this.npc.getOrAddTrait(SkinTrait.class).getSkinName();
      if (skinName == null) {
         skinName = this.npc.getName();
      }

      return skinName.toLowerCase();
   }

   @Override
   public SkinPacketTracker getSkinTracker() {
      return this.skinTracker;
   }

   public boolean inBlock() {
      return this.npc != null && !this.noclip && !this.isSleeping() ? Util.inBlock(this.getBukkitEntity()) : super.inBlock();
   }

   private void initialise(MinecraftServer minecraftServer) {
      Socket socket = new EmptySocket();
      NetworkManager conn = null;

      try {
         NetworkManager var6 = new EmptyNetworkManager(EnumProtocolDirection.CLIENTBOUND);
         this.playerConnection = new EmptyNetHandler(minecraftServer, var6, this);
         var6.a(this.playerConnection);
         socket.close();
      } catch (IOException var5) {
      }

      AttributeInstance range = this.getAttributeInstance(GenericAttributes.FOLLOW_RANGE);
      if (range == null) {
         range = this.getAttributeMap().b(GenericAttributes.FOLLOW_RANGE);
      }

      range.setValue(Settings.Setting.DEFAULT_PATHFINDING_RANGE.asDouble());
      this.controllerJump = new PlayerControllerJump(this);
      this.controllerLook = new PlayerControllerLook(this);
      this.controllerMove = new PlayerControllerMove(this);
      this.navigation = new PlayerNavigation(this, this.world);
      this.invulnerableTicks = 0;
      NMS.setStepHeight(this.getBukkitEntity(), 1.0F);
      this.setSkinFlags((byte)-1);
   }

   public boolean isNavigating() {
      return this.npc.getNavigator().isNavigating();
   }

   public boolean k_() {
      return this.npc != null && this.npc.isFlyable() ? false : super.k_();
   }

   public void l() {
      if (this.npc == null) {
         super.l();
      } else {
         boolean navigating = this.npc.getNavigator().isNavigating();
         if (!navigating
            && this.getBukkitEntity() != null
            && (!this.npc.hasTrait(Gravity.class) || this.npc.getOrAddTrait(Gravity.class).hasGravity())
            && Util.isLoaded(this.getBukkitEntity().getLocation(LOADED_LOCATION))) {
            this.g(0.0F, 0.0F);
         }

         if (Math.abs(this.motX) < 0.005F && Math.abs(this.motY) < 0.005F && Math.abs(this.motZ) < 0.005F) {
            this.motX = this.motY = this.motZ = 0.0;
         }

         if (navigating) {
            if (!NMSImpl.isNavigationFinished(this.navigation)) {
               NMSImpl.updateNavigation(this.navigation);
            }

            this.moveOnCurrentHeading();
         }

         NMSImpl.updateAI(this);
         if (!this.world.isClientSide) {
            this.b(0, this.fireTicks > 0);
         }

         this.ay = this.az;
         this.aE = this.aF;
         if (this.hurtTicks > 0) {
            this.hurtTicks--;
         }

         this.bi();
         this.aU = this.aT;
         this.aJ = this.aI;
         this.aL = this.aK;
         this.lastYaw = this.yaw;
         this.lastPitch = this.pitch;
      }
   }

   private void moveOnCurrentHeading() {
      if (this.aY) {
         if (this.onGround && this.jumpTicks == 0) {
            this.bF();
            this.jumpTicks = 10;
         }
      } else {
         this.jumpTicks = 0;
      }

      this.aZ *= 0.98F;
      this.ba *= 0.98F;
      this.bb *= 0.9F;
      this.g(this.aZ, this.ba);
      NMS.setHeadYaw(this.getBukkitEntity(), this.yaw);
      if (this.jumpTicks > 0) {
         this.jumpTicks--;
      }
   }

   public void setMoveDestination(double x, double y, double z, double speed) {
      this.controllerMove.a(x, y, z, speed);
   }

   public void setShouldJump() {
      this.controllerJump.a();
   }

   @Override
   public void setSkinFlags(byte flags) {
      this.getDataWatcher().watch(10, flags);
   }

   @Override
   public void setSkinName(String name) {
      this.npc.getOrAddTrait(SkinTrait.class).setSkinName(name);
   }

   @Override
   public void setSkinName(String name, boolean forceUpdate) {
      this.npc.getOrAddTrait(SkinTrait.class).setSkinName(name, forceUpdate);
   }

   @Override
   public void setSkinPersistent(String skinName, String signature, String data) {
      this.npc.getOrAddTrait(SkinTrait.class).setSkinPersistent(skinName, signature, data);
   }

   public void setTargetLook(Entity target, float yawOffset, float renderOffset) {
      this.controllerLook.a(target, yawOffset, renderOffset);
   }

   public void setTargetLook(Location target) {
      this.controllerLook.a(target.getX(), target.getY(), target.getZ(), 10.0F, 40.0F);
   }

   public void setTracked(PlayerlistTrackerEntry trackerEntry) {
      this.trackerEntry = trackerEntry;
   }

   public void t_() {
      super.t_();
      if (this.npc != null) {
         if (this.updateCounter + 1 > Settings.Setting.PACKET_UPDATE_DELAY.asInt()) {
            this.updateEffects = true;
         }

         this.noclip = this.isSpectator();
         Bukkit.getServer().getPluginManager().unsubscribeFromPermission("bukkit.broadcast.user", this.bukkitEntity);
         boolean navigating = this.npc.getNavigator().isNavigating();
         this.updatePackets(navigating);
         if (this.noDamageTicks > 0) {
            this.noDamageTicks--;
         }

         this.npc.update();
      }
   }

   public void updateAI() {
      this.controllerMove.c();
      this.controllerLook.a();
      this.controllerJump.b();
   }

   private void updatePackets(boolean navigating) {
      this.updateCounter++;
      boolean itemChanged = false;

      for (int slot = 0; slot < this.inventory.armor.length; slot++) {
         ItemStack equipment = this.getEquipment(slot);
         ItemStack cache = (ItemStack)this.equipmentCache.get(slot);
         if ((cache != null || equipment != null) && (cache == null ^ equipment == null || !ItemStack.equals(cache, equipment))) {
            itemChanged = true;
         }

         this.equipmentCache.put(slot, equipment);
      }

      if (this.updateCounter++ > Settings.Setting.PACKET_UPDATE_DELAY.asInt() || itemChanged) {
         this.updateCounter = 0;
         Location current = this.getBukkitEntity().getLocation(this.packetLocationCache);
         Packet<?>[] packets = new Packet[this.inventory.armor.length];

         for (int i = 0; i < this.inventory.armor.length; i++) {
            packets[i] = new PacketPlayOutEntityEquipment(this.getId(), i, this.getEquipment(i));
         }

         NMSImpl.sendPacketsNearby(this.getBukkitEntity(), current, packets);
      }
   }

   public void updatePathfindingRange(float pathfindingRange) {
      this.navigation.setRange(pathfindingRange);
   }

   public static class PlayerNPC extends CraftPlayer implements NPCHolder, SkinnableEntity {
      private final CraftServer cserver;
      private final CitizensNPC npc;

      private PlayerNPC(EntityHumanNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
         this.cserver = (CraftServer)Bukkit.getServer();
         this.npc.getOrAddTrait(Inventory.class);
      }

      @Override
      public Player getBukkitEntity() {
         return this;
      }

      public EntityHumanNPC getHandle() {
         return (EntityHumanNPC)this.entity;
      }

      public List<MetadataValue> getMetadata(String metadataKey) {
         return this.cserver.getEntityMetadata().getMetadata(this, metadataKey);
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      @Override
      public String getSkinName() {
         return ((SkinnableEntity)this.entity).getSkinName();
      }

      @Override
      public SkinPacketTracker getSkinTracker() {
         return ((SkinnableEntity)this.entity).getSkinTracker();
      }

      public boolean hasMetadata(String metadataKey) {
         return this.cserver.getEntityMetadata().hasMetadata(this, metadataKey);
      }

      public void removeMetadata(String metadataKey, Plugin owningPlugin) {
         this.cserver.getEntityMetadata().removeMetadata(this, metadataKey, owningPlugin);
      }

      public void setMetadata(String metadataKey, MetadataValue newMetadataValue) {
         this.cserver.getEntityMetadata().setMetadata(this, metadataKey, newMetadataValue);
      }

      @Override
      public void setSkinFlags(byte flags) {
         ((SkinnableEntity)this.entity).setSkinFlags(flags);
      }

      @Override
      public void setSkinName(String name) {
         ((SkinnableEntity)this.entity).setSkinName(name);
      }

      @Override
      public void setSkinName(String skinName, boolean forceUpdate) {
         ((SkinnableEntity)this.entity).setSkinName(skinName, forceUpdate);
      }

      @Override
      public void setSkinPersistent(String skinName, String signature, String data) {
         ((SkinnableEntity)this.entity).setSkinPersistent(skinName, signature, data);
      }
   }
}
