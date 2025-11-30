package net.citizensnpcs.nms.v1_8_R3.entity.nonliving;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.entity.MobEntityController;
import net.citizensnpcs.nms.v1_8_R3.util.NMSImpl;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityArmorStand;
import net.minecraft.server.v1_8_R3.EntityHuman;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.Vec3D;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftArmorStand;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.util.Vector;

public class ArmorStandController extends MobEntityController {
   public ArmorStandController() {
      super(ArmorStandController.EntityArmorStandNPC.class);
   }

   public ArmorStand getBukkitEntity() {
      return (ArmorStand)super.getBukkitEntity();
   }

   public static class ArmorStandNPC extends CraftArmorStand implements NPCHolder {
      private final CitizensNPC npc;

      public ArmorStandNPC(ArmorStandController.EntityArmorStandNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }
   }

   public static class EntityArmorStandNPC extends EntityArmorStand implements NPCHolder {
      private final CitizensNPC npc;

      public EntityArmorStandNPC(World world) {
         this(world, null);
      }

      public EntityArmorStandNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
      }

      public boolean a(EntityHuman entityhuman, Vec3D vec3d) {
         if (this.npc == null) {
            return super.a(entityhuman, vec3d);
         } else {
            PlayerInteractEntityEvent event = new PlayerInteractEntityEvent((Player)entityhuman.getBukkitEntity(), this.getBukkitEntity());
            Bukkit.getPluginManager().callEvent(event);
            return !event.isCancelled();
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

      public void g(double x, double y, double z) {
         Vector vector = Util.callPushEvent(this.npc, x, y, z);
         if (vector != null) {
            super.g(vector.getX(), vector.getY(), vector.getZ());
         }
      }

      public CraftEntity getBukkitEntity() {
         if (this.npc != null && !(this.bukkitEntity instanceof NPCHolder)) {
            this.bukkitEntity = new ArmorStandController.ArmorStandNPC(this);
         }

         return super.getBukkitEntity();
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public void t_() {
         super.t_();
         if (this.npc != null) {
            this.npc.update();
         }
      }

      public void setSize(float f, float f1) {
         if (this.npc == null) {
            super.setSize(f, f1);
         } else {
            NMSImpl.setSize(this, f, f1, this.justCreated);
         }
      }
   }
}
