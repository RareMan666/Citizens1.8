package net.citizensnpcs.trait;

import java.util.UUID;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.TraitName;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.util.NMS;
import org.bukkit.entity.Entity;

@TraitName("mounttrait")
public class MountTrait extends Trait {
   private UUID mountedOn;
   private boolean triggered = false;
   @Persist("mountedon")
   private String uuid;

   public MountTrait() {
      super("mounttrait");
   }

   public void checkMount(Entity e) {
      if (this.mountedOn != null && (e == null || !e.getUniqueId().equals(this.mountedOn))) {
         NPC other = CitizensAPI.getNPCRegistry().getByUniqueId(this.mountedOn);
         if (other != null && other.isSpawned()) {
            NMS.mount(other.getEntity(), this.npc.getEntity());
            this.triggered = true;
         }
      }
   }

   public UUID getMountedOn() {
      return this.mountedOn;
   }

   @Override
   public void onDespawn() {
      Entity e = NMS.getVehicle(this.npc.getEntity());
      if (e != null) {
         this.npc.getEntity().leaveVehicle();
      }
   }

   @Override
   public void onSpawn() {
      this.checkMount(null);
   }

   @Override
   public void run() {
      if (this.npc.isSpawned()) {
         if (!this.triggered && this.uuid != null) {
            try {
               this.mountedOn = UUID.fromString(this.uuid);
            } catch (IllegalArgumentException var2) {
               this.mountedOn = null;
            }

            this.checkMount(null);
         }

         Entity e = NMS.getVehicle(this.npc.getEntity());
         if (e == null && !this.triggered) {
            this.mountedOn = null;
         } else if (e instanceof NPCHolder) {
            this.mountedOn = ((NPCHolder)e).getNPC().getUniqueId();
            this.uuid = this.mountedOn.toString();
         }

         this.checkMount(e);
      }
   }

   public void unmount() {
      if (this.mountedOn != null) {
         Entity e = NMS.getVehicle(this.npc.getEntity());
         if (e != null) {
            this.npc.getEntity().leaveVehicle();
         }

         this.uuid = null;
         this.mountedOn = null;
      }
   }
}
