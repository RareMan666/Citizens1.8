package net.citizensnpcs.api.npc;

import net.citizensnpcs.api.ai.tree.BehaviorGoalAdapter;
import org.bukkit.inventory.ItemStack;

public abstract class BlockBreaker extends BehaviorGoalAdapter {
   public static final BlockBreaker.BlockBreakerConfiguration EMPTY_CONFIG = new BlockBreaker.BlockBreakerConfiguration();

   public static class BlockBreakerConfiguration {
      private Runnable callback;
      private ItemStack itemStack;
      private float modifier = 1.0F;
      private double radius = 0.0;

      public float blockStrengthModifier() {
         return this.modifier;
      }

      public BlockBreaker.BlockBreakerConfiguration blockStrengthModifier(float modifier) {
         this.modifier = modifier;
         return this;
      }

      public Runnable callback() {
         return this.callback;
      }

      public BlockBreaker.BlockBreakerConfiguration callback(Runnable callback) {
         this.callback = callback;
         return this;
      }

      public ItemStack item() {
         return this.itemStack;
      }

      public BlockBreaker.BlockBreakerConfiguration item(ItemStack stack) {
         this.itemStack = stack;
         return this;
      }

      public BlockBreaker.BlockBreakerConfiguration radius(double radius) {
         this.radius = radius;
         return this;
      }

      public double radiusSquared() {
         return Math.pow(this.radius, 2.0);
      }
   }
}
