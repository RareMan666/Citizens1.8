package net.citizensnpcs.nms.v1_8_R3.entity.nonliving;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.entity.MobEntityController;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityThrownExpBottle;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftThrownExpBottle;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.util.Vector;

public class ThrownExpBottleController extends MobEntityController {
   public ThrownExpBottleController() {
      super(ThrownExpBottleController.EntityThrownExpBottleNPC.class);
   }

   public ThrownExpBottle getBukkitEntity() {
      return (ThrownExpBottle)super.getBukkitEntity();
   }

   public static class EntityThrownExpBottleNPC extends EntityThrownExpBottle implements NPCHolder {
      private final CitizensNPC npc;

      public EntityThrownExpBottleNPC(World world) {
         this(world, null);
      }

      public EntityThrownExpBottleNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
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

      public void g(double x, double y, double z) {
         Vector vector = Util.callPushEvent(this.npc, x, y, z);
         if (vector != null) {
            super.g(vector.getX(), vector.getY(), vector.getZ());
         }
      }

      public CraftEntity getBukkitEntity() {
         if (this.npc != null && !(this.bukkitEntity instanceof NPCHolder)) {
            this.bukkitEntity = new ThrownExpBottleController.ThrownExpBottleNPC(this);
         }

         return super.getBukkitEntity();
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public void t_() {
         if (this.npc != null) {
            this.npc.update();
            if (!this.npc.data().get("protected", true)) {
               super.t_();
            }
         } else {
            super.t_();
         }
      }
   }

   public static class ThrownExpBottleNPC extends CraftThrownExpBottle implements NPCHolder {
      private final CitizensNPC npc;

      public ThrownExpBottleNPC(ThrownExpBottleController.EntityThrownExpBottleNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }
   }
}
