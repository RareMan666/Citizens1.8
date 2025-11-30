package net.citizensnpcs.api.astar.pathfinder;

import com.google.common.base.Function;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;
import net.citizensnpcs.api.astar.Agent;
import net.citizensnpcs.api.astar.Plan;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.util.SpigotUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class Path implements Plan {
   private List<Block> blockList;
   private int index = 0;
   private final Path.PathEntry[] path;
   private static Material YELLOW_FLOWER = Material.valueOf("YELLOW_FLOWER");

   public Path(Collection<Vector> vector) {
      this.path = (Path.PathEntry[])Iterables.toArray(Iterables.transform(vector, new Function<Vector, Path.PathEntry>() {
         public Path.PathEntry apply(Vector input) {
            return Path.this.new PathEntry(input, Collections.emptyList());
         }
      }), Path.PathEntry.class);
   }

   Path(Iterable<VectorNode> unfiltered) {
      this.path = this.cull(unfiltered);
   }

   private Path.PathEntry[] cull(Iterable<VectorNode> unfiltered) {
      List<Path.PathEntry> path = Lists.newArrayList();

      for (VectorNode node : unfiltered) {
         Vector vector = node.location;
         path.add(new Path.PathEntry(vector, node.callbacks));
      }

      return path.toArray(new Path.PathEntry[path.size()]);
   }

   public void debug() {
      for (Player player : Bukkit.getOnlinePlayers()) {
         for (Path.PathEntry entry : this.path) {
               player.sendBlockChange(entry.vector.toLocation(player.getWorld()), YELLOW_FLOWER, (byte)0);
         }
      }
   }

   public void debugEnd() {
      for (Player player : Bukkit.getOnlinePlayers()) {
         for (Path.PathEntry entry : this.path) {
            Block block = entry.vector.toLocation(player.getWorld()).getBlock();
               player.sendBlockChange(block.getLocation(), block.getType(), block.getData());
         }
      }
   }

   public Vector getCurrentVector() {
      return this.path[this.index].vector;
   }

   public Iterable<Vector> getPath() {
      return Iterables.transform(Arrays.asList(this.path), new Function<Path.PathEntry, Vector>() {
         public Vector apply(Path.PathEntry input) {
            return input.vector;
         }
      });
   }

   @Override
   public boolean isComplete() {
      return this.index >= this.path.length;
   }

   public void run(NPC npc) {
      this.path[this.index].run(npc);
   }

   @Override
   public String toString() {
      return Arrays.toString((Object[])this.path);
   }

   @Override
   public void update(Agent agent) {
      if (!this.isComplete()) {
         this.index++;
      }
   }

   private class PathEntry {
      final List<PathPoint.PathCallback> callbacks;
      final Vector vector;

      private PathEntry(Vector vector, List<PathPoint.PathCallback> callbacks) {
         this.vector = vector;
         this.callbacks = callbacks;
      }

      private Block getBlockUsingWorld(World world) {
         return world.getBlockAt(this.vector.getBlockX(), this.vector.getBlockY(), this.vector.getBlockZ());
      }

      public void run(final NPC npc) {
         if (this.callbacks != null) {
            Block block = this.getBlockUsingWorld(npc.getEntity().getWorld());

            for (PathPoint.PathCallback callback : this.callbacks) {
               if (Path.this.blockList == null) {
                  Path.this.blockList = Lists.transform(Arrays.asList(Path.this.path), new Function<Path.PathEntry, Block>() {
                     public Block apply(Path.PathEntry input) {
                        return npc.getEntity().getWorld().getBlockAt(input.vector.getBlockX(), input.vector.getBlockY(), input.vector.getBlockZ());
                     }
                  });
               }

               ListIterator<Block> vec = Path.this.blockList.listIterator();
               if (Path.this.index > 0) {
                  while (Path.this.index != vec.nextIndex()) {
                     vec.next();
                  }
               }

               callback.run(npc, block, vec);
            }
         }
      }

      @Override
      public String toString() {
         return this.vector.toString();
      }
   }
}
