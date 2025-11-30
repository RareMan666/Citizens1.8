package net.citizensnpcs.nms.v1_8_R3.entity;

import net.citizensnpcs.api.event.NPCEnderTeleportEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.util.NMSImpl;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityEnderDragon;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEnderDragon;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.entity.EnderDragon;
import org.bukkit.util.Vector;

public class EnderDragonController extends MobEntityController {
   public EnderDragonController() {
      super(EnderDragonController.EntityEnderDragonNPC.class);
   }

   public EnderDragon getBukkitEntity() {
      return (EnderDragon)super.getBukkitEntity();
   }

   public static class EnderDragonNPC extends CraftEnderDragon implements NPCHolder {
      private final CitizensNPC npc;

      public EnderDragonNPC(EnderDragonController.EntityEnderDragonNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }
   }

   public static class EntityEnderDragonNPC extends EntityEnderDragon implements NPCHolder {
      private final CitizensNPC npc;

      public EntityEnderDragonNPC(World world) {
         this(world, null);
      }

      public EntityEnderDragonNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
         if (npc != null) {
            NMSImpl.clearGoals(this.goalSelector, this.targetSelector);
         }
      }

      protected String bp() {
         return NMSImpl.getSoundEffect(this.npc, super.bp(), "death-sound");
      }

      protected String bo() {
         return NMSImpl.getSoundEffect(this.npc, super.bo(), "hurt-sound");
      }

      public void collide(Entity entity) {
         super.collide(entity);
         if (this.npc != null) {
            Util.callCollisionEvent(this.npc, entity.getBukkitEntity());
         }
      }

      public boolean d(NBTTagCompound save) {
         return this.npc == null ? super.d(save) : false;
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

      protected String z() {
         return NMSImpl.getSoundEffect(this.npc, super.z(), "ambient-sound");
      }

      public CraftEntity getBukkitEntity() {
         if (this.npc != null && !(this.bukkitEntity instanceof NPCHolder)) {
            this.bukkitEntity = new EnderDragonController.EnderDragonNPC(this);
         }

         return super.getBukkitEntity();
      }

      private float getCorrectYaw(double tX, double tZ) {
         if (this.locZ > tZ) {
            return (float)(-Math.toDegrees(Math.atan((this.locX - tX) / (this.locZ - tZ))));
         } else {
            return this.locZ < tZ ? (float)(-Math.toDegrees(Math.atan((this.locX - tX) / (this.locZ - tZ)))) + 180.0F : this.yaw;
         }
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public boolean cc() {
         if (this.npc == null) {
            return super.cc();
         } else {
            boolean protectedDefault = this.npc.data().get("protected", true);
            if (protectedDefault && this.npc.data().get("protected-leash", protectedDefault)) {
               if (super.cc()) {
                  this.unleash(true, false);
               }

               return false;
            } else {
               return super.cc();
            }
         }
      }

      protected void D() {
         if (this.npc == null) {
            super.D();
         }
      }

      public void m() {
         if (this.npc != null) {
            this.npc.update();
            if (this.motX != 0.0 || this.motY != 0.0 || this.motZ != 0.0) {
               this.motX *= 0.98;
               this.motY *= 0.98;
               this.motZ *= 0.98;
               this.yaw = this.getCorrectYaw(this.locX + this.motX, this.locZ + this.motZ);
               this.setPosition(this.locX + this.motX, this.locY + this.motY, this.locZ + this.motZ);
            }
         } else {
            super.m();
         }
      }
   }
}
