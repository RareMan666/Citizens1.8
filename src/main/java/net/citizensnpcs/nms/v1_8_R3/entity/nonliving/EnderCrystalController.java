package net.citizensnpcs.nms.v1_8_R3.entity.nonliving;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.entity.MobEntityController;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityEnderCrystal;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEnderCrystal;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.util.Vector;

public class EnderCrystalController extends MobEntityController {
   public EnderCrystalController() {
      super(EnderCrystalController.EntityEnderCrystalNPC.class);
   }

   public EnderCrystal getBukkitEntity() {
      return (EnderCrystal)super.getBukkitEntity();
   }

   public static class EnderCrystalNPC extends CraftEnderCrystal implements NPCHolder {
      private final CitizensNPC npc;

      public EnderCrystalNPC(EnderCrystalController.EntityEnderCrystalNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }
   }

   public static class EntityEnderCrystalNPC extends EntityEnderCrystal implements NPCHolder {
      private final CitizensNPC npc;

      public EntityEnderCrystalNPC(World world) {
         this(world, null);
      }

      public boolean d(NBTTagCompound save) {
         return this.npc == null ? super.d(save) : false;
      }

      public EntityEnderCrystalNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
      }

      public void collide(Entity entity) {
         super.collide(entity);
         if (this.npc != null) {
            Util.callCollisionEvent(this.npc, entity.getBukkitEntity());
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
            this.bukkitEntity = new EnderCrystalController.EnderCrystalNPC(this);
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
         } else {
            super.t_();
         }
      }
   }
}
