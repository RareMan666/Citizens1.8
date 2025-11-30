package net.citizensnpcs.nms.v1_8_R3.entity.nonliving;

import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.event.SpawnReason;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.util.NMSImpl;
import net.citizensnpcs.npc.AbstractEntityController;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.Block;
import net.minecraft.server.v1_8_R3.Blocks;
import net.minecraft.server.v1_8_R3.EntityFallingBlock;
import net.minecraft.server.v1_8_R3.IBlockData;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import net.minecraft.server.v1_8_R3.WorldServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftFallingSand;
import org.bukkit.craftbukkit.v1_8_R3.util.CraftMagicNumbers;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.util.Vector;

public class FallingBlockController extends AbstractEntityController {
   public FallingBlockController() {
      super(FallingBlockController.EntityFallingBlockNPC.class);
   }

   @Override
   protected Entity createEntity(Location at, NPC npc) {
      WorldServer ws = ((CraftWorld)at.getWorld()).getHandle();
      Block id = Blocks.STONE;
      int data = npc.data().get("item-type-data", npc.data().get("falling-block-data", 0));
      if (npc.data().has("falling-block-id") || npc.data().has("item-type-id")) {
         id = CraftMagicNumbers.getBlock(Material.getMaterial(npc.data().get("item-type-id", npc.data().get("falling-block-id"))));
      }

      FallingBlockController.EntityFallingBlockNPC handle = new FallingBlockController.EntityFallingBlockNPC(
         ws, npc, at.getX(), at.getY(), at.getZ(), id.fromLegacyData(data)
      );
      return handle.getBukkitEntity();
   }

   public FallingBlock getBukkitEntity() {
      return (FallingBlock)super.getBukkitEntity();
   }

   public static class EntityFallingBlockNPC extends EntityFallingBlock implements NPCHolder {
      private final CitizensNPC npc;
      private static final double EPSILON = 0.001;

      public EntityFallingBlockNPC(World world) {
         this(world, null);
      }

      public EntityFallingBlockNPC(World world, NPC npc) {
         super(world);
         this.npc = (CitizensNPC)npc;
      }

      public EntityFallingBlockNPC(World world, NPC npc, double d0, double d1, double d2, IBlockData data) {
         super(world, d0, d1, d2, data);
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
            this.bukkitEntity = new FallingBlockController.FallingBlockNPC(this);
         }

         return super.getBukkitEntity();
      }

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public void setSize(float f, float f1) {
         if (this.npc == null) {
            super.setSize(f, f1);
         } else {
            NMSImpl.setSize(this, f, f1, this.justCreated);
         }
      }

      public void t_() {
         if (this.npc != null) {
            this.npc.update();
            if (Math.abs(this.motX) > 0.001 || Math.abs(this.motY) > 0.001 || Math.abs(this.motZ) > 0.001) {
               this.motX *= 0.98;
               this.motY *= 0.98;
               this.motZ *= 0.98;
               this.move(this.motX, this.motY, this.motZ);
            }
         } else {
            super.t_();
         }
      }
   }

   public static class FallingBlockNPC extends CraftFallingSand implements NPCHolder {
      private final CitizensNPC npc;

      public FallingBlockNPC(FallingBlockController.EntityFallingBlockNPC entity) {
         super((CraftServer)Bukkit.getServer(), entity);
         this.npc = entity.npc;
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
