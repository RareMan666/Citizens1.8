package net.citizensnpcs.api.astar.pathfinder;

public interface BlockExaminer {
   float getCost(BlockSource var1, PathPoint var2);

   BlockExaminer.PassableState isPassable(BlockSource var1, PathPoint var2);

   public static enum PassableState {
      IGNORE,
      PASSABLE,
      UNPASSABLE;

      public static BlockExaminer.PassableState fromBoolean(boolean b) {
         return b ? PASSABLE : UNPASSABLE;
      }
   }
}
