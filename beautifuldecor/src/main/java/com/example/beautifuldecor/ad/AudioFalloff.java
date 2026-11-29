package com.example.beautifuldecor.ad;

public final class AudioFalloff {
   private AudioFalloff() {
   }

   public static float gain(double distance, double full, double max) {
      if (Double.isNaN(distance) || distance >= max) {
         return 0.0F;
      } else if (!(distance <= full) && !(max <= full)) {
         double t = 1.0 - (distance - full) / (max - full);
         return (float)(t * t);
      } else {
         return 1.0F;
      }
   }

   public static double adFull(int sizeBlocks) {
      return 4.0 + sizeBlocks;
   }

   public static double adMax(int sizeBlocks) {
      return 20.0 + 2.0 * sizeBlocks;
   }
}
