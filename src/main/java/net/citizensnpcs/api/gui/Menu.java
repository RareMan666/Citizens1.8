package net.citizensnpcs.api.gui;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryType;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Menu {
   int[] dimensions() default {3, 3};

   ClickType[] filter() default {};

   String title() default "";

   InventoryType type() default InventoryType.CHEST;
}
