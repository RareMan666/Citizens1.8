package net.citizensnpcs.api;

import org.bukkit.inventory.meta.SkullMeta;

public interface SkullMetaProvider {
   String getTexture(SkullMeta var1);

   void setTexture(String var1, SkullMeta var2);
}
