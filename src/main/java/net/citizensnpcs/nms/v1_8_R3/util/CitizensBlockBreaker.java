package net.citizensnpcs.nms.v1_8_R3.util;

import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.npc.BlockBreaker;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.PlayerAnimation;
import net.citizensnpcs.util.Util;
import net.minecraft.server.v1_8_R3.BlockPosition;
import net.minecraft.server.v1_8_R3.Blocks;
import net.minecraft.server.v1_8_R3.EnchantmentManager;
import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityLiving;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import net.minecraft.server.v1_8_R3.IBlockData;
import net.minecraft.server.v1_8_R3.ItemStack;
import net.minecraft.server.v1_8_R3.Material;
import net.minecraft.server.v1_8_R3.MobEffectList;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_8_R3.inventory.CraftItemStack;
import org.bukkit.entity.Player;

public class CitizensBlockBreaker extends BlockBreaker {
   private final BlockBreaker.BlockBreakerConfiguration configuration;
   private int currentDamage;
   private int currentTick;
   private final Entity entity;
   private boolean isDigging = true;
   private final Location location;
   private boolean setTarget;
   private int startDigTick;
   private final int x;
   private final int y;
   private final int z;

   public CitizensBlockBreaker(org.bukkit.entity.Entity entity, Block target, BlockBreaker.BlockBreakerConfiguration config) {
      this.entity = ((CraftEntity)entity).getHandle();
      this.x = target.getX();
      this.y = target.getY();
      this.z = target.getZ();
      this.location = target.getLocation();
      this.startDigTick = (int)(System.currentTimeMillis() / 50L);
      this.configuration = config;
   }

   private double distanceSquared() {
      return Math.pow(this.entity.locX - this.x, 2.0)
         + Math.pow(NMS.getHeight(this.entity.getBukkitEntity()) + this.entity.locY - this.y, 2.0)
         + Math.pow(this.entity.locZ - this.z, 2.0);
   }

   private ItemStack getCurrentItem() {
      return this.configuration.item() != null
         ? CraftItemStack.asNMSCopy(this.configuration.item())
         : (this.entity instanceof EntityLiving ? ((EntityLiving)this.entity).getEquipment(0) : null);
   }

   private float getStrength(net.minecraft.server.v1_8_R3.Block block) {
      float base = block.g(null, new BlockPosition(0, 0, 0));
      return base < 0.0F ? 0.0F : (!this.isDestroyable(block) ? 1.0F / base / 100.0F : this.strengthMod(block) / base / 30.0F);
   }

   private boolean isDestroyable(net.minecraft.server.v1_8_R3.Block block) {
      if (block.getMaterial().isAlwaysDestroyable()) {
         return true;
      } else {
         ItemStack current = this.getCurrentItem();
         return current != null ? current.b(block) : false;
      }
   }

   @Override
   public void reset() {
      if (this.setTarget && this.entity instanceof NPCHolder) {
         NPC npc = ((NPCHolder)this.entity).getNPC();
         if (npc != null && npc.getNavigator().isNavigating()) {
            npc.getNavigator().cancelNavigation();
         }
      }

      this.setTarget = false;
      if (this.configuration.callback() != null) {
         this.configuration.callback().run();
      }

      this.isDigging = false;
      this.setBlockDamage(this.currentDamage = -1);
   }

   @Override
   public BehaviorStatus run() {
      if (this.entity.dead) {
         return BehaviorStatus.FAILURE;
      } else if (!this.isDigging) {
         return BehaviorStatus.SUCCESS;
      } else {
         this.currentTick = (int)(System.currentTimeMillis() / 50L);
         if (this.configuration.radiusSquared() > 0.0 && this.distanceSquared() >= this.configuration.radiusSquared()) {
            this.startDigTick = this.currentTick;
            if (this.entity instanceof NPCHolder) {
               NPC npc = ((NPCHolder)this.entity).getNPC();
               if (npc != null && !npc.getNavigator().isNavigating()) {
                  npc.getNavigator().setTarget(this.entity.world.getWorld().getBlockAt(this.x, this.y, this.z).getLocation().add(0.0, 1.0, 0.0));
                  this.setTarget = true;
               }
            }

            return BehaviorStatus.RUNNING;
         } else {
            Util.faceLocation(this.entity.getBukkitEntity(), this.location);
            if (this.entity instanceof EntityPlayer) {
               PlayerAnimation.ARM_SWING.play((Player)this.entity.getBukkitEntity());
            }

            IBlockData block = this.entity.world.getType(new BlockPosition(this.x, this.y, this.z));
            if (block != null && block != Blocks.AIR) {
               int tickDifference = this.currentTick - this.startDigTick;
               float damage = this.getStrength(block.getBlock()) * (tickDifference + 1) * this.configuration.blockStrengthModifier();
               if (damage >= 1.0F) {
                  this.entity.world.getWorld().getBlockAt(this.x, this.y, this.z).breakNaturally(CraftItemStack.asCraftMirror(this.getCurrentItem()));
                  return BehaviorStatus.SUCCESS;
               } else {
                  int modifiedDamage = (int)(damage * 10.0F);
                  if (modifiedDamage != this.currentDamage) {
                     this.setBlockDamage(modifiedDamage);
                     this.currentDamage = modifiedDamage;
                  }

                  return BehaviorStatus.RUNNING;
               }
            } else {
               return BehaviorStatus.SUCCESS;
            }
         }
      }
   }

   private void setBlockDamage(int modifiedDamage) {
      this.entity.world.c(this.entity.getId(), new BlockPosition(this.x, this.y, this.z), modifiedDamage);
   }

   @Override
   public boolean shouldExecute() {
      return this.entity.world.getType(new BlockPosition(this.x, this.y, this.z)).getBlock() != Blocks.AIR;
   }

   private float strengthMod(net.minecraft.server.v1_8_R3.Block block) {
      ItemStack itemstack = this.getCurrentItem();
      float f = itemstack.a(block);
      if (this.entity instanceof EntityLiving) {
         EntityLiving handle = (EntityLiving)this.entity;
         if (f > 1.0F) {
            int i = EnchantmentManager.getDigSpeedEnchantmentLevel(handle);
            if (i > 0) {
               f += i * i + 1;
            }
         }

         if (handle.hasEffect(MobEffectList.FASTER_DIG)) {
            f *= 1.0F + (handle.getEffect(MobEffectList.FASTER_DIG).getAmplifier() + 1) * 0.2F;
         }

         if (handle.hasEffect(MobEffectList.SLOWER_DIG)) {
            float f1 = 1.0F;
            switch (handle.getEffect(MobEffectList.SLOWER_DIG).getAmplifier()) {
               case 0:
                  f1 = 0.3F;
                  break;
               case 1:
                  f1 = 0.09F;
                  break;
               case 2:
                  f1 = 0.0027F;
                  break;
               case 3:
               default:
                  f1 = 8.1E-4F;
            }

            f *= f1;
         }

         if (handle.a(Material.WATER) && !EnchantmentManager.j(handle)) {
            f /= 5.0F;
         }
      }

      if (!this.entity.onGround) {
         f /= 5.0F;
      }

      return f;
   }
}
