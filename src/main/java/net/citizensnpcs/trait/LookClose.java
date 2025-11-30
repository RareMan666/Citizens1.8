package net.citizensnpcs.trait;

import java.util.Random;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.command.CommandConfigurable;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.event.NPCLookCloseChangeTargetEvent;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.potion.PotionEffectType;

@TraitName("lookclose")
public class LookClose extends Trait implements Toggleable, CommandConfigurable {
   @Persist("disablewhilenavigating")
   private boolean disableWhileNavigating = Settings.Setting.DISABLE_LOOKCLOSE_WHILE_NAVIGATING.asBoolean();
   @Persist("enabled")
   private boolean enabled = Settings.Setting.DEFAULT_LOOK_CLOSE.asBoolean();
   @Persist
   private boolean enableRandomLook = Settings.Setting.DEFAULT_RANDOM_LOOK_CLOSE.asBoolean();
   private Player lookingAt;
   @Persist
   private int randomLookDelay = Settings.Setting.DEFAULT_RANDOM_LOOK_DELAY.asInt();
   @Persist
   private float[] randomPitchRange = new float[]{-10.0F, 0.0F};
   @Persist
   private float[] randomYawRange = new float[]{0.0F, 360.0F};
   private double range = Settings.Setting.DEFAULT_LOOK_CLOSE_RANGE.asDouble();
   @Persist("realisticlooking")
   private boolean realisticLooking = Settings.Setting.DEFAULT_REALISTIC_LOOKING.asBoolean();
   private int t;
   private static final Location CACHE_LOCATION = new Location(null, 0.0, 0.0, 0.0);
   private static final Location NPC_LOCATION = new Location(null, 0.0, 0.0, 0.0);
   private static final Location PLAYER_LOCATION = new Location(null, 0.0, 0.0, 0.0);

   public LookClose() {
      super("lookclose");
   }

   private boolean canSee(Player player) {
      return this.realisticLooking && this.npc.getEntity() instanceof LivingEntity
         ? ((LivingEntity)this.npc.getEntity()).hasLineOfSight(player)
         : player != null && player.isValid();
   }

   public boolean canSeeTarget() {
      return this.canSee(this.lookingAt);
   }

   @Override
   public void configure(CommandContext args) throws CommandException {
      try {
         this.range = args.getFlagDouble("range", args.getFlagDouble("r", this.range));
      } catch (NumberFormatException var3) {
         throw new CommandException("citizens.commands.invalid-number");
      }

      this.realisticLooking = args.hasFlag('r');
   }

   public boolean disableWhileNavigating() {
      return this.disableWhileNavigating;
   }

   public void findNewTarget() {
      double min = this.range * this.range;
      Player old = this.lookingAt;

      for (Entity entity : this.npc.getEntity().getNearbyEntities(this.range, this.range, this.range)) {
         if (entity instanceof Player) {
            Player player = (Player)entity;
            Location location = player.getLocation(CACHE_LOCATION);
            if (location.getWorld() == NPC_LOCATION.getWorld()) {
               double dist = location.distanceSquared(NPC_LOCATION);
               if (!(dist > min) && CitizensAPI.getNPCRegistry().getNPC(entity) == null && !this.isInvisible(player)) {
                  min = dist;
                  this.lookingAt = player;
               }
            }
         }
      }

      if (old != this.lookingAt) {
         NPCLookCloseChangeTargetEvent event = new NPCLookCloseChangeTargetEvent(this.npc, old, this.lookingAt);
         Bukkit.getPluginManager().callEvent(event);
         if (this.lookingAt != event.getNewTarget() && event.getNewTarget() != null && !this.isValid(event.getNewTarget())) {
            return;
         }

         this.lookingAt = event.getNewTarget();
      }
   }

   public int getRandomLookDelay() {
      return this.randomLookDelay;
   }

   public float[] getRandomLookPitchRange() {
      return this.randomPitchRange;
   }

   public float[] getRandomLookYawRange() {
      return this.randomYawRange;
   }

   public double getRange() {
      return this.range;
   }

   public Player getTarget() {
      return this.lookingAt;
   }

   private boolean isEqual(float[] array) {
      return Math.abs(array[0] - array[1]) < 0.001;
   }

   private boolean isInvisible(Player player) {
      return player.getGameMode() == GameMode.SPECTATOR
         || player.hasPotionEffect(PotionEffectType.INVISIBILITY)
         || this.isPluginVanished(player)
         || !this.canSee(player);
   }

   private boolean isPluginVanished(Player player) {
      for (MetadataValue meta : player.getMetadata("vanished")) {
         if (meta.asBoolean()) {
            return true;
         }
      }

      return false;
   }

   public boolean isRandomLook() {
      return this.enableRandomLook;
   }

   private boolean isValid(Player entity) {
      return entity.isOnline()
         && entity.isValid()
         && entity.getWorld() == this.npc.getEntity().getWorld()
         && entity.getLocation(PLAYER_LOCATION).distanceSquared(NPC_LOCATION) < this.range * this.range
         && !this.isInvisible(entity);
   }

   @Override
   public void load(DataKey key) {
      this.range = key.getDouble("range");
   }

   public void lookClose(boolean lookClose) {
      this.enabled = lookClose;
   }

   @Override
   public void onDespawn() {
      NPCLookCloseChangeTargetEvent event = new NPCLookCloseChangeTargetEvent(this.npc, this.lookingAt, null);
      Bukkit.getPluginManager().callEvent(event);
      if (event.getNewTarget() != null && this.isValid(event.getNewTarget())) {
         this.lookingAt = event.getNewTarget();
      } else {
         this.lookingAt = null;
      }
   }

   private void randomLook() {
      Random rand = new Random();
      float pitch = this.isEqual(this.randomPitchRange)
         ? this.randomPitchRange[0]
         : rand.doubles(this.randomPitchRange[0], this.randomPitchRange[1]).iterator().next().floatValue();
      float yaw = this.isEqual(this.randomYawRange)
         ? this.randomYawRange[0]
         : rand.doubles(this.randomYawRange[0], this.randomYawRange[1]).iterator().next().floatValue();
      Util.assumePose(this.npc.getEntity(), yaw, pitch);
   }

   @Override
   public void run() {
      if (this.enabled && this.npc.isSpawned()) {
         if (!this.npc.getNavigator().isNavigating() || !this.disableWhileNavigating()) {
            this.npc.getEntity().getLocation(NPC_LOCATION);
            if (this.tryInvalidateTarget()) {
               this.findNewTarget();
            }

            if (this.npc.getNavigator().isNavigating()) {
               this.npc.getNavigator().setPaused(this.lookingAt != null);
            } else if (this.lookingAt == null && this.enableRandomLook && this.t <= 0) {
               this.randomLook();
               this.t = this.randomLookDelay;
            }

            this.t--;
            if (this.lookingAt != null) {
               Util.faceEntity(this.npc.getEntity(), this.lookingAt);
               if (this.npc.getEntity().getType().name().equals("SHULKER")) {
                  NMS.setPeekShulker(
                     this.npc.getEntity(), 100 - (int)Math.floor(this.npc.getStoredLocation().distanceSquared(this.lookingAt.getLocation(PLAYER_LOCATION)))
                  );
               }
            }
         }
      }
   }

   @Override
   public void save(DataKey key) {
      key.setDouble("range", this.range);
   }

   public void setDisableWhileNavigating(boolean set) {
      this.disableWhileNavigating = set;
   }

   public void setRandomLook(boolean enableRandomLook) {
      this.enableRandomLook = enableRandomLook;
   }

   public void setRandomLookDelay(int delay) {
      this.randomLookDelay = delay;
   }

   public void setRandomLookPitchRange(float min, float max) {
      this.randomPitchRange = new float[]{min, max};
   }

   public void setRandomLookYawRange(float min, float max) {
      this.randomYawRange = new float[]{min, max};
   }

   public void setRange(int range) {
      this.range = range;
   }

   public void setRealisticLooking(boolean realistic) {
      this.realisticLooking = realistic;
   }

   @Override
   public boolean toggle() {
      this.enabled = !this.enabled;
      return this.enabled;
   }

   @Override
   public String toString() {
      return "LookClose{" + this.enabled + "}";
   }

   private boolean tryInvalidateTarget() {
      if (this.lookingAt == null) {
         return true;
      } else {
         if (!this.isValid(this.lookingAt)) {
            NPCLookCloseChangeTargetEvent event = new NPCLookCloseChangeTargetEvent(this.npc, this.lookingAt, null);
            Bukkit.getPluginManager().callEvent(event);
            if (event.getNewTarget() != null && this.isValid(event.getNewTarget())) {
               this.lookingAt = event.getNewTarget();
            } else {
               this.lookingAt = null;
            }
         }

         return this.lookingAt == null;
      }
   }

   public boolean useRealisticLooking() {
      return this.realisticLooking;
   }
}
