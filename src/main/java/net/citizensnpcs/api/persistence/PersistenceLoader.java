package net.citizensnpcs.api.persistence;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.common.primitives.Primitives;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.citizensnpcs.api.util.DataKey;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.EulerAngle;

public class PersistenceLoader {
   private static final Map<Class<?>, Field[]> fieldCache = new WeakHashMap<>();
   private static final Map<Class<? extends Persister<?>>, Persister<?>> loadedDelegates = new WeakHashMap<>();
   private static final Exception loadException = new Exception() {
      private static final long serialVersionUID = -4245839150826112365L;

      public void fillInStackTrace(StackTraceElement[] elements) {
      }
   };
   private static final Map<Class<?>, Class<? extends Persister<?>>> persistRedirects = new WeakHashMap<>();

   private static String createRelativeKey(String key, int ext) {
      return createRelativeKey(key, Integer.toString(ext));
   }

   private static String createRelativeKey(String parent, String ext) {
      if (ext.isEmpty()) {
         return parent;
      } else if (ext.charAt(0) == '.') {
         return parent.isEmpty() ? ext.substring(1, ext.length()) : parent + ext;
      } else {
         return parent.isEmpty() ? ext : parent + '.' + ext;
      }
   }
    @SuppressWarnings("unchecked")
   private static void deserialise(PersistenceLoader.PersistField field, DataKey root) throws Exception {
      Class<?> type = field.getType();
      Class<?> collectionType = field.getCollectionType();
      if (!Collection.class.isAssignableFrom(collectionType) && !Map.class.isAssignableFrom(collectionType)) {
         throw loadException;
      } else {
         Object value;
         if (List.class.isAssignableFrom(type)) {
            var list = (List<Object>)(!List.class.isAssignableFrom(collectionType) ? Lists.newArrayList() : collectionType.newInstance());
            Object raw = root.getRaw(field.key);
            if (raw instanceof List && collectionType.isAssignableFrom(raw.getClass())) {
               list = (List<Object>)raw;
            } else {
               deserialiseCollection(list, root, field);
            }

            value = list;
         } else if (Set.class.isAssignableFrom(type)) {
            Set set;
            if (Set.class.isAssignableFrom(collectionType)) {
               set = (Set)collectionType.newInstance();
            } else if (field.getType().isEnum()) {
                set = EnumSet.noneOf((Class<? extends Enum>) field.getType());
            } else {
               set = (Set)(
                  field.get() != null && Set.class.isAssignableFrom(field.get().getClass()) ? field.get().getClass().newInstance() : Sets.newHashSet()
               );
            }

            Object raw = root.getRaw(field.key);
            if (raw instanceof Set && collectionType.isAssignableFrom(raw.getClass())) {
               set = (Set)raw;
            } else {
               deserialiseCollection(set, root, field);
            }

            value = set;
         } else if (Map.class.isAssignableFrom(type)) {
            Map<String, Object> map;
            if (Map.class.isAssignableFrom(collectionType)) {
               map = (Map<String, Object>)collectionType.newInstance();
            } else {
               boolean hasConcreteType = field.get() != null && Map.class.isAssignableFrom(field.get().getClass()) && !field.get().getClass().isInterface();
               map = hasConcreteType ? field.get() : Maps.newHashMap();
            }

            deserialiseMap(map, root, field);
            value = map;
         } else if (float[].class.isAssignableFrom(type)) {
            List<Float> floats = Lists.newArrayList();

            for (DataKey sub : root.getRelative(field.key).getIntegerSubKeys()) {
               floats.add((float)sub.getDouble(""));
            }

            value = new float[floats.size()];

            for (int i = 0; i < floats.size(); i++) {
               ((float[])value)[i] = floats.get(i);
            }
         } else if (double[].class.isAssignableFrom(type)) {
            List<Double> doubles = Lists.newArrayList();

            for (DataKey sub : root.getRelative(field.key).getIntegerSubKeys()) {
               doubles.add(sub.getDouble(""));
            }

            value = new double[doubles.size()];

            for (int i = 0; i < doubles.size(); i++) {
               ((double[])value)[i] = doubles.get(i);
            }
         } else if (int[].class.isAssignableFrom(type)) {
            List<Integer> ints = Lists.newArrayList();

            for (DataKey sub : root.getRelative(field.key).getIntegerSubKeys()) {
               ints.add(sub.getInt(""));
            }

            value = new int[ints.size()];

            for (int i = 0; i < ints.size(); i++) {
               ((int[])value)[i] = ints.get(i);
            }
         } else {
            value = deserialiseValue(field, root.getRelative(field.key));
         }

         if (value == null && field.isRequired()) {
            throw loadException;
         } else {
            if (!type.isPrimitive() && !Primitives.isWrapperType(type)) {
               if (value != null && !type.isAssignableFrom(value.getClass())) {
                  return;
               }

               field.set(value);
            } else {
               if (value == null) {
                  return;
               }

               if (!Primitives.isWrapperType(type)) {
                  type = Primitives.wrap(type);
               }

               Class<?> clazz = value.getClass();
               if (clazz == Integer.class && type != Integer.class && type != Double.class && type != Long.class && type != Float.class) {
                  return;
               }

               if (clazz == Float.class && type != Double.class && type != Float.class) {
                  return;
               }

               if (clazz == Double.class && type != Double.class) {
                  if (type != Float.class) {
                     return;
                  }

                  value = ((Double)value).floatValue();
               }

               if (clazz == Byte.class
                  && type != Short.class
                  && type != Byte.class
                  && type != Integer.class
                  && type != Double.class
                  && type != Long.class
                  && type != Float.class) {
                  return;
               }

               if (clazz == Short.class && type != Short.class && type != Integer.class && type != Double.class && type != Long.class && type != Float.class) {
                  return;
               }

               if (clazz == Character.class
                  && type != Character.class
                  && type != Short.class
                  && type != Integer.class
                  && type != Double.class
                  && type != Long.class
                  && type != Float.class) {
                  return;
               }

               field.set(value);
            }
         }
      }
   }

   private static void deserialiseCollection(Collection<Object> collection, DataKey root, PersistenceLoader.PersistField field) {
      for (DataKey subKey : root.getRelative(field.key).getSubKeys()) {
         Object loaded = deserialiseCollectionValue(field, subKey, field.persistAnnotation.valueType());
         if (loaded != null) {
            collection.add(loaded);
         }
      }
   }

   private static Object deserialiseCollectionValue(PersistenceLoader.PersistField field, DataKey subKey, Class<?> type) {
      Object deserialised = deserialiseValue(field, subKey);
      if (deserialised != null && type != Object.class) {
         Class<?> clazz = deserialised.getClass();
         if (type.isPrimitive() || Primitives.isWrapperType(type)) {
            if (!Primitives.isWrapperType(clazz)) {
               clazz = Primitives.wrap(clazz);
            }

            if (type != clazz) {
               if (type == Long.class) {
                  return ((Number)deserialised).longValue();
               }

               if (type == Byte.class) {
                  return ((Number)deserialised).byteValue();
               }

               if (type == Short.class) {
                  return ((Number)deserialised).shortValue();
               }

               if (type == Float.class) {
                  return ((Number)deserialised).floatValue();
               }

               if (type == Double.class) {
                  return ((Number)deserialised).doubleValue();
               }

               if (type == Integer.class) {
                  return ((Number)deserialised).intValue();
               }
            }
         }

         return deserialised;
      } else {
         return deserialised;
      }
   }

   private static void deserialiseMap(Map<String, Object> map, DataKey root, PersistenceLoader.PersistField field) {
      for (DataKey subKey : root.getRelative(field.key).getSubKeys()) {
         Object loaded = deserialiseCollectionValue(field, subKey, field.persistAnnotation.valueType());
         if (loaded != null) {
            map.put(subKey.name(), loaded);
         }
      }
   }

   private static Object deserialiseValue(PersistenceLoader.PersistField field, DataKey root) {
      Class<?> type = field.field.getType().isEnum() ? field.field.getType() : getGenericType(field.field);
      if (field.delegate == null && type.isEnum()) {
         Class<? extends Enum> clazz = (Class<? extends Enum>)type;
         Object obj = root.getRaw("");
         if (obj instanceof String) {
            try {
               return Enum.valueOf(clazz, obj.toString());
            } catch (IllegalArgumentException var6) {
            }
         }
      }

      return field.delegate == null ? root.getRaw("") : field.delegate.create(root);
   }

   private static void ensureDelegateLoaded(Class<? extends Persister<?>> delegateClass) {
      if (!loadedDelegates.containsKey(delegateClass)) {
         try {
            Constructor<? extends Persister<?>> constructor = delegateClass.getConstructor();
            constructor.setAccessible(true);
            loadedDelegates.put(delegateClass, (Persister<?>)constructor.newInstance());
         } catch (Exception var2) {
            var2.printStackTrace();
            loadedDelegates.put(delegateClass, null);
         }
      }
   }

   private static Persister<?> getDelegate(Field field, Class<?> fallback) {
      DelegatePersistence delegate = field.getAnnotation(DelegatePersistence.class);
      if (delegate == null) {
         return loadedDelegates.get(persistRedirects.get(fallback));
      } else {
         Persister<?> persister = loadedDelegates.get(delegate.value());
         return persister == null ? loadedDelegates.get(persistRedirects.get(fallback)) : persister;
      }
   }

   private static Field[] getFields(Class<?> clazz) {
      Field[] fields = fieldCache.get(clazz);
      if (fields == null) {
         fieldCache.put(clazz, fields = getFieldsFromClass(clazz));
      }

      return fields;
   }

   private static Field[] getFieldsFromClass(Class<?> clazz) {
      List<Field> toFilter = Lists.newArrayList(clazz.getDeclaredFields());

      for (Class<?> superClass = clazz.getSuperclass(); superClass != Object.class && superClass != null; superClass = superClass.getSuperclass()) {
         toFilter.addAll(Arrays.asList(superClass.getDeclaredFields()));
      }

      Iterator<Field> itr = toFilter.iterator();

      while (itr.hasNext()) {
         Field field = itr.next();
         field.setAccessible(true);
         Persist persistAnnotation = field.getAnnotation(Persist.class);
         if (persistAnnotation == null) {
            itr.remove();
         } else {
            DelegatePersistence delegate = field.getAnnotation(DelegatePersistence.class);
            if (delegate != null) {
               Class<? extends Persister<?>> delegateClass = delegate.value();
               ensureDelegateLoaded(delegateClass);
               Persister<?> in = loadedDelegates.get(delegateClass);
               if (in == null) {
                  itr.remove();
               }
            }
         }
      }

      return toFilter.toArray(new Field[toFilter.size()]);
   }

   private static Class<?> getGenericType(Field field) {
      if (field.getGenericType() != null && field.getGenericType() instanceof ParameterizedType) {
         Type[] args = ((ParameterizedType)field.getGenericType()).getActualTypeArguments();
         return args.length > 0 && args[0] instanceof Class ? (Class)args[0] : field.getType();
      } else {
         return field.getType();
      }
   }

   public static <T> T load(Class<? extends T> clazz, DataKey root) {
      T instance = null;

      try {
         for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            if (constructor.getParameterCount() == 0) {
               constructor.setAccessible(true);
               instance = (T)constructor.newInstance();
               break;
            }
         }
      } catch (Exception var7) {
         var7.printStackTrace();
      }

      return instance == null ? null : load(instance, root);
   }

   public static <T> T load(T instance, DataKey root) {
      Class<?> clazz = instance.getClass();
      Field[] fields = getFields(clazz);

      for (Field field : fields) {
         try {
            deserialise(new PersistenceLoader.PersistField(field, instance), root);
         } catch (Exception var9) {
            if (var9 != loadException) {
               var9.printStackTrace();
            }

            return null;
         }
      }

      if (instance instanceof Persistable) {
         ((Persistable)instance).load(root);
      }

      return instance;
   }

   public static void registerPersistDelegate(Class<?> clazz, Class<? extends Persister<?>> delegateClass) {
      persistRedirects.put(clazz, delegateClass);
      ensureDelegateLoaded(delegateClass);
   }

   public static void save(Object instance, DataKey root) {
      Class<?> clazz = instance.getClass();
      Field[] fields = getFields(clazz);

      for (Field field : fields) {
         serialise(new PersistenceLoader.PersistField(field, instance), root);
      }

      if (instance instanceof Persistable) {
         ((Persistable)instance).save(root);
      }
   }

   private static void serialise(PersistenceLoader.PersistField field, DataKey root) {
      if (field.get() != null) {
         if (Collection.class.isAssignableFrom(field.getType())) {
            Collection<?> collection = field.get();
            root.removeKey(field.key);
            int i = 0;

            for (Object object : collection) {
               String key = createRelativeKey(field.key, i);
               serialiseValue(field, root.getRelative(key), object);
               i++;
            }
         } else if (Map.class.isAssignableFrom(field.getType())) {
            Map<String, Object> map = field.get();
            root.removeKey(field.key);

            for (Entry<String, Object> entry : map.entrySet()) {
               String key = createRelativeKey(field.key, entry.getKey());
               serialiseValue(field, root.getRelative(key), entry.getValue());
            }
         } else if (float[].class.isAssignableFrom(field.getType())) {
            float[] floats = field.get();
            root.removeKey(field.key);

            for (int i = 0; i < floats.length; i++) {
               String key = createRelativeKey(field.key, i);
               serialiseValue(field, root.getRelative(key), floats[i]);
            }
         } else if (double[].class.isAssignableFrom(field.getType())) {
            double[] doubles = field.get();
            root.removeKey(field.key);

            for (int i = 0; i < doubles.length; i++) {
               String key = createRelativeKey(field.key, i);
               serialiseValue(field, root.getRelative(key), doubles[i]);
            }
         } else if (int[].class.isAssignableFrom(field.getType())) {
            int[] ints = field.get();
            root.removeKey(field.key);

            for (int i = 0; i < ints.length; i++) {
               String key = createRelativeKey(field.key, i);
               serialiseValue(field, root.getRelative(key), ints[i]);
            }
         } else {
            serialiseValue(field, root.getRelative(field.key), field.get());
         }
      }
   }

   private static void serialiseValue(PersistenceLoader.PersistField field, DataKey root, Object value) {
      if (field.delegate != null) {
         ((Persister<Object>)field.delegate).save(value, root);
      } else if (value instanceof Enum) {
         root.setRaw("", ((Enum)value).name());
      } else {
         root.setRaw("", value);
      }
   }

   static {
      registerPersistDelegate(Location.class, LocationPersister.class);
      registerPersistDelegate(ItemStack.class, ItemStackPersister.class);
      registerPersistDelegate(EulerAngle.class, EulerAnglePersister.class);
      registerPersistDelegate(UUID.class, UUIDPersister.class);
   }

   private static class GenericPersister implements Persister<Object> {
      private final Class<?> clazz;

      private GenericPersister(Class<?> clazz) {
         this.clazz = clazz;
      }

      @Override
      public Object create(DataKey root) {
         return PersistenceLoader.load(this.clazz, root);
      }

      @Override
      public void save(Object instance, DataKey root) {
         PersistenceLoader.save(instance, root);
      }
   }

   private static class PersistField {
      private final Persister<?> delegate;
      private final Field field;
      private final Object instance;
      private final String key;
      private final Persist persistAnnotation;
      private Object value;
      private static final Object NULL = new Object();

      private PersistField(Field field, Object instance) {
         this.field = field;
         this.persistAnnotation = field.getAnnotation(Persist.class);
         this.key = this.persistAnnotation.value().equals("UNINITIALISED") ? field.getName() : this.persistAnnotation.value();
         Class<?> fallback = field.getType();
         if (field.getGenericType() instanceof ParameterizedType) {
            int index = Map.class.isAssignableFrom(field.getType()) ? 1 : 0;
            fallback = (Class<?>)((ParameterizedType)field.getGenericType()).getActualTypeArguments()[index];
         }

         this.delegate = (Persister<?>)(this.persistAnnotation.reify()
            ? new PersistenceLoader.GenericPersister(fallback)
            : PersistenceLoader.getDelegate(field, fallback));
         this.instance = instance;
      }

      public <T> T get() {
         if (this.value == null) {
            try {
               this.value = this.field.get(this.instance);
            } catch (Exception var2) {
               var2.printStackTrace();
               this.value = NULL;
            }
         }

         return (T)(this.value == NULL ? null : this.value);
      }

      public Class<?> getCollectionType() {
         return this.persistAnnotation.collectionType();
      }

      public Class<?> getType() {
         return this.field.getType();
      }

      public boolean isRequired() {
         return this.persistAnnotation.required();
      }

      public void set(Object value) {
         try {
            this.field.set(this.instance, value);
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }
   }
}
