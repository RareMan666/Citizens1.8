package net.citizensnpcs.api.gui;

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.bukkit.event.inventory.ClickType;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.METHOD})
@Repeatable(MenuTransitions.class)
public @interface MenuTransition {
   ClickType[] filter() default {};

   char pat() default '0';

   int[] pos() default {0, 0};

   Class<? extends InventoryMenuPage> value();
}
