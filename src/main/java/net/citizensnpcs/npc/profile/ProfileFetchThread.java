package net.citizensnpcs.npc.profile;

import com.google.common.base.Preconditions;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.citizensnpcs.api.CitizensAPI;
import org.bukkit.Bukkit;

class ProfileFetchThread implements Runnable {
   private final ProfileFetcher profileFetcher = new ProfileFetcher();
   private final Deque<ProfileRequest> queue = new ArrayDeque<>();
   private final Map<String, ProfileRequest> requested = new HashMap<>(35);
   private final Object sync = new Object();

   void fetch(String name, @Nullable ProfileFetchHandler handler) {
      Preconditions.checkNotNull(name);
      name = name.toLowerCase();
      ProfileRequest request;
      synchronized (this.sync) {
         request = this.requested.get(name);
         if (request == null) {
            request = new ProfileRequest(name, handler);
            this.queue.add(request);
            this.requested.put(name, request);
            return;
         }

         if (request.getResult() == ProfileFetchResult.TOO_MANY_REQUESTS) {
            this.queue.add(request);
         }
      }

      if (handler != null) {
         if (request.getResult() != ProfileFetchResult.PENDING && request.getResult() != ProfileFetchResult.TOO_MANY_REQUESTS) {
            sendResult(handler, request);
         } else {
            addHandler(request, handler);
         }
      }
   }

   public void fetchForced(String name, ProfileFetchHandler handler) {
      Preconditions.checkNotNull(name);
      name = name.toLowerCase();
      ProfileRequest request;
      synchronized (this.sync) {
         request = this.requested.get(name);
         if (request != null) {
            if (request.getResult() == ProfileFetchResult.TOO_MANY_REQUESTS) {
               this.queue.add(request);
            } else {
               this.requested.remove(name);
               this.queue.remove(request);
               request = null;
            }
         }

         if (request == null) {
            request = new ProfileRequest(name, handler);
            this.queue.add(request);
            this.requested.put(name, request);
            return;
         }
      }

      if (handler != null) {
         if (request.getResult() != ProfileFetchResult.PENDING && request.getResult() != ProfileFetchResult.TOO_MANY_REQUESTS) {
            sendResult(handler, request);
         } else {
            addHandler(request, handler);
         }
      }
   }

   @Override
   public void run() {
      List<ProfileRequest> requests;
      synchronized (this.sync) {
         if (this.queue.isEmpty()) {
            return;
         }

         requests = new ArrayList<>(this.queue);
         this.queue.clear();
      }

      this.profileFetcher.fetchRequests(requests);
   }

   private static void addHandler(final ProfileRequest request, final ProfileFetchHandler handler) {
      Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
         @Override
         public void run() {
            request.addHandler(handler);
         }
      }, 1L);
   }

   private static void sendResult(final ProfileFetchHandler handler, final ProfileRequest request) {
      Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
         @Override
         public void run() {
            handler.onResult(request);
         }
      }, 1L);
   }
}
