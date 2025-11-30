package net.citizensnpcs.nms.v1_8_R3.entity.nonliving;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.nms.v1_8_R3.entity.MobEntityController;
import net.citizensnpcs.nms.v1_8_R3.util.NMSImpl;
import net.citizensnpcs.npc.CitizensNPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityMinecartMobSpawner;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.World;
import org.bukkit.entity.Minecart;
import org.bukkit.util.Vector;

public class MinecartSpawnerController extends MobEntityController {
   public MinecartSpawnerController() {
      super(MinecartSpawnerController.EntityMinecartSpawnerNPC.class);
   }

   public Minecart getBukkitEntity() {
      return (Minecart)super.getBukkitEntity();
   }

   public static class EntityMinecartSpawnerNPC extends EntityMinecartMobSpawner implements NPCHolder {
      private final CitizensNPC npc;

      public EntityMinecartSpawnerNPC(World world) {
         this(world, null);
      }

      public EntityMinecartSpawnerNPC(World world, NPC npc) {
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

      @Override
      public NPC getNPC() {
         return this.npc;
      }

      public void t_() {
         super.t_();
         if (this.npc != null) {
            this.npc.update();
            NMSImpl.minecartItemLogic(this);
         }
      }
   }
}
