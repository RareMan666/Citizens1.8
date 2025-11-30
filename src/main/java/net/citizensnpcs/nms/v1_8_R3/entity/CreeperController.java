package net.citizensnpcs.nms.v1_8_R3.entity;

import net.citizensnpcs.api.event.NPCEnderTeleportEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.util.NMSImpl;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.Block;
import net.minecraft.server.v1_8_R3.BlockPosition;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityCreeper;
import net.minecraft.server.v1_8_R3.EntityHuman;
import net.minecraft.server.v1_8_R3.EntityLightning;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftCreeper;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.entity.Creeper;
import org.bukkit.util.Vector;

public class CreeperController extends MobEntityController {
   public CreeperController() {
      super(CreeperController.EntityCreeperNPC.class);
   }

   public Creeper getBukkitEntity() {
      return (Creeper)super.getBukkitEntity();
   }

   public static class CreeperNPC extends CraftCreeper implements NPCHolder {
      private final CitizensNPC npc;

      public CreeperNPC(CreeperController.EntityCreeperNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }
   }

   public static class EntityCreeperNPC extends EntityCreeper implements NPCHolder {
      private boolean allowPowered;
      private final CitizensNPC npc;

      public EntityCreeperNPC(World world) {
         this(world, null);
      }

      public EntityCreeperNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
         if (npc != null) {
            NMSImpl.clearGoals(this.goalSelector, this.targetSelector);
         }
      }

      protected void a(double d0, boolean flag, Block block, BlockPosition blockposition) {
         if (this.npc == null || !this.npc.isFlyable()) {
            super.a(d0, flag, block, blockposition);
         }
      }

      protected boolean a(EntityHuman entityhuman) {
         return this.npc != null && this.npc.data().get("protected", true) ? false : super.a(entityhuman);
      }

      protected String bo() {
         return NMSImpl.getSoundEffect(this.npc, super.bo(), "hurt-sound");
      }

      protected String bp() {
         return NMSImpl.getSoundEffect(this.npc, super.bp(), "death-sound");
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

      public void collide(Entity entity) {
         super.collide(entity);
         if (this.npc != null) {
            Util.callCollisionEvent(this.npc, entity.getBukkitEntity());
         }
      }

      public boolean d(NBTTagCompound save) {
         return this.npc == null ? super.d(save) : false;
      }

      protected void D() {
         if (this.npc == null) {
            super.D();
         }
      }

      public void e(float f, float f1) {
         if (this.npc == null || !this.npc.isFlyable()) {
            super.e(f, f1);
         }
      }

      public void E() {
         super.E();
         if (this.npc != null) {
            this.npc.update();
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

      public CraftEntity getBukkitEntity() {
         if (this.npc != null && !(this.bukkitEntity instanceof NPCHolder)) {
            this.bukkitEntity = new CreeperController.CreeperNPC(this);
         }

         return super.getBukkitEntity();
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public boolean k_() {
         return this.npc != null && this.npc.isFlyable() ? false : super.k_();
      }

      public void onLightningStrike(EntityLightning entitylightning) {
         if (this.npc == null || this.allowPowered) {
            super.onLightningStrike(entitylightning);
         }
      }

      public void setAllowPowered(boolean allowPowered) {
         this.allowPowered = allowPowered;
      }

      public void setSize(float f, float f1) {
         if (this.npc == null) {
            super.setSize(f, f1);
         } else {
            NMSImpl.setSize(this, f, f1, this.justCreated);
         }
      }

      protected String z() {
         return NMSImpl.getSoundEffect(this.npc, super.z(), "ambient-sound");
      }
   }
}
