package net.citizensnpcs.api.util;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.CommandSender;

public class Paginator {
   private boolean console;
   private String header;
   private final List<String> lines = new ArrayList<>();
   private static final int LINES_PER_PAGE = 9;

   public void addLine(String line) {
      this.lines.add(line);
   }

   public Paginator console(boolean console) {
      this.console = console;
      return this;
   }

   public Paginator header(String header) {
      this.header = header;
      return this;
   }

   public boolean sendPage(CommandSender sender, int page) {
      int linesPerPage = this.console ? 200 : 9;
      int pages = (int)(Math.ceil((double)this.lines.size() / linesPerPage) == 0.0 ? 1.0 : Math.ceil((double)this.lines.size() / linesPerPage));
      if (page > 0 && page <= pages) {
         int startIndex = linesPerPage * page - linesPerPage;
         int endIndex = page * linesPerPage;
         Messaging.send(sender, wrapHeader("[[" + this.header + " <f>" + page + "/" + pages));
         if (this.lines.size() < endIndex) {
            endIndex = this.lines.size();
         }

         for (String line : this.lines.subList(startIndex, endIndex)) {
            Messaging.send(sender, line);
         }

         return true;
      } else {
         return false;
      }
   }

   public static String wrapHeader(Object string) {
      return "[[=====[ " + string.toString() + " [[]=====";
   }
}
