package net.citizensnpcs.api.gui;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Queues;
import java.lang.annotation.Annotation;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.util.Colorizer;
import net.citizensnpcs.api.util.Messaging;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.Event.Result;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;

public class InventoryMenu implements Listener, Runnable {
   private final List<Runnable> closeCallbacks = Lists.newArrayList();
   private InventoryMenu.PageContext page;
   private final Queue<InventoryMenu.PageContext> stack = Queues.newArrayDeque();
   private Collection<InventoryView> views = Lists.newArrayList();
   private static Map<Class<? extends InventoryMenuPage>, InventoryMenu.InventoryMenuInfo> CACHED_INFOS = new WeakHashMap<>();

   public InventoryMenu(InventoryMenu.InventoryMenuInfo info, InventoryMenuPage instance) {
      this.transition(info, instance, Maps.newHashMap());
   }

   private InventoryMenu(InventoryMenu.InventoryMenuInfo info, Map<String, Object> context) {
      this.transition(info, info.createInstance(), context);
   }

   private boolean acceptFilter(InventoryAction needle, InventoryAction[] haystack) {
      for (InventoryAction type : haystack) {
         if (needle == type) {
            return true;
         }
      }

      return haystack.length == 0;
   }

   private void addCloseCallback(Runnable run) {
      this.closeCallbacks.add(run);
   }

   public void close() {
      HandlerList.unregisterAll(this);

      for (InventoryView view : this.views) {
         this.page.page.onClose(view.getPlayer());
         view.close();
      }
   }

   private InventoryMenuSlot createSlot(int pos, MenuSlot slotInfo) {
      InventoryMenuSlot slot = this.page.ctx.getSlot(pos);
      slot.initialise(slotInfo);
      return slot;
   }

   private InventoryMenuTransition createTransition(int pos, MenuTransition transitionInfo) {
      InventoryMenuSlot slot = this.page.ctx.getSlot(pos);
      return new InventoryMenuTransition(slot, transitionInfo.value());
   }

   private int getInventorySize(InventoryType type, int[] dim) {
      switch (type) {
         case CHEST:
            int size = dim[0] * dim[1];
            if (size % 9 != 0) {
               size += 9 - size % 9;
            }

            dim[0] = Math.min(54, size) / 9;
            dim[1] = 9;
            return Math.max(9, Math.min(54, size));
         case ANVIL:
         case FURNACE:
            dim[0] = 0;
            dim[1] = 3;
            return 3;
         case ENDER_CHEST:
         case BEACON:
            dim[0] = 0;
            dim[1] = 1;
            return 1;
         case BREWING:
         case HOPPER:
            dim[0] = 0;
            dim[1] = 5;
            return 5;
         case DISPENSER:
         case DROPPER:
            dim[0] = 0;
            dim[1] = 9;
            return 9;
         case ENCHANTING:
            dim[0] = 0;
            dim[1] = 2;
            return 2;
         case PLAYER:
            dim[0] = 4;
            dim[1] = 9;
            return 41;
         case WORKBENCH:
            dim[0] = 0;
            dim[1] = 10;
            return 10;
         default:
            throw new UnsupportedOperationException();
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onInventoryClick(InventoryClickEvent event) {
      if (this.page != null) {
         Inventory clicked = event.getClickedInventory() != null ? event.getClickedInventory() : event.getInventory();
         if (event.getInventory().equals(this.page.ctx.getInventory()) && event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            event.setCancelled(true);
         }

         if (clicked.equals(this.page.ctx.getInventory())) {
            switch (event.getAction()) {
               case COLLECT_TO_CURSOR:
                  event.setCancelled(true);
               case NOTHING:
               case UNKNOWN:
               case DROP_ONE_CURSOR:
               case DROP_ALL_CURSOR:
                  return;
               default:
                  InventoryMenuSlot slot = this.page.ctx.getSlot(event.getSlot());
                  CitizensInventoryClickEvent ev = new CitizensInventoryClickEvent(event);
                  slot.onClick(ev);
                  if (!event.isCancelled()) {
                     this.page.page.onClick(slot, event);

                     for (InventoryMenu.Invokable<ClickHandler> invokable : this.page.clickHandlers) {
                        int idx = this.posToIndex(this.page.dim, invokable.data.slot());
                        if (event.getSlot() == idx) {
                           if (!this.acceptFilter(event.getAction(), invokable.data.filter())) {
                              event.setCancelled(true);
                              event.setResult(Result.DENY);
                              return;
                           }

                           try {
                              invokable.method.invoke((InventoryMenuPage)this.page.page, (InventoryMenuSlot)slot, (CitizensInventoryClickEvent)ev);
                           } catch (Throwable var11) {
                              var11.printStackTrace();
                           }
                        }
                     }

                     for (InventoryMenuTransition transition : this.page.transitions) {
                        Class<? extends InventoryMenuPage> next = transition.accept(slot);
                        if (next != null) {
                           this.transition(next);
                           break;
                        }
                     }
                  }
            }
         }
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onInventoryClose(InventoryCloseEvent event) {
      if (this.page != null && event.getInventory().equals(this.page.ctx.getInventory())) {
         this.page.page.onClose(event.getPlayer());
         Map<String, Object> data = this.page.ctx.data();
         this.page = this.stack.poll();
         if (this.page != null) {
            this.page.ctx.data().putAll(data);
         }

         data.clear();
         this.transitionViewersToInventory(this.page == null ? null : this.page.ctx.getInventory());
         if (this.page == null) {
            for (Runnable callback : this.closeCallbacks) {
               callback.run();
            }
         }
      }
   }

   private InventoryMenuPattern parsePattern(int[] dim, List<InventoryMenuTransition> transitions, InventoryMenu.Bindable<MenuPattern> patternInfo) {
      String pattern = patternInfo.data.value();
      Map<Character, MenuSlot> slotMap = Maps.newHashMap();

      for (MenuSlot slot : patternInfo.data.slots()) {
         slotMap.put(slot.pat(), slot);
      }

      Map<Character, MenuTransition> transitionMap = Maps.newHashMap();

      for (MenuTransition transition : patternInfo.data.transitions()) {
         transitionMap.put(transition.pat(), transition);
      }

      Collection<InventoryMenuSlot> patternSlots = Lists.newArrayList();
      Collection<InventoryMenuTransition> patternTransitions = Lists.newArrayList();
      int row = 0;
      int col = 0;

      for (int i = 0; i < pattern.length(); i++) {
         char c = pattern.charAt(i);
         if (c == '\n' || c == '\\' && i + 1 < pattern.length() && pattern.charAt(i + 1) == 'n') {
            if (c != '\n') {
               i++;
            }

            row++;
            col = 0;
         } else {
            int[] pos = patternInfo.data.offset();
            pos[0] += row;
            pos[1] += col;
            MenuSlot slot = slotMap.get(c);
            if (slot != null) {
               patternSlots.add(this.createSlot(this.posToIndex(dim, pos), slot));
            }

            MenuTransition transition = transitionMap.get(c);
            if (transition != null) {
               InventoryMenuTransition concreteTransition = this.createTransition(this.posToIndex(dim, pos), transition);
               patternTransitions.add(concreteTransition);
               transitions.add(concreteTransition);
            }

            col++;
         }
      }

      return new InventoryMenuPattern(patternInfo.data, patternSlots, patternTransitions);
   }

   private int posToIndex(int[] dim, int[] pos) {
      return pos[0] * dim[1] + pos[1];
   }

   public void present(Player player) {
      InventoryView view = player.openInventory(this.page.ctx.getInventory());
      this.views.add(view);
   }

   @Override
   public void run() {
      this.page.page.run();
   }

   public void transition(Class<? extends InventoryMenuPage> clazz) {
      this.transition(clazz, Maps.newHashMap());
   }

   public void transition(Class<? extends InventoryMenuPage> clazz, Map<String, Object> context) {
      if (!CACHED_INFOS.containsKey(clazz)) {
         cacheInfo(clazz);
      }

      InventoryMenu.InventoryMenuInfo info = CACHED_INFOS.get(clazz);
      this.transition(info, info.createInstance(), context);
   }

   private void transition(InventoryMenu.InventoryMenuInfo info, InventoryMenuPage instance, Map<String, Object> context) {
      if (this.page != null) {
         context.putAll(this.page.ctx.data());
         this.page.ctx.data().clear();
         this.stack.add(this.page);
      }

      this.page = new InventoryMenu.PageContext();
      int[] dim = info.menuAnnotation.dimensions();
      InventoryType type = info.menuAnnotation.type();
      this.page.page = instance;
      if (instance.getInventoryType() != null) {
         type = instance.getInventoryType();
      }

      int size = this.getInventorySize(type, dim);
      Inventory inventory;
      if (type != InventoryType.CHEST && type != null) {
         inventory = Bukkit.createInventory(null, type, Colorizer.parseColors(Messaging.tryTranslate(info.menuAnnotation.title())));
      } else {
         inventory = Bukkit.createInventory(null, size, Colorizer.parseColors(Messaging.tryTranslate(info.menuAnnotation.title())));
      }

      List<InventoryMenuTransition> transitions = Lists.newArrayList();
      InventoryMenuSlot[] slots = new InventoryMenuSlot[inventory.getSize()];
      this.page.patterns = new InventoryMenuPattern[info.patterns.length];
      this.page.dim = dim;
      this.page.ctx = new MenuContext(this, slots, inventory, context);

      for (int i = 0; i < info.slots.length; i++) {
         InventoryMenu.Bindable<MenuSlot> slotInfo = info.slots[i];
         int pos = this.posToIndex(dim, slotInfo.data.slot());
         InventoryMenuSlot slot = this.createSlot(pos, slotInfo.data);
         slotInfo.bind(this.page.page, slot);
      }

      for (int i = 0; i < info.transitions.length; i++) {
         InventoryMenu.Bindable<MenuTransition> transitionInfo = info.transitions[i];
         int pos = this.posToIndex(dim, transitionInfo.data.pos());
         InventoryMenuTransition transition = this.createTransition(pos, transitionInfo.data);
         transitionInfo.bind(this.page.page, transition);
         transitions.add(transition);
      }

      for (int i = 0; i < info.patterns.length; i++) {
         InventoryMenu.Bindable<MenuPattern> patternInfo = info.patterns[i];
         InventoryMenuPattern pattern = this.parsePattern(dim, transitions, patternInfo);
         patternInfo.bind(this.page.page, pattern);
         this.page.patterns[i] = pattern;
      }

      this.page.transitions = transitions.toArray(new InventoryMenuTransition[transitions.size()]);
      this.page.clickHandlers = info.clickHandlers;
      info.inject(this.page.page, this.page.ctx.data());
      this.page.page.initialise(this.page.ctx);
      this.transitionViewersToInventory(inventory);
   }

   public void transition(InventoryMenuPage instance) {
      this.transition(instance, Maps.newHashMap());
   }

   public void transition(InventoryMenuPage instance, Map<String, Object> context) {
      Class<? extends InventoryMenuPage> clazz = (Class<? extends InventoryMenuPage>)instance.getClass();
      if (!CACHED_INFOS.containsKey(clazz)) {
         cacheInfo(clazz);
      }

      InventoryMenu.InventoryMenuInfo info = CACHED_INFOS.get(clazz);
      this.transition(info, instance, context);
   }

   private void transitionViewersToInventory(Inventory inventory) {
      Collection<InventoryView> old = this.views;
      this.views = Lists.newArrayListWithExpectedSize(old.size());

      for (InventoryView view : old) {
         view.close();
         if (view.getPlayer().isValid() && inventory != null) {
            this.views.add(view.getPlayer().openInventory(inventory));
         }
      }
   }

   private static void cacheInfo(Class<? extends InventoryMenuPage> clazz) {
      InventoryMenu.InventoryMenuInfo info = new InventoryMenu.InventoryMenuInfo(clazz);
      info.menuAnnotation = clazz.getAnnotation(Menu.class);
      if (info.menuAnnotation == null) {
         throw new IllegalArgumentException("Missing menu annotation");
      } else {
         try {
            Constructor<? extends InventoryMenuPage> found = clazz.getDeclaredConstructor();
            found.setAccessible(true);
            info.constructor = found;
         } catch (Exception var3) {
            throw new RuntimeException(var3);
         }

         CACHED_INFOS.put(clazz, info);
      }
   }

   public static InventoryMenu create(Class<? extends InventoryMenuPage> clazz) {
      return createWithContext(clazz, Maps.newHashMap());
   }

   public static InventoryMenu create(InventoryMenuPage instance) {
      Class<? extends InventoryMenuPage> clazz = (Class<? extends InventoryMenuPage>)instance.getClass();
      if (!CACHED_INFOS.containsKey(clazz)) {
         cacheInfo(clazz);
      }

      return new InventoryMenu(CACHED_INFOS.get(clazz), instance);
   }

   public static InventoryMenu createSelfRegistered(Class<? extends InventoryMenuPage> clazz) {
      InventoryMenu menu = create(clazz);
      Bukkit.getPluginManager().registerEvents(menu, CitizensAPI.getPlugin());
      menu.addCloseCallback(() -> HandlerList.unregisterAll(menu));
      return menu;
   }

   public static InventoryMenu createSelfRegistered(InventoryMenuPage instance) {
      InventoryMenu menu = create(instance);
      Bukkit.getPluginManager().registerEvents(menu, CitizensAPI.getPlugin());
      menu.addCloseCallback(() -> HandlerList.unregisterAll(menu));
      return menu;
   }

   public static InventoryMenu createWithContext(Class<? extends InventoryMenuPage> clazz, Map<String, Object> context) {
      if (!CACHED_INFOS.containsKey(clazz)) {
         cacheInfo(clazz);
      }

      return new InventoryMenu(CACHED_INFOS.get(clazz), context);
   }

   private static class Bindable<T> {
      MethodHandle bind;
      T data;

      public Bindable(MethodHandle bind, T data) {
         this.bind = bind;
         this.data = data;
      }

      public void bind(Object instance, Object value) {
         if (this.bind != null) {
            try {
               this.bind.invoke((Object)instance, (Object)value);
            } catch (Throwable var4) {
               var4.printStackTrace();
            }
         }
      }
   }

   private static class InventoryMenuInfo {
      final InventoryMenu.Invokable<ClickHandler>[] clickHandlers;
      Constructor<? extends InventoryMenuPage> constructor;
      final Map<String, MethodHandle> injectables;
      Menu menuAnnotation;
      final InventoryMenu.Bindable<MenuPattern>[] patterns;
      final InventoryMenu.Bindable<MenuSlot>[] slots;
      final InventoryMenu.Bindable<MenuTransition>[] transitions;
      private static Lookup LOOKUP = MethodHandles.lookup();

      public InventoryMenuInfo(Class<?> clazz) {
         this.patterns = this.getBindables(clazz, MenuPattern.class, InventoryMenuPattern.class);
         this.slots = this.getBindables(clazz, MenuSlot.class, InventoryMenuSlot.class);
         this.transitions = this.getBindables(clazz, MenuTransition.class, InventoryMenuTransition.class);
         this.clickHandlers = this.getClickHandlers(clazz);
         this.injectables = this.getInjectables(clazz);
      }

      public InventoryMenuPage createInstance() {
         try {
            return this.constructor.newInstance();
         } catch (Exception var2) {
            throw new RuntimeException(var2);
         }
      }

      private <T extends Annotation> InventoryMenu.Bindable<T>[] getBindables(Class<?> clazz, Class<T> annotationType, Class<?> concreteType) {
         List<InventoryMenu.Bindable<T>> bindables = Lists.newArrayList();

         for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            T[] annotations = field.getAnnotationsByType(annotationType);
            MethodHandle bind = null;
            if (field.getType() == concreteType) {
               try {
                  bind = LOOKUP.unreflectSetter(field);
               } catch (IllegalAccessException var15) {
                  var15.printStackTrace();
               }
            }

            for (T t : annotations) {
               bindables.add(new InventoryMenu.Bindable<>(bind, t));
            }
         }

         List<AccessibleObject> reflect = Lists.newArrayList();
         reflect.addAll(Arrays.asList(clazz.getDeclaredConstructors()));
         reflect.addAll(Arrays.asList(clazz.getDeclaredMethods()));

         for (AccessibleObject object : reflect) {
            object.setAccessible(true);

            for (T t : object.getAnnotationsByType(annotationType)) {
               bindables.add(new InventoryMenu.Bindable<>(null, t));
            }
         }

         for (T t : clazz.getAnnotationsByType(annotationType)) {
            bindables.add(new InventoryMenu.Bindable<>(null, t));
         }

         return bindables.toArray(new InventoryMenu.Bindable[bindables.size()]);
      }

      private InventoryMenu.Invokable<ClickHandler>[] getClickHandlers(Class<?> clazz) {
         List<InventoryMenu.Invokable<ClickHandler>> invokables = Lists.newArrayList();

         for (Method method : clazz.getDeclaredMethods()) {
            method.setAccessible(true);

            for (ClickHandler handler : method.getAnnotationsByType(ClickHandler.class)) {
               try {
                  invokables.add(new InventoryMenu.Invokable<>(handler, LOOKUP.unreflect(method)));
               } catch (IllegalAccessException var12) {
                  var12.printStackTrace();
               }
            }
         }

         return invokables.toArray(new InventoryMenu.Invokable[invokables.size()]);
      }

      private Map<String, MethodHandle> getInjectables(Class<?> clazz) {
         Map<String, MethodHandle> injectables = Maps.newHashMap();

         for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(InjectContext.class)) {
               try {
                  injectables.put(field.getName(), LOOKUP.unreflectSetter(field));
               } catch (IllegalAccessException var8) {
                  var8.printStackTrace();
               }
            }
         }

         return injectables;
      }

      public void inject(Object instance, Map<String, Object> data) {
         for (Entry<String, MethodHandle> entry : this.injectables.entrySet()) {
            Object raw = data.get(entry.getKey());
            if (raw != null) {
               try {
                  entry.getValue().invoke((Object)instance, (Object)raw);
               } catch (Throwable var7) {
                  var7.printStackTrace();
               }
            }
         }
      }
   }

   private static class Invokable<T> {
      private final T data;
      private final MethodHandle method;

      public Invokable(T data, MethodHandle invoke) {
         this.data = data;
         this.method = invoke;
      }
   }

   private static class PageContext {
      private InventoryMenu.Invokable<ClickHandler>[] clickHandlers;
      private MenuContext ctx;
      public int[] dim;
      private InventoryMenuPage page;
      private InventoryMenuPattern[] patterns;
      private InventoryMenuTransition[] transitions;

      private PageContext() {
      }
   }
}
