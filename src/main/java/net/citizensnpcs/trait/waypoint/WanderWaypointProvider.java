package net.citizensnpcs.trait.waypoint;

import ch.ethz.globis.phtree.PhTreeSolid;
import com.google.common.base.Function;
import com.google.common.base.Supplier;
import com.google.common.collect.ForwardingList;
import com.google.common.collect.Lists;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.GoalController;
import net.citizensnpcs.api.ai.goals.WanderGoal;
import net.citizensnpcs.api.astar.pathfinder.MinecraftBlockExaminer;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

public class WanderWaypointProvider implements WaypointProvider, Supplier<PhTreeSolid<Boolean>>, Function<NPC, Location> {
   private WanderGoal currentGoal;
   @Persist
   public int delay = -1;
   private NPC npc;
   private boolean paused;
   @Persist
   private final List<Location> regionCentres = Lists.newArrayList();
   private PhTreeSolid<Boolean> tree = PhTreeSolid.create(3);
   @Persist
   private String worldguardRegion;
   private Object worldguardRegionCache;
   @Persist
   public int xrange = 25;
   @Persist
   public int yrange = 3;
   private static final int DEFAULT_XRANGE = 25;
   private static final int DEFAULT_YRANGE = 3;

   public void addRegionCentre(Location centre) {
      this.regionCentres.add(centre);
      this.recalculateTree();
   }

   public void addRegionCentres(Collection<Location> centre) {
      this.regionCentres.addAll(centre);
      this.recalculateTree();
   }

   public Location apply(final NPC npc) {
      Location closestCentre = null;
      double minDist = Double.MAX_VALUE;

      for (Location centre : this.regionCentres) {
         double d = centre.distanceSquared(npc.getStoredLocation());
         if (d < minDist) {
            minDist = d;
            closestCentre = centre;
         }
      }

      if (closestCentre != null) {
         Location randomLocation = MinecraftBlockExaminer.findRandomValidLocation(
            npc.getEntity().getLocation(),
            this.xrange,
            this.yrange,
            new Function<Block, Boolean>() {
               public Boolean apply(Block block) {
                  return (block.getRelative(BlockFace.UP).isLiquid() || block.getRelative(0, 2, 0).isLiquid())
                        && npc.getNavigator().getDefaultParameters().avoidWater()
                     ? false
                     : true;
               }
            },
            Util.getFastRandom()
         );
         return randomLocation != null ? randomLocation : MinecraftBlockExaminer.findValidLocation(closestCentre, this.xrange, this.yrange);
      } else {
         return null;
      }
   }

   @Override
   public WaypointEditor createEditor(final CommandSender sender, CommandContext args) {
      return new WaypointEditor() {
         boolean editingRegions = false;
         EntityMarkers<Location> markers = new EntityMarkers<>();

         @Override
         public void begin() {
            Messaging.sendTr(sender, "citizens.editors.waypoints.wander.begin");
            if (WanderWaypointProvider.this.currentGoal != null) {
               WanderWaypointProvider.this.currentGoal.pause();
            }
         }

         @Override
         public void end() {
            Messaging.sendTr(sender, "citizens.editors.waypoints.wander.end");
            this.editingRegions = false;
            if (WanderWaypointProvider.this.currentGoal != null) {
               WanderWaypointProvider.this.currentGoal.unpause();
            }

            this.markers.destroyMarkers();
         }

         private String formatLoc(Location location) {
            return String.format("[[%d]], [[%d]], [[%d]]", location.getBlockX(), location.getBlockY(), location.getBlockZ());
         }

         @EventHandler(ignoreCancelled = true)
         public void onPlayerChat(AsyncPlayerChatEvent event) {
            if (event.getPlayer().equals(sender)) {
               final String message = event.getMessage().toLowerCase();
               if (message.startsWith("xrange") || message.startsWith("yrange")) {
                  event.setCancelled(true);
                  int range = 0;

                  try {
                     range = Integer.parseInt(message.split(" ", 2)[1]);
                     if (range <= 0) {
                        range = 0;
                     }

                     if (message.startsWith("xrange")) {
                        WanderWaypointProvider.this.xrange = range;
                     } else {
                        WanderWaypointProvider.this.yrange = range;
                     }

                     if (WanderWaypointProvider.this.currentGoal != null) {
                        WanderWaypointProvider.this.currentGoal.setXYRange(WanderWaypointProvider.this.xrange, WanderWaypointProvider.this.yrange);
                     }

                     WanderWaypointProvider.this.recalculateTree();
                  } catch (Exception var6) {
                  }

                  Bukkit.getScheduler()
                     .scheduleSyncDelayedTask(
                        CitizensAPI.getPlugin(),
                        new Runnable() {
                           @Override
                           public void run() {
                              Messaging.sendTr(
                                 sender, "citizens.editors.waypoints.wander.range-set", WanderWaypointProvider.this.xrange, WanderWaypointProvider.this.yrange
                              );
                           }
                        }
                     );
               } else if (message.startsWith("regions")) {
                  event.setCancelled(true);
                  this.editingRegions = !this.editingRegions;
                  Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                     @Override
                     public void run() {
                        if (editingRegions) {
                           for (Location regionCentre : WanderWaypointProvider.this.regionCentres) {
                              Entity entity = markers.createMarker(regionCentre, regionCentre);
                              entity.setMetadata("wandermarker", new FixedMetadataValue(CitizensAPI.getPlugin(), regionCentre));
                           }

                           Messaging.sendTr(sender, "citizens.editors.waypoints.wander.editing-regions");
                        } else {
                           markers.destroyMarkers();
                           Messaging.sendTr(sender, "citizens.editors.waypoints.wander.editing-regions-stop");
                        }
                     }
                  });
               } else if (message.startsWith("delay")) {
                  event.setCancelled(true);

                  try {
                     WanderWaypointProvider.this.delay = Integer.parseInt(message.split(" ")[1]);
                     if (WanderWaypointProvider.this.currentGoal != null) {
                        WanderWaypointProvider.this.currentGoal.setDelay(WanderWaypointProvider.this.delay);
                     }

                     Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                        @Override
                        public void run() {
                           Messaging.sendTr(sender, "citizens.editors.waypoints.wander.delay-set", WanderWaypointProvider.this.delay);
                        }
                     });
                  } catch (Exception var5) {
                     Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                        @Override
                        public void run() {
                           Messaging.sendErrorTr(sender, "citizens.editors.waypoints.wander.invalid-delay");
                        }
                     });
                  }
               } else if (message.startsWith("worldguardregion")) {
                  event.setCancelled(true);
                  Bukkit.getScheduler()
                     .scheduleSyncDelayedTask(
                        CitizensAPI.getPlugin(),
                        new Runnable() {
                           @Override
                           public void run() {
                              Object region = null;
                              String regionId = message.replace("worldguardregion ", "");

                              try {
                              } catch (Exception var4) {
                                 var4.printStackTrace();
                              }

                              if (region == null) {
                                 Messaging.sendErrorTr(sender, "citizens.editors.waypoints.wander.worldguard-region-not-found");
                              } else {
                                 WanderWaypointProvider.this.worldguardRegion = regionId;
                                 if (WanderWaypointProvider.this.currentGoal != null) {
                                    WanderWaypointProvider.this.currentGoal.setWorldGuardRegion(region);
                                 }

                                 Messaging.sendErrorTr(sender, "citizens.editors.waypoints.wander.worldguard-region-set", regionId);
                              }
                           }
                        }
                     );
               }
            }
         }

         @EventHandler(ignoreCancelled = true)
         public void onPlayerInteract(PlayerInteractEvent event) {
            if (event.getPlayer().equals(sender)
               && event.getAction() != Action.PHYSICAL
               && WanderWaypointProvider.this.npc.isSpawned()
               && this.editingRegions
               && event.getPlayer().getWorld() == WanderWaypointProvider.this.npc.getEntity().getWorld()
               && !Util.isOffHand(event)) {
               if (event.getAction() == Action.LEFT_CLICK_BLOCK || event.getAction() == Action.LEFT_CLICK_AIR) {
                  if (event.getClickedBlock() == null) {
                     return;
                  }

                  event.setCancelled(true);
                  Location at = event.getClickedBlock().getLocation().add(0.0, 1.0, 0.0);
                  if (!WanderWaypointProvider.this.regionCentres.contains(at)) {
                     WanderWaypointProvider.this.regionCentres.add(at);
                     Entity entity = this.markers.createMarker(at, at);
                     entity.setMetadata("wandermarker", new FixedMetadataValue(CitizensAPI.getPlugin(), at));
                     Messaging.sendTr(
                        sender, "citizens.editors.waypoints.wander.added-region", this.formatLoc(at), WanderWaypointProvider.this.regionCentres.size()
                     );
                     WanderWaypointProvider.this.recalculateTree();
                  }
               }
            }
         }

         @EventHandler(ignoreCancelled = true)
         public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
            if (sender.equals(event.getPlayer()) && this.editingRegions && !Util.isOffHand(event)) {
               if (event.getRightClicked().hasMetadata("wandermarker")) {
                  WanderWaypointProvider.this.regionCentres.remove(((MetadataValue)event.getRightClicked().getMetadata("wandermarker").get(0)).value());
                  this.markers.removeMarker((Location)((MetadataValue)event.getRightClicked().getMetadata("wandermarker").get(0)).value());
                  Messaging.sendTr(
                     sender,
                     "citizens.editors.waypoints.wander.removed-region",
                     this.formatLoc((Location)((MetadataValue)event.getRightClicked().getMetadata("wandermarker").get(0)).value()),
                     WanderWaypointProvider.this.regionCentres.size()
                  );
                  WanderWaypointProvider.this.recalculateTree();
               }
            }
         }
      };
   }

   public PhTreeSolid<Boolean> get() {
      return this.regionCentres.isEmpty() ? null : this.tree;
   }

   public List<Location> getRegionCentres() {
      return new WanderWaypointProvider.RecalculateList();
   }

   public Object getWorldGuardRegion() {
      if (this.worldguardRegion == null) {
         return null;
      } else if (this.worldguardRegionCache != null) {
         return this.worldguardRegionCache;
      } else {

          return null;
      }
   }

   @Override
   public boolean isPaused() {
      return this.paused;
   }

   @Override
   public void load(DataKey key) {
      this.recalculateTree();
   }

   @Override
   public void onRemove() {
      this.npc.getDefaultGoalController().removeGoal(this.currentGoal);
   }

   @Override
   public void onSpawn(NPC npc) {
      this.npc = npc;
      if (this.currentGoal == null) {
         this.currentGoal = WanderGoal.createWithNPCAndRangeAndTreeAndFallbackAndRegion(npc, this.xrange, this.yrange, this, this, this.getWorldGuardRegion());
         this.currentGoal.setDelay(this.delay);
      }

      Iterator<GoalController.GoalEntry> itr = npc.getDefaultGoalController().iterator();

      while (itr.hasNext()) {
         if (itr.next() instanceof WanderGoal) {
            itr.remove();
         }
      }

      npc.getDefaultGoalController().addGoal(this.currentGoal, 1);
   }

   private void recalculateTree() {
      this.tree.clear();
      this.tree = PhTreeSolid.create(3);

      for (Location loc : this.regionCentres) {
         long[] lower = new long[]{loc.getBlockX() - this.xrange, loc.getBlockY() - this.yrange, loc.getBlockZ() - this.xrange};
         long[] upper = new long[]{loc.getBlockX() + this.xrange, loc.getBlockY() + this.yrange, loc.getBlockZ() + this.xrange};
         this.tree.put(lower, upper, true);
      }
   }

   public void removeRegionCentre(Location centre) {
      this.regionCentres.remove(centre);
      this.recalculateTree();
   }

   public void removeRegionCentres(Collection<Location> centre) {
      this.regionCentres.removeAll(centre);
      this.recalculateTree();
   }

   @Override
   public void save(DataKey key) {
   }

   @Override
   public void setPaused(boolean paused) {
      this.paused = paused;
   }

   public void setXYRange(int xrange, int yrange) {
      this.xrange = xrange;
      this.yrange = yrange;
      if (this.currentGoal != null) {
         this.currentGoal.setXYRange(xrange, yrange);
      }
   }

   private class RecalculateList extends ForwardingList<Location> {
      private RecalculateList() {
      }

      public void add(int idx, Location loc) {
         super.add(idx, loc);
         WanderWaypointProvider.this.recalculateTree();
      }

      public boolean add(Location loc) {
         boolean val = super.add(loc);
         WanderWaypointProvider.this.recalculateTree();
         return val;
      }

      protected List<Location> delegate() {
         return WanderWaypointProvider.this.regionCentres;
      }

      public Location remove(int idx) {
         Location val = (Location)super.remove(idx);
         WanderWaypointProvider.this.recalculateTree();
         return val;
      }

      public Location set(int idx, Location idx2) {
         Location val = (Location)super.set(idx, idx2);
         WanderWaypointProvider.this.recalculateTree();
         return val;
      }
   }
}
