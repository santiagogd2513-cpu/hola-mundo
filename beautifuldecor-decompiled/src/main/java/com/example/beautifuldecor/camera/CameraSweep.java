package com.example.beautifuldecor.camera;

public final class CameraSweep {
   public static final float SWEEP_SPEED = 0.3F;
   public static final float FULL_SPEED = 0.4F;
   public static final float PAUSE_TICKS = 40.0F;
   public static final float MARGIN = 10.0F;
   public static final float WALL_FREE = 50.0F;
   public static final float WALL_BLOCKED = 15.0F;

   private CameraSweep() {
   }

   public static float norm(float deg) {
      float r = deg % 360.0F;
      return r < 0.0F ? r + 360.0F : r;
   }

   public static CameraSweep.Arc ceilingArc(boolean[] blocked, float baseYaw) {
      int free = 0;

      for (int d = 0; d < 4; d++) {
         if (!blocked[d]) {
            free++;
         }
      }

      if (free == 4) {
         return new CameraSweep.Arc(0.0F, 360.0F, true);
      } else if (free == 0) {
         return new CameraSweep.Arc(baseYaw, baseYaw, false);
      } else {
         int baseDir = Math.round(norm(baseYaw) / 90.0F) % 4;
         int bestStart = -1;
         int bestLen = 0;
         boolean bestHasBase = false;

         for (int s = 0; s < 4; s++) {
            if (!blocked[s] && blocked[(s + 3) % 4]) {
               int len = 0;

               boolean hasBase;
               for (hasBase = false; len < 4 && !blocked[(s + len) % 4]; len++) {
                  if ((s + len) % 4 == baseDir) {
                     hasBase = true;
                  }
               }

               boolean better = bestStart < 0 || hasBase && !bestHasBase || hasBase == bestHasBase && len > bestLen;
               if (better) {
                  bestStart = s;
                  bestLen = len;
                  bestHasBase = hasBase;
               }
            }
         }

         float start = bestStart * 90.0F - 45.0F + 10.0F;
         float end = (bestStart + bestLen - 1) * 90.0F + 45.0F - 10.0F;
         return new CameraSweep.Arc(start, end, false);
      }
   }

   public static CameraSweep.Arc wallArc(float baseYaw, boolean blockedMinus, boolean blockedPlus) {
      return new CameraSweep.Arc(baseYaw - (blockedMinus ? 15.0F : 50.0F), baseYaw + (blockedPlus ? 15.0F : 50.0F), false);
   }

   private static float smooth(float s) {
      return s * s * (3.0F - 2.0F * s);
   }

   public static float yaw(CameraSweep.Arc arc, float baseYaw, boolean rotate, double ticks, double offset) {
      if (rotate && !arc.fixed()) {
         double t = ticks + offset;
         if (arc.full()) {
            return norm(baseYaw + (float)(t * 0.4000000059604645));
         } else {
            float span = arc.span();
            float travel = span / 0.3F;
            float cycle = 2.0F * (travel + 40.0F);
            float u = (float)((t % cycle + cycle) % cycle);
            float s;
            if (u < 40.0F) {
               s = 0.0F;
            } else if (u < 40.0F + travel) {
               s = smooth((u - 40.0F) / travel);
            } else if (u < 80.0F + travel) {
               s = 1.0F;
            } else {
               s = 1.0F - smooth((u - 80.0F - travel) / travel);
            }

            return norm(arc.start() + span * s);
         }
      } else {
         return arc.fixed() && rotate ? arc.start() : baseYaw;
      }
   }

   public record Arc(float start, float end, boolean full) {
      public float span() {
         return this.full ? 360.0F : this.end - this.start;
      }

      public boolean fixed() {
         return !this.full && this.end - this.start < 1.0F;
      }
   }
}
