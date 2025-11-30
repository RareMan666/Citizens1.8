package net.citizensnpcs.nms.v1_8_R3.entity;

import net.citizensnpcs.api.event.NPCEnderTeleportEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.util.NMSImpl;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityWither;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftWither;
import org.bukkit.entity.Wither;
import org.bukkit.util.Vector;

public class WitherController extends MobEntityController {
   public WitherController() {
      super(WitherController.EntityWitherNPC.class);
   }

   public Wither getBukkitEntity() {
      return (Wither)super.getBukkitEntity();
   }

   public static class EntityWitherNPC extends EntityWither implements NPCHolder {
      private final CitizensNPC npc;

      public EntityWitherNPC(World world) {
         this(world, null);
      }

      public EntityWitherNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
         if (npc != null) {
            NMSImpl.clearGoals(this.goalSelector, this.targetSelector);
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

      protected void E() {
         if (this.npc == null) {
            super.E();
         } else {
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

      public CraftEntity getBukkitEntity() {
         if (this.npc != null && !(this.bukkitEntity instanceof NPCHolder)) {
            this.bukkitEntity = new WitherController.WitherNPC(this);
         }

         return super.getBukkitEntity();
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public int s(int i) {
         return this.npc == null ? super.s(i) : 0;
      }

      protected String z() {
         return NMSImpl.getSoundEffect(this.npc, super.z(), "ambient-sound");
      }
   }

   public static class WitherNPC extends CraftWither implements NPCHolder {
      private final CitizensNPC npc;

      public WitherNPC(WitherController.EntityWitherNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }
   }
}
