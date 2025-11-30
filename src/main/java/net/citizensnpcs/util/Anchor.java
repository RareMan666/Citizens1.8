package net.citizensnpcs.util;

import org.apache.commons.lang.builder.EqualsBuilder;
import org.apache.commons.lang.builder.HashCodeBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;

public class Anchor {
   private Location location;
   private final String name;
   private final String unloaded_value;

   public Anchor(String name, Location location) {
      this.location = location;
      this.name = name;
      this.unloaded_value = location.getWorld().getName() + ';' + location.getX() + ';' + location.getY() + ';' + location.getZ();
   }

   public Anchor(String name, String unloaded_value) {
      this.location = null;
      this.unloaded_value = unloaded_value;
      this.name = name;
   }

   @Override
   public boolean equals(Object object) {
      if (object == null) {
         return false;
      } else if (object == this) {
         return true;
      } else if (object.getClass() != this.getClass()) {
         return false;
      } else {
         Anchor op = (Anchor)object;
         return new EqualsBuilder().append(this.name, op.name).isEquals();
      }
   }

   public Location getLocation() {
      return this.location;
   }

   public String getName() {
      return this.name;
   }

   public String[] getUnloadedValue() {
      return this.unloaded_value.split(";");
   }

   @Override
   public int hashCode() {
      return new HashCodeBuilder(13, 21).append(this.name).toHashCode();
   }

   public boolean isLoaded() {
      return this.location != null;
   }

   public boolean load() {
      try {
         String[] parts = this.getUnloadedValue();
         this.location = new Location(Bukkit.getWorld(parts[0]), Double.valueOf(parts[1]), Double.valueOf(parts[2]), Double.valueOf(parts[3]));
      } catch (Exception var2) {
      }

      return this.location != null;
   }

   public String stringValue() {
      return this.name + ';' + this.unloaded_value;
   }

   @Override
   public String toString() {
      String[] parts = this.getUnloadedValue();
      return "Anchor{Name='" + this.name + "';World='" + parts[0] + "';Location='" + parts[1] + ',' + parts[2] + ',' + parts[3] + "';}";
   }
}
