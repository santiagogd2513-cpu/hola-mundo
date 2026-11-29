package com.example.beautifuldecor.entity;

public final class RcCarPhysics {
   public static final float TOP_SPEED = 0.45F;
   public static final float REVERSE_SPEED = 0.2F;
   public static final float ACCELERATION = 0.04F;
   public static final float MAX_TURN = 6.0F;
   public static final float LATERAL_GRIP = 0.05F;
   public static final float COAST_DRAG = 0.95F;

   private RcCarPhysics() {
   }

   public static float speedAfter(float v, boolean grounded, boolean forward, boolean back, boolean brake) {
      if (grounded) {
         if (forward) {
            if (v < -0.02F) {
               v += 0.08F;
            } else {
               v += 0.04F * (1.0F - v / 0.46349996F);
            }
         }

         if (back) {
            if (v > 0.03F) {
               v -= 0.06F + 0.05F * v;
            } else {
               v = Math.max(v - 0.025F, -0.2F);
            }
         }

         if (!forward && !back) {
            v *= 0.95F;
            if (Math.abs(v) < 0.005F) {
               v = 0.0F;
            }
         }

         if (brake) {
            v *= 0.85F;
         }
      } else {
         v *= 0.999F;
      }

      return Math.max(-0.2F, Math.min(0.45F, v));
   }

   public static float turnAfter(float v, float steerInput, boolean brake) {
      float absV = Math.abs(v);
      if (steerInput != 0.0F && !(absV <= 0.01F)) {
         float byGrip = (float)Math.toDegrees(0.05F / Math.max(absV, 0.03F));
         float turn = Math.min(6.0F, byGrip) * Math.min(1.0F, absV / 0.12F);
         if (brake) {
            turn *= 1.4F;
         }

         return turn * steerInput * (v < 0.0F ? -1.0F : 1.0F);
      } else {
         return 0.0F;
      }
   }
}
