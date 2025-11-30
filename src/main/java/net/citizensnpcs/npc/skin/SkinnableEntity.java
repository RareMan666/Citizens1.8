package net.citizensnpcs.npc.skin;

import com.mojang.authlib.GameProfile;
import net.citizensnpcs.npc.ai.NPCHolder;
import org.bukkit.entity.Player;

public interface SkinnableEntity extends NPCHolder {
   Player getBukkitEntity();

   GameProfile getProfile();

   String getSkinName();

   SkinPacketTracker getSkinTracker();

   void setSkinFlags(byte var1);

   @Deprecated
   void setSkinName(String var1);

   @Deprecated
   void setSkinName(String var1, boolean var2);

   @Deprecated
   void setSkinPersistent(String var1, String var2, String var3);
}
