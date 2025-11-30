package net.citizensnpcs.api.astar.pathfinder;

import java.util.List;

public interface NeighbourGeneratorBlockExaminer extends BlockExaminer {
   List<PathPoint> getNeighbours(BlockSource var1, PathPoint var2);
}
