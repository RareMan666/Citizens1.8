package net.citizensnpcs.api.astar.pathfinder;

import java.util.ListIterator;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.block.Block;
import org.bukkit.util.Vector;

public interface PathPoint {
   void addCallback(PathPoint.PathCallback var1);

   PathPoint createAtOffset(Vector var1);

   Vector getGoal();

   PathPoint getParentPoint();

   Vector getVector();

   void setVector(Vector var1);

   public interface PathCallback {
      void run(NPC var1, Block var2, ListIterator<Block> var3);
   }
}
