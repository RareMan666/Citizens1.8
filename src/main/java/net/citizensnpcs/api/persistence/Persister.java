package net.citizensnpcs.api.persistence;

import net.citizensnpcs.api.util.DataKey;

public interface Persister<T> {
   T create(DataKey var1);

   void save(T var1, DataKey var2);
}
