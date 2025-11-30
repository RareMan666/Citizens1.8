package net.citizensnpcs.npc.profile;

import com.google.common.base.Preconditions;
import com.google.common.base.Throwables;
import com.mojang.authlib.Agent;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.GameProfileRepository;
import com.mojang.authlib.ProfileLookupCallback;
import java.util.Collection;
import javax.annotation.Nullable;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.util.Messaging;
import net.citizensnpcs.util.NMS;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

public class ProfileFetcher {
   private static ProfileFetchThread PROFILE_THREAD;
   private static BukkitTask THREAD_TASK;

   ProfileFetcher() {
   }

   void fetchRequests(final Collection<ProfileRequest> requests) {
      Preconditions.checkNotNull(requests);
      GameProfileRepository repo = NMS.getGameProfileRepository();
      String[] playerNames = new String[requests.size()];
      int i = 0;

      for (ProfileRequest request : requests) {
         playerNames[i++] = request.getPlayerName();
      }

      repo.findProfilesByNames(
         playerNames,
         Agent.MINECRAFT,
         new ProfileLookupCallback() {
            public void onProfileLookupFailed(GameProfile profile, Exception e) {
               if (Messaging.isDebugging()) {
                  Messaging.debug("Profile lookup for player '" + profile.getName() + "' failed2: " + ProfileFetcher.getExceptionMsg(e));
                  Messaging.debug(Throwables.getStackTraceAsString(e));
               }

               ProfileRequest request = ProfileFetcher.findRequest(profile.getName(), requests);
               if (request != null) {
                  if (ProfileFetcher.isProfileNotFound(e)) {
                     request.setResult(null, ProfileFetchResult.NOT_FOUND);
                  } else if (ProfileFetcher.isTooManyRequests(e)) {
                     request.setResult(null, ProfileFetchResult.TOO_MANY_REQUESTS);
                  } else {
                     request.setResult(null, ProfileFetchResult.FAILED);
                  }
               }
            }

            public void onProfileLookupSucceeded(GameProfile profile) {
               if (Messaging.isDebugging()) {
                  Messaging.debug("Fetched profile " + profile.getId() + " for player " + profile.getName());
               }

               ProfileRequest request = ProfileFetcher.findRequest(profile.getName(), requests);
               if (request != null) {
                  try {
                     request.setResult(NMS.fillProfileProperties(profile, true), ProfileFetchResult.SUCCESS);
                  } catch (Throwable var4) {
                     if (Messaging.isDebugging()) {
                        Messaging.debug(
                           "Profile lookup for player '"
                              + profile.getName()
                              + "' failed: "
                              + ProfileFetcher.getExceptionMsg(var4)
                              + " "
                              + ProfileFetcher.isTooManyRequests(var4)
                        );
                        Messaging.debug(Throwables.getStackTraceAsString(var4));
                     }

                     if (ProfileFetcher.isTooManyRequests(var4)) {
                        request.setResult(null, ProfileFetchResult.TOO_MANY_REQUESTS);
                     } else {
                        request.setResult(null, ProfileFetchResult.FAILED);
                     }
                  }
               }
            }
         }
      );
   }

   public static void fetch(String name, @Nullable ProfileFetchHandler handler) {
      Preconditions.checkNotNull(name);
      if (PROFILE_THREAD == null) {
         initThread();
      }

      PROFILE_THREAD.fetch(name, handler);
   }

   public static void fetchForced(String name, ProfileFetchHandler handler) {
      Preconditions.checkNotNull(name);
      if (PROFILE_THREAD == null) {
         initThread();
      }

      PROFILE_THREAD.fetchForced(name, handler);
   }

   @Nullable
   private static ProfileRequest findRequest(String name, Collection<ProfileRequest> requests) {
      name = name.toLowerCase();

      for (ProfileRequest request : requests) {
         if (request.getPlayerName().equals(name)) {
            return request;
         }
      }

      return null;
   }

   private static String getExceptionMsg(Throwable e) {
      return Throwables.getRootCause(e).getMessage();
   }

   private static void initThread() {
      if (THREAD_TASK != null) {
         THREAD_TASK.cancel();
      }

      PROFILE_THREAD = new ProfileFetchThread();
      THREAD_TASK = Bukkit.getScheduler().runTaskTimerAsynchronously(CitizensAPI.getPlugin(), PROFILE_THREAD, 21L, 20L);
   }

   private static boolean isProfileNotFound(Exception e) {
      String message = e.getMessage();
      String cause = e.getCause() != null ? e.getCause().getMessage() : null;
      return message != null && message.contains("did not find") || cause != null && cause.contains("did not find");
   }

   private static boolean isTooManyRequests(Throwable e) {
      String message = e.getMessage();
      String cause = e.getCause() != null ? e.getCause().getMessage() : null;
      return message != null && message.contains("too many requests") || cause != null && cause.contains("too many requests");
   }

   public static void reset() {
      initThread();
   }
}
