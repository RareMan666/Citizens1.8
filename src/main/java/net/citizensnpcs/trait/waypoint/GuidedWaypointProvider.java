package net.citizensnpcs.trait.waypoint;

import ch.ethz.globis.phtree.PhDistanceL;
import ch.ethz.globis.phtree.PhFilterDistance;
import ch.ethz.globis.phtree.PhTree;
import com.google.common.base.Function;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.Goal;
import net.citizensnpcs.api.ai.GoalSelector;
import net.citizensnpcs.api.ai.event.CancelReason;
import net.citizensnpcs.api.ai.event.NavigatorCallback;
import net.citizensnpcs.api.astar.AStarGoal;
import net.citizensnpcs.api.astar.AStarMachine;
import net.citizensnpcs.api.astar.AStarNode;
import net.citizensnpcs.api.astar.Agent;
import net.citizensnpcs.api.astar.Plan;
import net.citizensnpcs.api.command.CommandContext;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.persistence.PersistenceLoader;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

public class GuidedWaypointProvider implements WaypointProvider.EnumerableWaypointProvider {
   private final List<Waypoint> available = Lists.newArrayList();
   private GuidedWaypointProvider.GuidedAIGoal currentGoal;
   private final List<Waypoint> helpers = Lists.newArrayList();
   private NPC npc;
   private boolean paused;
   private PhTree<Waypoint> tree = PhTree.create(3);
   private static final AStarMachine<GuidedWaypointProvider.GuidedNode, GuidedWaypointProvider.GuidedPlan> ASTAR = AStarMachine.createWithDefaultStorage();

   public void addHelperWaypoint(Waypoint helper) {
      this.helpers.add(helper);
      this.rebuildTree();
   }

   public void addHelperWaypoints(Collection<Waypoint> helper) {
      this.helpers.addAll(helper);
      this.rebuildTree();
   }

   public void addWaypoint(Waypoint waypoint) {
      this.available.add(waypoint);
      this.rebuildTree();
   }

   public void addWaypoints(Collection<Waypoint> waypoint) {
      this.available.addAll(waypoint);
      this.rebuildTree();
   }

   @Override
   public WaypointEditor createEditor(CommandSender sender, CommandContext args) {
      if (!(sender instanceof Player)) {
         Messaging.sendErrorTr(sender, "citizens.commands.requirements.must-be-ingame");
         return null;
      } else {
         final Player player = (Player)sender;
         return new WaypointEditor() {
            private final EntityMarkers<Waypoint> markers = new EntityMarkers<>(EntityType.ITEM_FRAME);
            private boolean showPath;

            @Override
            public void begin() {
               if (this.showPath) {
                  this.createWaypointMarkers();
               }

               Messaging.sendTr(player, "citizens.editors.waypoints.guided.begin");
            }

            private void createWaypointMarkers() {
               for (Waypoint waypoint : GuidedWaypointProvider.this.waypoints()) {
                  this.createWaypointMarkerWithData(waypoint);
               }
            }

            private void createWaypointMarkerWithData(Waypoint element) {
               Entity entity = this.markers.createMarker(element, element.getLocation().clone().add(0.0, 1.0, 0.0));
               if (entity != null) {
                  entity.setMetadata("citizens.waypointhashcode", new FixedMetadataValue(CitizensAPI.getPlugin(), element.hashCode()));
               }
            }

            @Override
            public void end() {
               Messaging.sendTr(player, "citizens.editors.waypoints.guided.end");
               this.markers.destroyMarkers();
            }

            @EventHandler(ignoreCancelled = true)
            public void onPlayerChat(AsyncPlayerChatEvent event) {
               if (event.getMessage().equalsIgnoreCase("toggle path")) {
                  Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                     @Override
                     public void run() {
                        togglePath();
                     }
                  });
               } else if (event.getMessage().equalsIgnoreCase("clear")) {
                  Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
                     @Override
                     public void run() {
                        GuidedWaypointProvider.this.available.clear();
                        GuidedWaypointProvider.this.helpers.clear();
                        if (showPath) {
                           markers.destroyMarkers();
                        }
                     }
                  });
               }
            }

            @EventHandler(ignoreCancelled = true)
            public void onPlayerInteract(PlayerInteractEvent event) {
               if (event.getPlayer().equals(player)
                  && event.getAction() != Action.PHYSICAL
                  && event.getAction() != Action.RIGHT_CLICK_AIR
                  && event.getAction() != Action.RIGHT_CLICK_BLOCK
                  && event.getClickedBlock() != null
                  && !Util.isOffHand(event)) {
                  if (event.getPlayer().getWorld() == GuidedWaypointProvider.this.npc.getEntity().getWorld()) {
                     event.setCancelled(true);
                     Location at = event.getClickedBlock().getLocation();

                     for (Waypoint waypoint : GuidedWaypointProvider.this.waypoints()) {
                        if (waypoint.getLocation().equals(at)) {
                           Messaging.sendTr(player, "citizens.editors.waypoints.guided.already-taken");
                           return;
                        }
                     }

                     Waypoint element = new Waypoint(at);
                     if (player.isSneaking()) {
                        GuidedWaypointProvider.this.available.add(element);
                        Messaging.sendTr(player, "citizens.editors.waypoints.guided.added-available");
                     } else {
                        GuidedWaypointProvider.this.helpers.add(element);
                        Messaging.sendTr(player, "citizens.editors.waypoints.guided.added-guide");
                     }

                     if (this.showPath) {
                        this.createWaypointMarkerWithData(element);
                     }

                     GuidedWaypointProvider.this.rebuildTree();
                  }
               }
            }

            @EventHandler(ignoreCancelled = true)
            public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
               if (event.getRightClicked().hasMetadata("citizens.waypointhashcode") && !Util.isOffHand(event)) {
                  int hashcode = ((MetadataValue)event.getRightClicked().getMetadata("citizens.waypointhashcode").get(0)).asInt();
                  Iterator<Waypoint> itr = Iterables.concat(GuidedWaypointProvider.this.available, GuidedWaypointProvider.this.helpers).iterator();

                  while (itr.hasNext()) {
                     Waypoint next = itr.next();
                     if (next.hashCode() == hashcode) {
                        this.markers.removeMarker(next);
                        itr.remove();
                        break;
                     }
                  }
               }
            }

            private void togglePath() {
               this.showPath = !this.showPath;
               if (this.showPath) {
                  this.createWaypointMarkers();
                  Messaging.sendTr(player, "citizens.editors.waypoints.linear.showing-markers");
               } else {
                  this.markers.destroyMarkers();
                  Messaging.sendTr(player, "citizens.editors.waypoints.linear.not-showing-markers");
               }
            }
         };
      }
   }

   @Override
   public boolean isPaused() {
      return this.paused;
   }

   @Override
   public void load(DataKey key) {
      for (DataKey root : key.getRelative("availablewaypoints").getIntegerSubKeys()) {
         Waypoint waypoint = PersistenceLoader.load(Waypoint.class, root);
         if (waypoint != null) {
            this.available.add(waypoint);
         }
      }

      for (DataKey rootx : key.getRelative("helperwaypoints").getIntegerSubKeys()) {
         Waypoint waypoint = PersistenceLoader.load(Waypoint.class, rootx);
         if (waypoint != null) {
            this.helpers.add(waypoint);
         }
      }

      this.rebuildTree();
   }

   @Override
   public void onRemove() {
      this.npc.getDefaultGoalController().removeGoal(this.currentGoal);
   }

   @Override
   public void onSpawn(NPC npc) {
      this.npc = npc;
      if (this.currentGoal == null) {
         this.currentGoal = new GuidedWaypointProvider.GuidedAIGoal();
         npc.getDefaultGoalController().addGoal(this.currentGoal, 1);
      }
   }

   private void rebuildTree() {
      this.tree = PhTree.create(3);

      for (Waypoint waypoint : this.waypoints()) {
         this.tree.put(new long[]{waypoint.getLocation().getBlockX(), waypoint.getLocation().getBlockY(), waypoint.getLocation().getBlockZ()}, waypoint);
      }
   }

   @Override
   public void save(DataKey key) {
      key.removeKey("availablewaypoints");
      DataKey root = key.getRelative("availablewaypoints");

      for (int i = 0; i < this.available.size(); i++) {
         PersistenceLoader.save(this.available.get(i), root.getRelative(i));
      }

      key.removeKey("helperwaypoints");
      root = key.getRelative("helperwaypoints");

      for (int i = 0; i < this.helpers.size(); i++) {
         PersistenceLoader.save(this.helpers.get(i), root.getRelative(i));
      }
   }

   @Override
   public void setPaused(boolean paused) {
      this.paused = paused;
   }

   @Override
   public Iterable<Waypoint> waypoints() {
      return Iterables.concat(this.available, this.helpers);
   }

   private class GuidedAIGoal implements Goal {
      private GuidedWaypointProvider.GuidedPlan plan;

      private GuidedAIGoal() {
      }

      @Override
      public void reset() {
         this.plan = null;
      }

      @Override
      public void run(GoalSelector selector) {
         if (this.plan.isComplete()) {
            selector.finish();
         } else if (!GuidedWaypointProvider.this.npc.getNavigator().isNavigating()) {
            Waypoint current = this.plan.getCurrentWaypoint();
            GuidedWaypointProvider.this.npc.getNavigator().setTarget(current.getLocation());
            GuidedWaypointProvider.this.npc.getNavigator().getLocalParameters().addSingleUseCallback(new NavigatorCallback() {
               @Override
               public void onCompletion(CancelReason cancelReason) {
                  if (GuidedAIGoal.this.plan != null) {
                     GuidedAIGoal.this.plan.update(GuidedWaypointProvider.this.npc);
                  }
               }
            });
         }
      }

      @Override
      public boolean shouldExecute(GoalSelector selector) {
         if (!GuidedWaypointProvider.this.paused
            && GuidedWaypointProvider.this.available.size() != 0
            && GuidedWaypointProvider.this.npc.isSpawned()
            && !GuidedWaypointProvider.this.npc.getNavigator().isNavigating()) {
            Waypoint target = GuidedWaypointProvider.this.available.get(Util.getFastRandom().nextInt(GuidedWaypointProvider.this.available.size()));
            this.plan = GuidedWaypointProvider.ASTAR
               .runFully(
                  new GuidedWaypointProvider.GuidedGoal(target),
                  GuidedWaypointProvider.this.new GuidedNode(null, new Waypoint(GuidedWaypointProvider.this.npc.getStoredLocation()))
               );
            return this.plan != null;
         } else {
            return false;
         }
      }
   }

   private static class GuidedGoal implements AStarGoal<GuidedWaypointProvider.GuidedNode> {
      private final Waypoint dest;

      public GuidedGoal(Waypoint dest) {
         this.dest = dest;
      }

      public float g(GuidedWaypointProvider.GuidedNode from, GuidedWaypointProvider.GuidedNode to) {
         return (float)from.distance(to.waypoint);
      }

      public float getInitialCost(GuidedWaypointProvider.GuidedNode node) {
         return this.h(node);
      }

      public float h(GuidedWaypointProvider.GuidedNode from) {
         return (float)from.distance(this.dest);
      }

      public boolean isFinished(GuidedWaypointProvider.GuidedNode node) {
         return node.waypoint.equals(this.dest);
      }
   }

   private class GuidedNode extends AStarNode {
      private final Waypoint waypoint;

      public GuidedNode(GuidedWaypointProvider.GuidedNode parent, Waypoint waypoint) {
         super(parent);
         this.waypoint = waypoint;
      }

      @Override
      public Plan buildPlan() {
         return new GuidedWaypointProvider.GuidedPlan(this.getParents());
      }

      public double distance(Waypoint dest) {
         return this.waypoint.distance(dest);
      }

      @Override
      public boolean equals(Object obj) {
         if (this == obj) {
            return true;
         } else if (obj != null && this.getClass() == obj.getClass()) {
            GuidedWaypointProvider.GuidedNode other = (GuidedWaypointProvider.GuidedNode)obj;
            if (this.waypoint == null) {
               if (other.waypoint != null) {
                  return false;
               }
            } else if (!this.waypoint.equals(other.waypoint)) {
               return false;
            }

            return true;
         } else {
            return false;
         }
      }

      @Override
      public Iterable<AStarNode> getNeighbours() {
         PhFilterDistance filter = new PhFilterDistance();
         filter.set(
            new long[]{this.waypoint.getLocation().getBlockX(), this.waypoint.getLocation().getBlockY(), this.waypoint.getLocation().getBlockZ()},
            PhDistanceL.THIS,
            10.0
         );
         PhTree.PhKnnQuery<Waypoint> res = GuidedWaypointProvider.this.tree
            .nearestNeighbour(
               100,
               PhDistanceL.THIS,
               filter,
               this.waypoint.getLocation().getBlockX(),
               this.waypoint.getLocation().getBlockY(),
               this.waypoint.getLocation().getBlockZ()
            );
         final List<AStarNode> resList = Lists.newArrayList();
         res.forEachRemaining(new Consumer<Waypoint>() {
            public void accept(Waypoint t) {
               resList.add(GuidedWaypointProvider.this.new GuidedNode(null, t));
            }
         });
         return resList;
      }

      @Override
      public int hashCode() {
         return 31 + (this.waypoint == null ? 0 : this.waypoint.hashCode());
      }
   }

   private static class GuidedPlan implements Plan {
      private int index = 0;
      private final Waypoint[] path;

      public GuidedPlan(Iterable<GuidedWaypointProvider.GuidedNode> path) {
         this.path = (Waypoint[])Iterables.toArray(Iterables.transform(path, new Function<GuidedWaypointProvider.GuidedNode, Waypoint>() {
            public Waypoint apply(GuidedWaypointProvider.GuidedNode to) {
               return to.waypoint;
            }
         }), Waypoint.class);
      }

      public Waypoint getCurrentWaypoint() {
         return this.path[this.index];
      }

      @Override
      public boolean isComplete() {
         return this.index >= this.path.length;
      }

      @Override
      public void update(Agent agent) {
         this.index++;
      }
   }
}
