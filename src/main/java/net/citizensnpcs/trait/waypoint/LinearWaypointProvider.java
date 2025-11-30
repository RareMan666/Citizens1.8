package net.citizensnpcs.trait.waypoint;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.citizensnpcs.Settings;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.Goal;
import net.citizensnpcs.api.ai.GoalSelector;
import net.citizensnpcs.api.ai.Navigator;
import net.citizensnpcs.api.ai.event.CancelReason;
import net.citizensnpcs.api.ai.event.NavigatorCallback;
import net.citizensnpcs.api.astar.pathfinder.MinecraftBlockExaminer;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.command.exception.CommandException;
import net.citizensnpcs.api.event.NPCDespawnEvent;
import net.citizensnpcs.api.event.NPCRemoveEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.persistence.PersistenceLoader;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.editor.Editor;
import net.citizensnpcs.trait.waypoint.triggers.TriggerEditPrompt;
import net.citizensnpcs.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.conversations.Conversation;
import org.bukkit.conversations.ConversationAbandonedEvent;
import org.bukkit.conversations.ConversationAbandonedListener;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.Vector;

public class LinearWaypointProvider implements WaypointProvider.EnumerableWaypointProvider {
   private final Map<LinearWaypointProvider.SourceDestinationPair, Iterable<Vector>> cachedPaths = Maps.newHashMap();
   @Persist
   private boolean cachePaths = Settings.Setting.DEFAULT_CACHE_WAYPOINT_PATHS.asBoolean();
   private LinearWaypointProvider.LinearWaypointGoal currentGoal;
   @Persist
   private boolean cycle = false;
   private NPC npc;
   private final List<Waypoint> waypoints = Lists.newArrayList();

   public LinearWaypointProvider() {
   }

   public LinearWaypointProvider(NPC npc) {
      this.npc = npc;
   }

   @Override
   public WaypointEditor createEditor(CommandSender sender, CommandContext args) {
      if (args.hasFlag('h')) {
         try {
            if (args.getSenderLocation() != null) {
               this.waypoints.add(new Waypoint(args.getSenderLocation()));
            }
         } catch (CommandException var4) {
            Messaging.sendError(sender, var4.getMessage());
         }

         return null;
      } else if (args.hasValueFlag("at")) {
         try {
            Location location = CommandContext.parseLocation(args.getSenderLocation(), args.getFlag("at"));
            if (location != null) {
               this.waypoints.add(new Waypoint(location));
            }
         } catch (CommandException var5) {
            Messaging.sendError(sender, var5.getMessage());
         }

         return null;
      } else if (args.hasFlag('c')) {
         this.waypoints.clear();
         this.cachedPaths.clear();
         return null;
      } else if (args.hasFlag('l')) {
         if (this.waypoints.size() > 0) {
            this.waypoints.remove(this.waypoints.size() - 1);
         }

         return null;
      } else if (args.hasFlag('p')) {
         this.setPaused(!this.isPaused());
         return null;
      } else if (args.hasFlag('k')) {
         this.cachePaths = !this.cachePaths;
         return null;
      } else if (!(sender instanceof Player)) {
         Messaging.sendErrorTr(sender, "citizens.commands.requirements.must-be-ingame");
         return null;
      } else {
         return new LinearWaypointProvider.LinearWaypointEditor((Player)sender);
      }
   }

   public Waypoint getCurrentWaypoint() {
      return this.currentGoal != null && this.currentGoal.currentDestination != null ? this.currentGoal.currentDestination : null;
   }

   @Override
   public boolean isPaused() {
      return this.currentGoal == null ? false : this.currentGoal.isPaused();
   }

   @Override
   public void load(DataKey key) {
      for (DataKey root : key.getRelative("points").getIntegerSubKeys()) {
         Waypoint waypoint = PersistenceLoader.load(Waypoint.class, root);
         if (waypoint != null) {
            this.waypoints.add(waypoint);
         }
      }
   }

   @Override
   public void onRemove() {
      if (this.currentGoal != null) {
         this.npc.getDefaultGoalController().removeGoal(this.currentGoal);
         this.currentGoal = null;
      }
   }

   @Override
   public void onSpawn(NPC npc) {
      this.npc = npc;
      if (this.currentGoal == null) {
         this.currentGoal = new LinearWaypointProvider.LinearWaypointGoal();
         npc.getDefaultGoalController().addGoal(this.currentGoal, 1);
      }
   }

   @Override
   public void save(DataKey key) {
      key.removeKey("points");
      DataKey root = key.getRelative("points");

      for (int i = 0; i < this.waypoints.size(); i++) {
         PersistenceLoader.save(this.waypoints.get(i), root.getRelative(i));
      }
   }

   @Override
   public void setPaused(boolean paused) {
      if (this.currentGoal != null) {
         this.currentGoal.setPaused(paused);
      }
   }

   @Override
   public Iterable<Waypoint> waypoints() {
      return this.waypoints;
   }

   private final class LinearWaypointEditor extends WaypointEditor {
      Conversation conversation;
      boolean editing = true;
      EntityMarkers<Waypoint> markers;
      private final Player player;
      private Waypoint selectedWaypoint;
      private boolean showingMarkers = true;

      private LinearWaypointEditor(Player player) {
         this.player = player;
         this.markers = new EntityMarkers<>();
      }

      @Override
      public void begin() {
         Messaging.sendTr(this.player, "citizens.editors.waypoints.linear.begin");
         if (this.showingMarkers) {
            this.createWaypointMarkers();
         }
      }

      private void clearWaypoints() {
         LinearWaypointProvider.this.waypoints.clear();
         this.onWaypointsModified();
         this.markers.destroyMarkers();
         Messaging.sendTr(this.player, "citizens.editors.waypoints.linear.waypoints-cleared");
      }

      private void createWaypointMarkers() {
         for (int i = 0; i < LinearWaypointProvider.this.waypoints.size(); i++) {
            this.markers
               .createMarker(
                  LinearWaypointProvider.this.waypoints.get(i), LinearWaypointProvider.this.waypoints.get(i).getLocation().clone().add(0.0, 1.0, 0.0)
               );
         }
      }

      @Override
      public void end() {
         if (this.editing) {
            this.editing = false;
            if (this.conversation != null) {
               this.conversation.abandon();
            }

            Messaging.sendTr(this.player, "citizens.editors.waypoints.linear.end");
            this.markers.destroyMarkers();
         }
      }

      private String formatLoc(Location location) {
         return String.format("[[%d]], [[%d]], [[%d]]", location.getBlockX(), location.getBlockY(), location.getBlockZ());
      }

      @Override
      public Waypoint getCurrentWaypoint() {
         if (LinearWaypointProvider.this.waypoints.size() != 0 && this.editing) {
            return this.selectedWaypoint == null
               ? LinearWaypointProvider.this.waypoints.get(LinearWaypointProvider.this.waypoints.size() - 1)
               : this.selectedWaypoint;
         } else {
            return null;
         }
      }

      private Location getLastWaypoint() {
         return LinearWaypointProvider.this.waypoints.size() <= 1
            ? null
            : LinearWaypointProvider.this.waypoints.get(LinearWaypointProvider.this.waypoints.size() - 1).getLocation();
      }

      @EventHandler
      public void onNPCDespawn(NPCDespawnEvent event) {
         if (event.getNPC().equals(LinearWaypointProvider.this.npc)) {
            Editor.leave(this.player);
         }
      }

      @EventHandler
      public void onNPCRemove(NPCRemoveEvent event) {
         if (event.getNPC().equals(LinearWaypointProvider.this.npc)) {
            Editor.leave(this.player);
         }
      }

      @EventHandler(ignoreCancelled = true)
      public void onPlayerChat(final AsyncPlayerChatEvent event) {
         if (event.getPlayer().equals(this.player)) {
            String message = event.getMessage();
            if (message.equalsIgnoreCase("triggers")) {
               event.setCancelled(true);
               Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                  @Override
                  public void run() {
                     LinearWaypointEditor.this.conversation = TriggerEditPrompt.start(LinearWaypointEditor.this.player, LinearWaypointEditor.this);
                     LinearWaypointEditor.this.conversation.addConversationAbandonedListener(new ConversationAbandonedListener() {
                        public void conversationAbandoned(ConversationAbandonedEvent event) {
                           LinearWaypointEditor.this.conversation = null;
                        }
                     });
                  }
               });
            } else if (message.equalsIgnoreCase("clear")) {
               event.setCancelled(true);
               Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                  @Override
                  public void run() {
                     LinearWaypointEditor.this.clearWaypoints();
                  }
               });
            } else if (message.equalsIgnoreCase("toggle path") || message.equalsIgnoreCase("markers")) {
               event.setCancelled(true);
               Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                  @Override
                  public void run() {
                     LinearWaypointEditor.this.togglePath();
                  }
               });
            } else if (message.equalsIgnoreCase("cycle")) {
               event.setCancelled(true);
               Bukkit.getScheduler()
                  .scheduleSyncDelayedTask(
                     CitizensAPI.getPlugin(),
                     new Runnable() {
                        @Override
                        public void run() {
                           LinearWaypointProvider.this.cycle = !LinearWaypointProvider.this.cycle;
                           Messaging.sendTr(
                              event.getPlayer(),
                              LinearWaypointProvider.this.cycle
                                 ? "citizens.editors.waypoints.linear.cycle-set"
                                 : "citizens.editors.waypoints.linear.cycle-unset"
                           );
                        }
                     }
                  );
            }
         }
      }

      @EventHandler(ignoreCancelled = true)
      public void onPlayerInteract(PlayerInteractEvent event) {
         if (event.getPlayer().equals(this.player)
            && event.getAction() != Action.PHYSICAL
            && LinearWaypointProvider.this.npc.isSpawned()
            && event.getPlayer().getWorld() == LinearWaypointProvider.this.npc.getEntity().getWorld()
            && !Util.isOffHand(event)) {
            if (event.getAction() != Action.LEFT_CLICK_BLOCK && event.getAction() != Action.LEFT_CLICK_AIR) {
               if (LinearWaypointProvider.this.waypoints.size() > 0 && !event.getPlayer().isSneaking()) {
                  event.setCancelled(true);
                  Waypoint waypoint = this.removeWaypoint(LinearWaypointProvider.this.waypoints.size() - 1);
                  if (waypoint.equals(this.selectedWaypoint)) {
                     this.selectedWaypoint = null;
                  }

                  Messaging.sendTr(this.player, "citizens.editors.waypoints.linear.removed-waypoint", LinearWaypointProvider.this.waypoints.size());
               }
            } else {
               if (event.getClickedBlock() == null) {
                  return;
               }

               event.setCancelled(true);
               Location at = event.getClickedBlock().getLocation();
               Location prev = this.getLastWaypoint();
               if (prev != null && prev.getWorld() == at.getWorld()) {
                  double distance = at.distance(prev);
                  double maxDistance = LinearWaypointProvider.this.npc.getNavigator().getDefaultParameters().range();
                  if (distance > maxDistance) {
                     Messaging.sendErrorTr(this.player, "citizens.editors.waypoints.linear.range-exceeded", distance, maxDistance, ChatColor.RED);
                     return;
                  }
               }

               Waypoint element = new Waypoint(at);
               LinearWaypointProvider.this.waypoints.add(element);
               if (this.showingMarkers) {
                  this.markers.createMarker(element, element.getLocation().clone().add(0.0, 1.0, 0.0));
               }

               Messaging.sendTr(
                  this.player, "citizens.editors.waypoints.linear.added-waypoint", this.formatLoc(at), LinearWaypointProvider.this.waypoints.size()
               );
            }

            this.onWaypointsModified();
         }
      }

      @EventHandler(ignoreCancelled = true)
      public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
         if (this.player.equals(event.getPlayer()) && this.showingMarkers && !Util.isOffHand(event)) {
            int slot = -1;
            double minDistance = Double.MAX_VALUE;

            for (int i = 0; i < LinearWaypointProvider.this.waypoints.size(); i++) {
               Waypoint waypoint = LinearWaypointProvider.this.waypoints.get(i);
               double distance = waypoint.getLocation().distanceSquared(event.getRightClicked().getLocation().add(0.0, -1.0, 0.0));
               if (minDistance > distance) {
                  minDistance = distance;
                  slot = i;
               }
            }

            if (slot != -1) {
               if (this.selectedWaypoint != null && LinearWaypointProvider.this.waypoints.get(slot) == this.selectedWaypoint) {
                  this.removeWaypoint(slot);
                  Messaging.sendTr(this.player, "citizens.editors.waypoints.linear.removed-waypoint", LinearWaypointProvider.this.waypoints.size());
               } else {
                  this.selectedWaypoint = LinearWaypointProvider.this.waypoints.get(slot);
                  Messaging.sendTr(this.player, "citizens.editors.waypoints.linear.selected-waypoint", this.formatLoc(this.selectedWaypoint.getLocation()));
               }
            }
         }
      }

      private void onWaypointsModified() {
         if (LinearWaypointProvider.this.currentGoal != null) {
            LinearWaypointProvider.this.currentGoal.onProviderChanged();
         }

         if (this.conversation != null && this.getCurrentWaypoint() != null) {
            this.getCurrentWaypoint().describeTriggers(this.player);
         }
      }

      private Waypoint removeWaypoint(int idx) {
         Waypoint waypoint = LinearWaypointProvider.this.waypoints.remove(idx);
         if (this.showingMarkers) {
            this.markers.removeMarker(waypoint);
         }

         if (waypoint == this.selectedWaypoint) {
            this.selectedWaypoint = null;
         }

         return waypoint;
      }

      private void togglePath() {
         this.showingMarkers = !this.showingMarkers;
         if (this.showingMarkers) {
            this.createWaypointMarkers();
            Messaging.sendTr(this.player, "citizens.editors.waypoints.linear.showing-markers");
         } else {
            this.markers.destroyMarkers();
            Messaging.sendTr(this.player, "citizens.editors.waypoints.linear.not-showing-markers");
         }
      }
   }

   private class LinearWaypointGoal implements Goal {
      private boolean ascending = true;
      private final Location cachedLocation = new Location(null, 0.0, 0.0, 0.0);
      private Waypoint currentDestination;
      private Iterator<Waypoint> itr;
      private boolean paused;
      private GoalSelector selector;

      private LinearWaypointGoal() {
      }

      private void ensureItr() {
         if (this.itr == null) {
            this.itr = this.getUnsafeIterator();
         } else if (!this.itr.hasNext()) {
            this.itr = this.getNewIterator();
         }
      }

      private Navigator getNavigator() {
         return LinearWaypointProvider.this.npc.getNavigator();
      }

      private Iterator<Waypoint> getNewIterator() {
         LinearWaypointsCompleteEvent event = new LinearWaypointsCompleteEvent(LinearWaypointProvider.this, this.getUnsafeIterator());
         Bukkit.getPluginManager().callEvent(event);
         return event.getNextWaypoints();
      }

      private Iterator<Waypoint> getUnsafeIterator() {
         if (LinearWaypointProvider.this.cycle && this.ascending) {
            this.ascending = false;
            return new Iterator<Waypoint>() {
               int idx = LinearWaypointProvider.this.waypoints.size() - 1;

               @Override
               public boolean hasNext() {
                  return this.idx >= 0 && this.idx < LinearWaypointProvider.this.waypoints.size();
               }

               public Waypoint next() {
                  return LinearWaypointProvider.this.waypoints.get(this.idx--);
               }

               @Override
               public void remove() {
                  LinearWaypointProvider.this.waypoints.remove(Math.max(0, this.idx - 1));
               }
            };
         } else {
            this.ascending = true;
            return new Iterator<Waypoint>() {
               int idx = 0;

               @Override
               public boolean hasNext() {
                  return this.idx < LinearWaypointProvider.this.waypoints.size();
               }

               public Waypoint next() {
                  return LinearWaypointProvider.this.waypoints.get(this.idx++);
               }

               @Override
               public void remove() {
                  LinearWaypointProvider.this.waypoints.remove(Math.max(0, this.idx - 1));
               }
            };
         }
      }

      public boolean isPaused() {
         return this.paused;
      }

      public void onProviderChanged() {
         this.itr = this.getUnsafeIterator();
         if (this.currentDestination != null) {
            if (this.selector != null) {
               this.selector.finish();
            }

            if (LinearWaypointProvider.this.npc != null && LinearWaypointProvider.this.npc.getNavigator().isNavigating()) {
               LinearWaypointProvider.this.npc.getNavigator().cancelNavigation();
            }
         }
      }

      @Override
      public void reset() {
         this.currentDestination = null;
         this.selector = null;
      }

      @Override
      public void run(GoalSelector selector) {
         if (!this.getNavigator().isNavigating()) {
            selector.finish();
         }
      }

      public void setPaused(boolean pause) {
         this.paused = pause;
         if (pause && this.currentDestination != null) {
            this.selector.finish();
            if (LinearWaypointProvider.this.npc != null && LinearWaypointProvider.this.npc.getNavigator().isNavigating()) {
               LinearWaypointProvider.this.npc.getNavigator().cancelNavigation();
            }
         }
      }

      @Override
      public boolean shouldExecute(final GoalSelector selector) {
         if (!this.paused && this.currentDestination == null && LinearWaypointProvider.this.npc.isSpawned() && !this.getNavigator().isNavigating()) {
            this.ensureItr();
            boolean shouldExecute = this.itr.hasNext();
            if (!shouldExecute) {
               return false;
            } else {
               this.selector = selector;
               Waypoint next = this.itr.next();
               final Location npcLoc = LinearWaypointProvider.this.npc.getEntity().getLocation(this.cachedLocation);
               if (npcLoc.getWorld() == next.getLocation().getWorld()
                  && !(npcLoc.distanceSquared(next.getLocation()) < LinearWaypointProvider.this.npc.getNavigator().getLocalParameters().distanceMargin())) {
                  this.currentDestination = next;
                  if (LinearWaypointProvider.this.cachePaths) {
                     LinearWaypointProvider.SourceDestinationPair key = new LinearWaypointProvider.SourceDestinationPair(npcLoc, this.currentDestination);
                     Iterable<Vector> cached = LinearWaypointProvider.this.cachedPaths.get(key);
                     if (cached != null) {
                        if (Iterables.size(cached) != 0 && key.verify(npcLoc.getWorld(), cached)) {
                           this.getNavigator().setTarget(cached);
                        } else {
                           LinearWaypointProvider.this.cachedPaths.remove(key);
                        }
                     }
                  }

                  if (!this.getNavigator().isNavigating()) {
                     this.getNavigator().setTarget(this.currentDestination.getLocation());
                  }

                  this.getNavigator()
                     .getLocalParameters()
                     .addSingleUseCallback(
                        new NavigatorCallback() {
                           @Override
                           public void onCompletion(@Nullable CancelReason cancelReason) {
                              if (LinearWaypointProvider.this.npc.isSpawned()
                                 && LinearWaypointGoal.this.currentDestination != null
                                 && Util.locationWithinRange(
                                    LinearWaypointProvider.this.npc.getStoredLocation(),
                                    LinearWaypointGoal.this.currentDestination.getLocation(),
                                    Settings.Setting.DEFAULT_DISTANCE_MARGIN.asDouble() + 1.0
                                 )) {
                                 LinearWaypointGoal.this.currentDestination.onReach(LinearWaypointProvider.this.npc);
                                 if (LinearWaypointProvider.this.cachePaths && cancelReason == null) {
                                    Iterable<Vector> path = LinearWaypointGoal.this.getNavigator().getPathStrategy().getPath();
                                    if (Iterables.size(path) > 0) {
                                       LinearWaypointProvider.this.cachedPaths
                                          .put(new LinearWaypointProvider.SourceDestinationPair(npcLoc, LinearWaypointGoal.this.currentDestination), path);
                                    }
                                 }
                              }

                              selector.finish();
                           }
                        }
                     );
                  return true;
               } else {
                  return false;
               }
            }
         } else {
            return false;
         }
      }
   }

   private static class SourceDestinationPair {
      private final Vector from;
      private final Vector to;

      public SourceDestinationPair(Location npcLoc, Waypoint to) {
         this(new Vector(npcLoc.getBlockX(), npcLoc.getBlockY(), npcLoc.getBlockZ()), to.getLocation().toVector());
      }

      public SourceDestinationPair(Vector from, Vector to) {
         this.from = from;
         this.to = to;
      }

      @Override
      public boolean equals(Object obj) {
         if (this == obj) {
            return true;
         } else if (obj != null && this.getClass() == obj.getClass()) {
            LinearWaypointProvider.SourceDestinationPair other = (LinearWaypointProvider.SourceDestinationPair)obj;
            if (this.from == null) {
               if (other.from != null) {
                  return false;
               }
            } else if (!this.from.equals(other.from)) {
               return false;
            }

            if (this.to == null) {
               if (other.to != null) {
                  return false;
               }
            } else if (!this.to.equals(other.to)) {
               return false;
            }

            return true;
         } else {
            return false;
         }
      }

      @Override
      public int hashCode() {
         int prime = 31;
         int result = 31 + (this.from == null ? 0 : this.from.hashCode());
         return 31 * result + (this.to == null ? 0 : this.to.hashCode());
      }

      public boolean verify(World world, Iterable<Vector> cached) {
         for (Vector vector : cached) {
            if (!MinecraftBlockExaminer.validPosition(world.getBlockAt(vector.getBlockX(), vector.getBlockY(), vector.getBlockZ()))) {
               return false;
            }
         }

         return true;
      }
   }
}
