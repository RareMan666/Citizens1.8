package net.citizensnpcs.api.util;

import com.google.common.io.Files;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class YamlStorage implements FileStorage {
   private final FileConfiguration config = new YamlConfiguration();
   private final File file;

   public YamlStorage(File file) {
      this(file, null);
   }

   public YamlStorage(File file, String header) {
      this.file = file;
      if (!file.exists()) {
         this.create();
         if (header != null) {
            this.config.options().header(header);
         }

         this.save();
      }
   }

   private void create() {
      try {
         Bukkit.getLogger().log(Level.INFO, "Creating file: " + this.file.getName());
         this.file.getParentFile().mkdirs();
         this.file.createNewFile();
      } catch (IOException var2) {
         Bukkit.getLogger().log(Level.SEVERE, "Could not create file: " + this.file.getName());
      }
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj != null && this.getClass() == obj.getClass()) {
         YamlStorage other = (YamlStorage)obj;
         if (this.file == null) {
            if (other.file != null) {
               return false;
            }
         } else if (!this.file.equals(other.file)) {
            return false;
         }

         return true;
      } else {
         return false;
      }
   }

   @Override
   public File getFile() {
      return this.file;
   }

   public YamlStorage.YamlKey getKey(String root) {
      return new YamlStorage.YamlKey(root);
   }

   @Override
   public int hashCode() {
      int prime = 31;
      int result = 1;
      return 31 * result + (this.file == null ? 0 : this.file.hashCode());
   }

   @Override
   public boolean load() {
      try {
         this.config.load(this.file);
         return true;
      } catch (Exception var2) {
         var2.printStackTrace();
         return false;
      }
   }

   private boolean pathExists(String key) {
      return this.config.get(key) != null;
   }

   @Override
   public void save() {
      try {
         Files.createParentDirs(this.file);
         File temporaryFile = File.createTempFile(this.file.getName(), null, this.file.getParentFile());
         temporaryFile.deleteOnExit();
         this.config.save(temporaryFile);
         this.file.delete();
         temporaryFile.renameTo(this.file);
         temporaryFile.delete();
      } catch (Exception var2) {
         var2.printStackTrace();
      }
   }

   @Override
   public String toString() {
      return "YamlStorage {file=" + this.file + "}";
   }

   public class YamlKey extends DataKey {
      public YamlKey(String root) {
         super(root);
      }

      @Override
      public boolean equals(Object obj) {
         if (this == obj) {
            return true;
         } else if (super.equals(obj) && this.getClass() == obj.getClass()) {
            YamlStorage.YamlKey other = (YamlStorage.YamlKey)obj;
            return this.getOuterType().equals(other.getOuterType());
         } else {
            return false;
         }
      }

      @Override
      public boolean getBoolean(String key) {
         String path = this.createRelativeKey(key);
         if (YamlStorage.this.pathExists(path)) {
            return YamlStorage.this.config.getString(path) == null
               ? YamlStorage.this.config.getBoolean(path)
               : Boolean.parseBoolean(YamlStorage.this.config.getString(path));
         } else {
            return false;
         }
      }

      @Override
      public boolean getBoolean(String key, boolean def) {
         return YamlStorage.this.config.getBoolean(this.createRelativeKey(key), def);
      }

      @Override
      public double getDouble(String key) {
         return this.getDouble(key, 0.0);
      }

      @Override
      public double getDouble(String key, double def) {
         String path = this.createRelativeKey(key);
         if (YamlStorage.this.pathExists(path)) {
            Object value = YamlStorage.this.config.get(path);
            if (value instanceof Number) {
               return ((Number)value).doubleValue();
            } else {
               String raw = value.toString();
               return raw.isEmpty() ? def : Double.parseDouble(raw);
            }
         } else {
            return def;
         }
      }

      @Override
      public int getInt(String key) {
         return this.getInt(key, 0);
      }

      @Override
      public int getInt(String key, int def) {
         String path = this.createRelativeKey(key);
         if (YamlStorage.this.pathExists(path)) {
            Object value = YamlStorage.this.config.get(path);
            if (value instanceof Number) {
               return ((Number)value).intValue();
            } else {
               String raw = value.toString();
               return raw.isEmpty() ? def : Integer.parseInt(raw);
            }
         } else {
            return def;
         }
      }

      @Override
      public long getLong(String key) {
         return this.getLong(key, 0L);
      }

      @Override
      public long getLong(String key, long def) {
         String path = this.createRelativeKey(key);
         if (YamlStorage.this.pathExists(path)) {
            Object value = YamlStorage.this.config.get(path);
            if (value instanceof Number) {
               return ((Number)value).longValue();
            } else {
               String raw = value.toString();
               return raw.isEmpty() ? def : Long.parseLong(raw);
            }
         } else {
            return def;
         }
      }

      private YamlStorage getOuterType() {
         return YamlStorage.this;
      }

      @Override
      public Object getRaw(String key) {
         return YamlStorage.this.config.get(this.createRelativeKey(key));
      }

      public YamlStorage.YamlKey getRelative(String relative) {
         return relative != null && !relative.isEmpty() ? YamlStorage.this.new YamlKey(this.createRelativeKey(relative)) : this;
      }

      public YamlStorage getStorage() {
         return YamlStorage.this;
      }

      @Override
      public String getString(String key) {
         String path = this.createRelativeKey(key);
         return YamlStorage.this.pathExists(path) ? YamlStorage.this.config.get(path).toString() : "";
      }

      @Override
      public Iterable<DataKey> getSubKeys() {
         ConfigurationSection section = YamlStorage.this.config.getConfigurationSection(this.path);
         if (section == null) {
            return Collections.emptyList();
         } else {
            List<DataKey> res = new ArrayList<>();

            for (String key : section.getKeys(false)) {
               res.add(this.getRelative(key));
            }

            return res;
         }
      }

      @Override
      public Map<String, Object> getValuesDeep() {
         ConfigurationSection subSection = YamlStorage.this.config.getConfigurationSection(this.path);
         return subSection == null ? Collections.emptyMap() : subSection.getValues(true);
      }

      @Override
      public int hashCode() {
         int prime = 31;
         return 31 * super.hashCode() + this.getOuterType().hashCode();
      }

      @Override
      public boolean keyExists(String key) {
         Object value = YamlStorage.this.config.get(this.createRelativeKey(key));
         return value != null;
      }

      @Override
      public String name() {
         int last = this.path.lastIndexOf(46);
         return this.path.substring(last == 0 ? 0 : last + 1);
      }

      @Override
      public void removeKey(String key) {
         YamlStorage.this.config.set(this.createRelativeKey(key), null);
      }

      @Override
      public void setBoolean(String key, boolean value) {
         YamlStorage.this.config.set(this.createRelativeKey(key), value);
      }

      @Override
      public void setDouble(String key, double value) {
         YamlStorage.this.config.set(this.createRelativeKey(key), String.valueOf(value));
      }

      @Override
      public void setInt(String key, int value) {
         YamlStorage.this.config.set(this.createRelativeKey(key), value);
      }

      @Override
      public void setLong(String key, long value) {
         YamlStorage.this.config.set(this.createRelativeKey(key), value);
      }

      @Override
      public void setRaw(String key, Object value) {
         YamlStorage.this.config.set(this.createRelativeKey(key), value);
      }

      @Override
      public void setString(String key, String value) {
         YamlStorage.this.config.set(this.createRelativeKey(key), value);
      }

      @Override
      public String toString() {
         return "YamlKey [path=" + this.path + "]";
      }
   }
}
