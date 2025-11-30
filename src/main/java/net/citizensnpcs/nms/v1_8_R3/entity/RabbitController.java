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
import net.minecraft.server.v1_8_R3.EntityLiving;
import net.minecraft.server.v1_8_R3.EntityRabbit;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftRabbit;
import org.bukkit.entity.Rabbit;
import org.bukkit.util.Vector;

public class RabbitController extends MobEntityController {
   public RabbitController() {
      super(RabbitController.EntityRabbitNPC.class);
   }

   public Rabbit getBukkitEntity() {
      return (Rabbit)super.getBukkitEntity();
   }

   public static class EntityRabbitNPC extends EntityRabbit implements NPCHolder {
      private final CitizensNPC npc;

      public EntityRabbitNPC(World world) {
         this(world, null);
      }

      public EntityRabbitNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
         if (npc != null) {
            NMSImpl.clearGoals(this.goalSelector, this.targetSelector);
         }
      }

      public void a(boolean flag) {
         float oldw = this.width;
         float oldl = this.length;
         super.a(flag);
         if (oldw != this.width || oldl != this.length) {
            this.setPosition(this.locX - 0.01, this.locY, this.locZ - 0.01);
            this.setPosition(this.locX + 0.01, this.locY, this.locZ + 0.01);
         }
      }

      protected void a(double d0, boolean flag, Block block, BlockPosition blockposition) {
         if (this.npc == null || !this.npc.isFlyable()) {
            super.a(d0, flag, block, blockposition);
         }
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
         if (this.npc != null) {
            super.E();
            this.aY = this.npc.getNavigator().isNavigating();
            this.npc.update();
         } else {
            super.E();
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
            this.bukkitEntity = new RabbitController.RabbitNPC(this);
         }

         return super.getBukkitEntity();
      }

      public EntityLiving getGoalTarget() {
         return this.npc != null ? null : super.getGoalTarget();
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public boolean k_() {
         return this.npc != null && this.npc.isFlyable() ? false : super.k_();
      }

      public void setRabbitType(int i) {
         if (this.npc != null) {
            this.datawatcher.watch(18, (byte)i);
         } else {
            super.setRabbitType(i);
         }
      }

      protected String z() {
         return NMSImpl.getSoundEffect(this.npc, super.z(), "ambient-sound");
      }
   }

   public static class RabbitNPC extends CraftRabbit implements NPCHolder {
      private final CitizensNPC npc;

      public RabbitNPC(RabbitController.EntityRabbitNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }
   }
}
