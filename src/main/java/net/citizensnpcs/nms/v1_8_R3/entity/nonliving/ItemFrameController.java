package net.citizensnpcs.nms.v1_8_R3.entity.nonliving;

import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.event.SpawnReason;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.entity.MobEntityController;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.BlockPosition;
import net.minecraft.server.v1_8_R3.EntityItemFrame;
import net.minecraft.server.v1_8_R3.EnumDirection;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftItemFrame;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.util.Vector;

public class ItemFrameController extends MobEntityController {
   public ItemFrameController() {
      super(ItemFrameController.EntityItemFrameNPC.class);
   }

   @Override
   protected Entity createEntity(Location at, NPC npc) {
      Entity e = super.createEntity(at, npc);
      EntityItemFrame item = (EntityItemFrame)((CraftEntity)e).getHandle();
      item.setDirection(EnumDirection.EAST);
      item.blockPosition = new BlockPosition(at.getX(), at.getY(), at.getZ());
      return e;
   }

   public ItemFrame getBukkitEntity() {
      return (ItemFrame)super.getBukkitEntity();
   }

   public static class EntityItemFrameNPC extends EntityItemFrame implements NPCHolder {
      private final CitizensNPC npc;

      public EntityItemFrameNPC(World world) {
         this(world, null);
      }

      public EntityItemFrameNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
      }

      public void collide(net.minecraft.server.v1_8_R3.Entity entity) {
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
            this.bukkitEntity = new ItemFrameController.ItemFrameNPC(this);
         }

         return super.getBukkitEntity();
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public boolean survives() {
         return this.npc != null && this.npc.isProtected() ? true : super.survives();
      }

      public void t_() {
         if (this.npc != null) {
            this.npc.update();
         } else {
            super.t_();
         }
      }
   }

   public static class ItemFrameNPC extends CraftItemFrame implements NPCHolder {
      private final CitizensNPC npc;

      public ItemFrameNPC(ItemFrameController.EntityItemFrameNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
         Material id = Material.STONE;
         int data = this.npc.data().get("item-type-data", this.npc.data().get("falling-block-data", 0));
         if (this.npc.data().has("item-type-id")) {
            id = Material.getMaterial(this.npc.data().get("item-type-id"));
         }

         this.getItem().setType(id);
         this.getItem().setDurability((short)data);
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public void setType(Material material, int data) {
         this.npc.data().setPersistent("item-type-id", material.name());
         this.npc.data().setPersistent("item-type-data", data);
         if (this.npc.isSpawned()) {
            this.npc.despawn(DespawnReason.PENDING_RESPAWN);
            this.npc.spawn(this.npc.getStoredLocation(), SpawnReason.RESPAWN);
         }
      }
   }
}
