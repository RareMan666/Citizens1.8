package net.citizensnpcs.npc;

import com.google.common.base.Preconditions;
import com.google.common.base.Throwables;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.SetMultimap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;
import net.citizensnpcs.NPCNeedsRespawnEvent;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.Navigator;
import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.event.NPCDespawnEvent;
import net.citizensnpcs.api.event.NPCSpawnEvent;
import net.citizensnpcs.api.event.SpawnReason;
import net.citizensnpcs.api.npc.AbstractNPC;
import net.citizensnpcs.api.npc.BlockBreaker;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.trait.MobType;
import net.citizensnpcs.api.trait.trait.Spawned;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.npc.ai.CitizensNavigator;
import net.citizensnpcs.npc.skin.SkinnableEntity;
import net.citizensnpcs.trait.CurrentLocation;
import net.citizensnpcs.trait.Gravity;
import net.citizensnpcs.trait.HologramTrait;
import net.citizensnpcs.trait.ScoreboardTrait;
import net.citizensnpcs.util.ChunkCoord;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.PlayerUpdateTask;
import net.citizensnpcs.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scoreboard.Team;

public class CitizensNPC extends AbstractNPC {
   private ChunkCoord cachedCoord;
   private EntityController entityController;
   private final CitizensNavigator navigator = new CitizensNavigator(this);
   private int updateCounter = 0;
   private static final Location CACHE_LOCATION = new Location(null, 0.0, 0.0, 0.0);
   private static final SetMultimap<ChunkCoord, NPC> CHUNK_LOADERS = HashMultimap.create();
   private static final String NPC_METADATA_MARKER = "NPC";
   private static boolean SUPPORT_GLOWING = true;
   private static boolean SUPPORT_SILENT = true;

   public CitizensNPC(UUID uuid, int id, String name, EntityController entityController, NPCRegistry registry) {
      super(uuid, id, name, registry);
      Preconditions.checkNotNull(entityController);
      this.entityController = entityController;
   }

   @Override
   public boolean despawn(DespawnReason reason) {
      if (!this.isSpawned() && reason != DespawnReason.DEATH) {
         Messaging.debug("Tried to despawn", this.getId(), "while already despawned, DespawnReason." + reason);
         if (reason == DespawnReason.REMOVAL) {
            Bukkit.getPluginManager().callEvent(new NPCDespawnEvent(this, reason));
         }

         if (reason == DespawnReason.RELOAD) {
            this.unloadEvents();
         }

         return true;
      } else {
         NPCDespawnEvent event = new NPCDespawnEvent(this, reason);
         if (reason == DespawnReason.CHUNK_UNLOAD) {
            event.setCancelled(Settings.Setting.KEEP_CHUNKS_LOADED.asBoolean());
         }

         Bukkit.getPluginManager().callEvent(event);
         if (event.isCancelled() && reason != DespawnReason.DEATH) {
            Messaging.debug(
               "Couldn't despawn", this.getId(), "due to despawn event cancellation. Will load chunk.", this.getEntity().isValid(), ", DespawnReason." + reason
            );
            return false;
         } else {
            boolean keepSelected = this.getOrAddTrait(Spawned.class).shouldSpawn();
            if (!keepSelected) {
               this.data().remove("selectors");
            }

            if (this.getEntity() instanceof Player) {
               PlayerUpdateTask.deregisterPlayer(this.getEntity());
            }

            this.navigator.onDespawn();
            if (reason == DespawnReason.RELOAD) {
               this.unloadEvents();
            }

            for (Trait trait : new ArrayList<>(this.traits.values())) {
               trait.onDespawn();
            }

            Messaging.debug("Despawned", this.getId(), "DespawnReason." + reason);
            if (reason == DespawnReason.DEATH) {
               this.entityController.setEntity(null);
            } else {
               this.entityController.remove();
            }

            return true;
         }
      }
   }

   @Override
   public void destroy() {
      super.destroy();
      this.resetCachedCoord();
   }

   @Override
   public void faceLocation(Location location) {
      if (this.isSpawned()) {
         Util.faceLocation(this.getEntity(), location);
      }
   }

   @Override
   public BlockBreaker getBlockBreaker(Block targetBlock, BlockBreaker.BlockBreakerConfiguration config) {
      return NMS.getBlockBreaker(this.getEntity(), targetBlock, config);
   }

   @Override
   public Entity getEntity() {
      return this.entityController == null ? null : this.entityController.getBukkitEntity();
   }

   @Override
   public Navigator getNavigator() {
      return this.navigator;
   }

   @Override
   public Location getStoredLocation() {
      return this.isSpawned() ? this.getEntity().getLocation() : this.getOrAddTrait(CurrentLocation.class).getLocation();
   }

   @Override
   public boolean isFlyable() {
      this.updateFlyableState();
      return super.isFlyable();
   }

   @Override
   public boolean isSpawned() {
      return this.getEntity() != null && NMS.isValid(this.getEntity());
   }

   @Override
   public void load(DataKey root) {
      super.load(root);
      CurrentLocation spawnLocation = this.getOrAddTrait(CurrentLocation.class);
      if (this.getOrAddTrait(Spawned.class).shouldSpawn() && spawnLocation.getLocation() != null) {
         if (spawnLocation.getLocation() != null) {
            this.spawn(spawnLocation.getLocation(), SpawnReason.RESPAWN);
         } else {
            Messaging.debug("Tried to spawn", this.getId(), "on load but world was null");
         }
      }

      this.navigator.load(root.getRelative("navigator"));
   }

   @Override
   public boolean requiresNameHologram() {
      return super.requiresNameHologram() || this.getEntityType() != EntityType.ARMOR_STAND && Settings.Setting.ALWAYS_USE_NAME_HOLOGRAM.asBoolean();
   }

   private void resetCachedCoord() {
      if (this.cachedCoord != null) {
         CHUNK_LOADERS.remove("NPC", CHUNK_LOADERS);
         CHUNK_LOADERS.remove(this.cachedCoord, this);
         if (CHUNK_LOADERS.get(this.cachedCoord).size() == 0) {
            this.cachedCoord.setForceLoaded(false);
         }

         this.cachedCoord = null;
      }
   }

   @Override
   public void save(DataKey root) {
      super.save(root);
      if (this.data().get("should-save", true)) {
         this.navigator.save(root.getRelative("navigator"));
      }
   }

   @Override
   public void setBukkitEntityType(EntityType type) {
      EntityController controller = EntityControllers.createForType(type);
      if (controller == null) {
         throw new IllegalArgumentException("Unsupported entity type " + type);
      } else {
         this.setEntityController(controller);
      }
   }

   public void setEntityController(EntityController newController) {
      Preconditions.checkNotNull(newController);
      boolean wasSpawned = this.isSpawned();
      Location prev = null;
      if (wasSpawned) {
         prev = this.getEntity().getLocation(CACHE_LOCATION);
         this.despawn(DespawnReason.PENDING_RESPAWN);
      }

      this.entityController = newController;
      if (wasSpawned) {
         this.spawn(prev, SpawnReason.RESPAWN);
      }
   }

   @Override
   public void setFlyable(boolean flyable) {
      super.setFlyable(flyable);
      this.updateFlyableState();
   }

   @Override
   public void setName(String name) {
      super.setName(name);
      if (this.requiresNameHologram() && !this.hasTrait(HologramTrait.class)) {
         this.addTrait(HologramTrait.class);
      }
   }

   @Override
   public boolean spawn(Location at) {
      return this.spawn(at, SpawnReason.PLUGIN);
   }

   @Override
   public boolean spawn(Location at, SpawnReason reason) {
      Preconditions.checkNotNull(at, "location cannot be null");
      Preconditions.checkNotNull(reason, "reason cannot be null");
      if (this.isSpawned()) {
         Messaging.debug("Tried to spawn", this.getId(), "while already spawned. SpawnReason." + reason);
         return false;
      } else if (at.getWorld() == null) {
         Messaging.debug("Tried to spawn", this.getId(), "but the world was null. SpawnReason." + reason);
         return false;
      } else {
         at = at.clone();
         if (reason == SpawnReason.CHUNK_LOAD || reason == SpawnReason.COMMAND) {
            at.getChunk().load();
         }

         this.getOrAddTrait(CurrentLocation.class).setLocation(at);
         this.entityController.spawn(at.clone(), this);
         this.getEntity().setMetadata("NPC", new FixedMetadataValue(CitizensAPI.getPlugin(), true));
         boolean loaded = Util.isLoaded(at);
         boolean couldSpawn = !loaded ? false : NMS.addEntityToWorld(this.getEntity(), org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.CUSTOM);
         if (!couldSpawn) {
            if (Messaging.isDebugging()) {
               Messaging.debug("Retrying spawn of", this.getId(), "later, SpawnReason." + reason + ". Was loaded", loaded, "is loaded", Util.isLoaded(at));
            }

            this.entityController.remove();
            Bukkit.getPluginManager().callEvent(new NPCNeedsRespawnEvent(this, at));
            return false;
         } else {
            SkinnableEntity skinnable = this.getEntity() instanceof SkinnableEntity ? (SkinnableEntity)this.getEntity() : null;
            if (skinnable != null) {
               skinnable.getSkinTracker().onSpawnNPC();
            }

            this.getEntity().teleport(at);
            NMS.setHeadYaw(this.getEntity(), at.getYaw());
            NMS.setBodyYaw(this.getEntity(), at.getYaw());
            this.getOrAddTrait(CurrentLocation.class).setLocation(at);
            this.getOrAddTrait(Spawned.class).setSpawned(true);
            NPCSpawnEvent spawnEvent = new NPCSpawnEvent(this, at, reason);
            Bukkit.getPluginManager().callEvent(spawnEvent);
            if (spawnEvent.isCancelled()) {
               this.entityController.remove();
               Messaging.debug("Couldn't spawn", this.getId(), "SpawnReason." + reason + " due to event cancellation.");
               return false;
            } else {
               this.navigator.onSpawn();
               Collection<Trait> onSpawn = this.traits.values();

               for (Trait trait : onSpawn.toArray(new Trait[onSpawn.size()])) {
                  try {
                     trait.onSpawn();
                  } catch (Throwable var13) {
                     Messaging.severeTr("citizens.notifications.trait-onspawn-failed", trait.getName(), this.getId());
                     var13.printStackTrace();
                  }
               }

               if (this.getEntity() instanceof LivingEntity) {
                  LivingEntity entity = (LivingEntity)this.getEntity();
                  entity.setRemoveWhenFarAway(false);
                  if (NMS.getStepHeight(entity) < 1.0F) {
                     NMS.setStepHeight(entity, 1.0F);
                  }

                  if (this.getEntity() instanceof Player) {
                     NMS.replaceTrackerEntry((Player)this.getEntity());
                     PlayerUpdateTask.registerPlayer(this.getEntity());
                  }
               }

               if (this.requiresNameHologram() && !this.hasTrait(HologramTrait.class)) {
                  this.addTrait(HologramTrait.class);
               }

               this.updateFlyableState();
               this.updateCustomName();
               Messaging.debug("Spawned", this.getId(), "SpawnReason." + reason);
               return true;
            }
         }
      }
   }

   @Override
   public void teleport(Location location, TeleportCause reason) {
      super.teleport(location, reason);
      if (this.isSpawned()) {
         Location npcLoc = this.getEntity().getLocation(CACHE_LOCATION);
         if (this.isSpawned() && npcLoc.getWorld() == location.getWorld() && npcLoc.distanceSquared(location) < 1.0) {
            NMS.setHeadYaw(this.getEntity(), location.getYaw());
         }
      }
   }

   @Override
   public void update() {
      try {
         super.update();
         if (!this.isSpawned()) {
            this.resetCachedCoord();
            return;
         }

         if (this.data().get("swim", true)) {
            NMS.trySwim(this.getEntity());
         }

         this.navigator.run();
          SUPPORT_GLOWING = false;

         boolean isLiving = this.getEntity() instanceof LivingEntity;
         if (this.updateCounter++ > Settings.Setting.PACKET_UPDATE_DELAY.asInt()) {
            if (Settings.Setting.KEEP_CHUNKS_LOADED.asBoolean()) {
               ChunkCoord currentCoord = new ChunkCoord(this.getStoredLocation());
               if (!currentCoord.equals(this.cachedCoord)) {
                  this.resetCachedCoord();
                  currentCoord.setForceLoaded(true);
                  CHUNK_LOADERS.put(currentCoord, this);
                  this.cachedCoord = currentCoord;
               }
            }

            if (isLiving) {
               this.updateCustomName();
            }

            this.updateCounter = 0;
         }

         String nameplateVisible = this.data().get("nameplate-visible", true).toString();
         if (this.requiresNameHologram()) {
            nameplateVisible = "false";
         }

         this.getEntity().setCustomNameVisible(Boolean.parseBoolean(nameplateVisible));
         if (isLiving) {
            NMS.setKnockbackResistance((LivingEntity)this.getEntity(), this.data().get("protected", true) ? 1.0 : 0.0);
         }

          SUPPORT_SILENT = false;
      } catch (Exception var6) {
         Throwable error = Throwables.getRootCause(var6);
         Messaging.logTr("citizens.notifications.exception-updating-npc", this.getId(), error.getMessage());
         error.printStackTrace();
      }
   }

   private void updateCustomName() {
      boolean nameVisibility = false;
      if (!this.getEntity().isCustomNameVisible() && !this.data().get("nameplate-visible", true).toString().equals("hover")) {
         this.getEntity().setCustomName("");
      } else if (!this.requiresNameHologram()) {
         nameVisibility = true;
         this.getEntity().setCustomName(this.getFullName());
      }

      String teamName = this.data().get("fake-scoreboard-team-name", "");
      Team team = null;
      if (this.getEntity() instanceof Player && teamName.length() != 0 && (team = Util.getDummyScoreboard().getTeam(teamName)) != null) {
         if (!Settings.Setting.USE_SCOREBOARD_TEAMS.asBoolean()) {
            team.unregister();
            this.data().remove("fake-scoreboard-team-name");
         } else {
            this.getOrAddTrait(ScoreboardTrait.class).apply(team, nameVisibility);
         }
      }
   }

   private void updateFlyableState() {
      EntityType type = this.isSpawned() ? this.getEntity().getType() : this.getOrAddTrait(MobType.class).getType();
      if (type != null) {
         if (Util.isAlwaysFlyable(type)) {
            if (!this.data().has("flyable")) {
               this.data().setPersistent("flyable", true);
            }

            if (!this.hasTrait(Gravity.class)) {
               this.getOrAddTrait(Gravity.class).setEnabled(true);
            }
         }
      }
   }
}
