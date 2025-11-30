package net.citizensnpcs.api.persistence;

import net.citizensnpcs.api.util.DataKey;

public interface Persistable {
   void load(DataKey var1);

   void save(DataKey var1);
}
