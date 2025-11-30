package lib.trove.impl;

public class Constants {
   private static final boolean VERBOSE = System.getProperty("lib.trove.verbose", null) != null;
   public static final int DEFAULT_CAPACITY = 10;
   public static final float DEFAULT_LOAD_FACTOR = 0.5F;
   public static final byte DEFAULT_BYTE_NO_ENTRY_VALUE;
   public static final short DEFAULT_SHORT_NO_ENTRY_VALUE;
   public static final char DEFAULT_CHAR_NO_ENTRY_VALUE;
   public static final int DEFAULT_INT_NO_ENTRY_VALUE;
   public static final long DEFAULT_LONG_NO_ENTRY_VALUE;
   public static final float DEFAULT_FLOAT_NO_ENTRY_VALUE;
   public static final double DEFAULT_DOUBLE_NO_ENTRY_VALUE;

   static {
      String property = System.getProperty("lib.trove.no_entry.byte", "0");
      byte value;
      if ("MAX_VALUE".equalsIgnoreCase(property)) {
         value = (byte)127;
      } else if ("MIN_VALUE".equalsIgnoreCase(property)) {
         value = (byte)-128;
      } else {
         value = Byte.valueOf(property);
      }

      if (value > 127) {
         value = (byte)127;
      } else if (value < -128) {
         value = (byte)-128;
      }

      DEFAULT_BYTE_NO_ENTRY_VALUE = value;
      if (VERBOSE) {
         System.out.println("DEFAULT_BYTE_NO_ENTRY_VALUE: " + DEFAULT_BYTE_NO_ENTRY_VALUE);
      }

      property = System.getProperty("lib.trove.no_entry.short", "0");
      if ("MAX_VALUE".equalsIgnoreCase(property)) {
         value = (byte)32767;
      } else if ("MIN_VALUE".equalsIgnoreCase(property)) {
         value = (byte)-32768;
      } else {
         value = (byte)Short.valueOf(property);
      }

      if (value > 32767) {
         value = (byte)32767;
      } else if (value < -32768) {
         value = (byte)-32768;
      }

      DEFAULT_SHORT_NO_ENTRY_VALUE = value;
      if (VERBOSE) {
         System.out.println("DEFAULT_SHORT_NO_ENTRY_VALUE: " + DEFAULT_SHORT_NO_ENTRY_VALUE);
      }

      property = System.getProperty("lib.trove.no_entry.char", "\u0000");
      char valuex;
      if ("MAX_VALUE".equalsIgnoreCase(property)) {
         valuex = '\uffff';
      } else if ("MIN_VALUE".equalsIgnoreCase(property)) {
         valuex = 0;
      } else {
         valuex = property.toCharArray()[0];
      }

      if (valuex > '\uffff') {
         valuex = '\uffff';
      } else if (valuex < 0) {
         valuex = 0;
      }

      DEFAULT_CHAR_NO_ENTRY_VALUE = valuex;
      if (VERBOSE) {
         System.out.println("DEFAULT_CHAR_NO_ENTRY_VALUE: " + Integer.valueOf(valuex));
      }

      property = System.getProperty("lib.trove.no_entry.int", "0");
      if ("MAX_VALUE".equalsIgnoreCase(property)) {
         value = (byte)Integer.MAX_VALUE;
      } else if ("MIN_VALUE".equalsIgnoreCase(property)) {
         value = (byte)Integer.MIN_VALUE;
      } else {
         value = (byte)Integer.valueOf(property);
      }

      DEFAULT_INT_NO_ENTRY_VALUE = value;
      if (VERBOSE) {
         System.out.println("DEFAULT_INT_NO_ENTRY_VALUE: " + DEFAULT_INT_NO_ENTRY_VALUE);
      }

      String propertyx = System.getProperty("lib.trove.no_entry.long", "0");
      long valuexx;
      if ("MAX_VALUE".equalsIgnoreCase(propertyx)) {
         valuexx = Long.MAX_VALUE;
      } else if ("MIN_VALUE".equalsIgnoreCase(propertyx)) {
         valuexx = Long.MIN_VALUE;
      } else {
         valuexx = Long.valueOf(propertyx);
      }

      DEFAULT_LONG_NO_ENTRY_VALUE = valuexx;
      if (VERBOSE) {
         System.out.println("DEFAULT_LONG_NO_ENTRY_VALUE: " + DEFAULT_LONG_NO_ENTRY_VALUE);
      }

      property = System.getProperty("lib.trove.no_entry.float", "0");
      float valuexxx;
      if ("MAX_VALUE".equalsIgnoreCase(property)) {
         valuexxx = Float.MAX_VALUE;
      } else if ("MIN_VALUE".equalsIgnoreCase(property)) {
         valuexxx = Float.MIN_VALUE;
      } else if ("MIN_NORMAL".equalsIgnoreCase(property)) {
         valuexxx = Float.MIN_NORMAL;
      } else if ("NEGATIVE_INFINITY".equalsIgnoreCase(property)) {
         valuexxx = Float.NEGATIVE_INFINITY;
      } else if ("POSITIVE_INFINITY".equalsIgnoreCase(property)) {
         valuexxx = Float.POSITIVE_INFINITY;
      } else {
         valuexxx = Float.valueOf(property);
      }

      DEFAULT_FLOAT_NO_ENTRY_VALUE = valuexxx;
      if (VERBOSE) {
         System.out.println("DEFAULT_FLOAT_NO_ENTRY_VALUE: " + DEFAULT_FLOAT_NO_ENTRY_VALUE);
      }

      propertyx = System.getProperty("lib.trove.no_entry.double", "0");
      double valuexxxx;
      if ("MAX_VALUE".equalsIgnoreCase(propertyx)) {
         valuexxxx = Double.MAX_VALUE;
      } else if ("MIN_VALUE".equalsIgnoreCase(propertyx)) {
         valuexxxx = Double.MIN_VALUE;
      } else if ("MIN_NORMAL".equalsIgnoreCase(propertyx)) {
         valuexxxx = Double.MIN_NORMAL;
      } else if ("NEGATIVE_INFINITY".equalsIgnoreCase(propertyx)) {
         valuexxxx = Double.NEGATIVE_INFINITY;
      } else if ("POSITIVE_INFINITY".equalsIgnoreCase(propertyx)) {
         valuexxxx = Double.POSITIVE_INFINITY;
      } else {
         valuexxxx = Double.valueOf(propertyx);
      }

      DEFAULT_DOUBLE_NO_ENTRY_VALUE = valuexxxx;
      if (VERBOSE) {
         System.out.println("DEFAULT_DOUBLE_NO_ENTRY_VALUE: " + DEFAULT_DOUBLE_NO_ENTRY_VALUE);
      }
   }
}
