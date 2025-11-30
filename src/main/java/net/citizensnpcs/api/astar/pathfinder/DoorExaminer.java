package net.citizensnpcs.api.astar.pathfinder;

import java.util.ListIterator;
import net.citizensnpcs.api.event.NPCOpenDoorEvent;
import net.citizensnpcs.api.event.NPCOpenGateEvent;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.material.Door;
import org.bukkit.material.MaterialData;

public class DoorExaminer implements BlockExaminer {
   @Override
   public float getCost(BlockSource source, PathPoint point) {
      return 0.0F;
   }

   @Override
   public BlockExaminer.PassableState isPassable(BlockSource source, PathPoint point) {
      Material in = source.getMaterialAt(point.getVector());
      if (!MinecraftBlockExaminer.isDoor(in) && !MinecraftBlockExaminer.isGate(in)) {
         return BlockExaminer.PassableState.IGNORE;
      } else {
         point.addCallback(new DoorExaminer.DoorOpener());
         return BlockExaminer.PassableState.PASSABLE;
      }
   }

   static class DoorOpener implements PathPoint.PathCallback {
      boolean opened = false;
      private static boolean SUPPORTS_SOUNDS = true;

      private void close(Block point) {
         this.closeOpenable(point);
      }

      private void closeOpenable(Block point) {
            point = this.getCorrectDoor(point);
            BlockState state = point.getState();
            var open = (MaterialData & org.bukkit.material.Openable)state.getData();
            if (!open.isOpen()) {
               return;
            }

            open.setOpen(false);
            state.setData((MaterialData)open);
            state.update();


          SUPPORTS_SOUNDS = false;
      }

      private Block getCorrectDoor(Block point) {
         MaterialData data = point.getState().getData();
         if (data instanceof Door) {
            return point;
         } else {
            Door door = (Door)data;
            boolean bottom = !door.isTopHalf();
            return bottom ? point : point.getRelative(BlockFace.DOWN);
         }
      }

      private void open(NPC npc, Block point) {
            point = this.getCorrectDoor(point);
            BlockState state = point.getState();
            var openx = (MaterialData & org.bukkit.material.Openable)state.getData();
            if (openx.isOpen()) {
               return;
            }

            Cancellable event = (Cancellable)(MinecraftBlockExaminer.isDoor(point.getType())
               ? new NPCOpenDoorEvent(npc, point)
               : new NPCOpenGateEvent(npc, point));
            Bukkit.getPluginManager().callEvent((Event)event);
            if (event.isCancelled()) {
               return;
            }

            openx.setOpen(true);
            state.setData((MaterialData)openx);
            state.update();
            this.opened = true;


          SUPPORTS_SOUNDS = false;
      }

      @Override
      public void run(NPC npc, Block point, ListIterator<Block> path) {
         if (MinecraftBlockExaminer.isDoor(point.getType())) {
            if (npc.getStoredLocation().distanceSquared(point.getLocation().add(0.5, 0.0, 0.5)) > 4.0) {
               if (this.opened) {
                  this.close(point);
                  this.opened = false;
               }
            } else {
               this.open(npc, point);
            }
         }
      }
   }
}
