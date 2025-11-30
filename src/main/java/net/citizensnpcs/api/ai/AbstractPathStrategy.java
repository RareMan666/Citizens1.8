package net.citizensnpcs.api.ai;

import net.citizensnpcs.api.ai.event.CancelReason;

public abstract class AbstractPathStrategy implements PathStrategy {
   private CancelReason cancelReason;
   private final TargetType type;

   protected AbstractPathStrategy(TargetType type) {
      this.type = type;
   }

   @Override
   public void clearCancelReason() {
      this.cancelReason = null;
   }

   @Override
   public CancelReason getCancelReason() {
      return this.cancelReason;
   }

   @Override
   public TargetType getTargetType() {
      return this.type;
   }

   protected void setCancelReason(CancelReason reason) {
      this.cancelReason = reason;
   }
}
