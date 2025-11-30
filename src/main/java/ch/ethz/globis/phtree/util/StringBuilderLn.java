package ch.ethz.globis.phtree.util;

public class StringBuilderLn {
   private static final String NL = System.lineSeparator();
   private final StringBuilder sb = new StringBuilder();

   public void append(String str) {
      this.sb.append(str);
   }

   public void appendLn(String str) {
      this.sb.append(str + NL);
   }

   @Override
   public String toString() {
      return this.sb.toString();
   }
}
