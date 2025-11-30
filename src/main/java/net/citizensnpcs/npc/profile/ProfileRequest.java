package net.citizensnpcs.npc.profile;

import com.google.common.base.Preconditions;
import com.mojang.authlib.GameProfile;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.annotation.Nullable;
import net.citizensnpcs.api.CitizensAPI;
import org.bukkit.Bukkit;

public class ProfileRequest {
   private Deque<ProfileFetchHandler> handlers;
   private final String playerName;
   private GameProfile profile;
   private volatile ProfileFetchResult result = ProfileFetchResult.PENDING;

   public ProfileRequest(String playerName, ProfileFetchHandler handler) {
      Preconditions.checkNotNull(playerName);
      this.playerName = playerName;
      if (handler != null) {
         this.addHandler(handler);
      }
   }

   public void addHandler(ProfileFetchHandler handler) {
      Preconditions.checkNotNull(handler);
      if (this.result != ProfileFetchResult.PENDING) {
         handler.onResult(this);
      } else {
         if (this.handlers == null) {
            this.handlers = new ArrayDeque<>();
         }

         this.handlers.addLast(handler);
      }
   }

   public String getPlayerName() {
      return this.playerName;
   }

   @Nullable
   public GameProfile getProfile() {
      return this.profile;
   }

   public ProfileFetchResult getResult() {
      return this.result;
   }

   void setResult(@Nullable final GameProfile profile, final ProfileFetchResult result) {
      if (CitizensAPI.hasImplementation()) {
         Bukkit.getScheduler().scheduleSyncDelayedTask(CitizensAPI.getPlugin(), new Runnable() {
            @Override
            public void run() {
               ProfileRequest.this.profile = profile;
               ProfileRequest.this.result = result;
               if (ProfileRequest.this.handlers != null) {
                  while (!ProfileRequest.this.handlers.isEmpty()) {
                     ProfileRequest.this.handlers.removeFirst().onResult(ProfileRequest.this);
                  }

                  ProfileRequest.this.handlers = null;
               }
            }
         });
      }
   }
}
