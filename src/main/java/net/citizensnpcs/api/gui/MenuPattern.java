package net.citizensnpcs.api.gui;

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.METHOD})
@Repeatable(MenuPatterns.class)
public @interface MenuPattern {
   int[] offset();

   MenuSlot[] slots() default {};

   MenuTransition[] transitions() default {};

   String value();
}
