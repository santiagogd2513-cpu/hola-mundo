package com.example.beautifuldecor.block;

public final class GarageColors {
   public static final int BODY = 0;
   public static final int ACCENT = 1;
   public static final int FRAME = 2;
   public static final int WINDOW = 3;
   public static final int HANDLE = 4;
   public static final int SEAL = 5;
   public static final int HARDWARE = 6;
   public static final int VENTS = 7;
   public static final int SLOTS = 8;
   public static final int OTHERS_FIRST = 3;
   public static final int DEFAULT_BODY = 3027257;
   public static final int DEFAULT_ACCENT = 13507620;
   public static final int DEFAULT_FRAME = 1974309;
   public static final int DEFAULT_INSIDE = 7896713;
   public static final int DEFAULT_WINDOW = 6323352;
   public static final int DEFAULT_WINDOW_INSIDE = 13431039;
   public static final int DEFAULT_HANDLE = 14080738;
   public static final int DEFAULT_SEAL = 2105380;
   public static final int DEFAULT_HARDWARE = 11580606;
   public static final int DEFAULT_VENTS = 921105;
   public static final double K_BODY = 1.45;
   public static final double K_ACCENT = 1.0;
   public static final double K_FRAME = 1.15;
   public static final double K_INSIDE = 1.2;

   private GarageColors() {
   }

   public static int[] defaults() {
      return new int[]{3027257, 13507620, 1974309, 6323352, 14080738, 2105380, 11580606, 921105};
   }

   private static int clamp(long v) {
      return (int)Math.max(0L, Math.min(255L, v));
   }

   private static int scaled(int color, double k) {
      double r = (color >> 16 & 0xFF) * k;
      double g = (color >> 8 & 0xFF) * k;
      double b = (color & 0xFF) * k;
      double max = Math.max(r, Math.max(g, b));
      if (max > 255.0) {
         double s = 255.0 / max;
         r *= s;
         g *= s;
         b *= s;
      }

      return clamp(Math.round(r)) << 16 | clamp(Math.round(g)) << 8 | clamp(Math.round(b));
   }

   public static int inside(int body) {
      int out = 0;

      for (int shift = 16; shift >= 0; shift -= 8) {
         int b = body >> shift & 0xFF;
         int db = 3027257 >> shift & 0xFF;
         int di = 7896713 >> shift & 0xFF;
         double f = (di - db) / (255.0 - db);
         out |= clamp(Math.round(b + (255 - b) * f)) << shift;
      }

      return out;
   }

   public static int windowInside(int window) {
      int out = 0;

      for (int shift = 16; shift >= 0; shift -= 8) {
         int c = window >> shift & 0xFF;
         int dw = 6323352 >> shift & 0xFF;
         int di = 13431039 >> shift & 0xFF;
         double f = (di - dw) / (255.0 - dw);
         out |= clamp(Math.round(c + (255 - c) * f)) << shift;
      }

      return out;
   }

   public static String slotKey(int slot) {
      return switch (slot) {
         case 0 -> "body";
         case 1 -> "accent";
         case 2 -> "frame";
         case 3 -> "window";
         case 4 -> "handle";
         case 5 -> "seal";
         case 6 -> "hardware";
         default -> "vents";
      };
   }

   public static int tint(int tintIndex, int[] colors) {
      return switch (tintIndex) {
         case 0 -> scaled(colors[0], 1.45);
         case 1 -> scaled(colors[1], 1.0);
         case 2 -> scaled(colors[2], 1.15);
         case 3 -> scaled(inside(colors[0]), 1.2);
         case 4 -> colors[3] & 16777215;
         case 5 -> windowInside(colors[3]);
         case 6 -> colors[4] & 16777215;
         case 7 -> colors[6] & 16777215;
         case 8 -> colors[5] & 16777215;
         case 9 -> colors[7] & 16777215;
         default -> 16777215;
      };
   }

   public static int visible(int slot, int color) {
      if (slot >= 3) {
         return color & 16777215;
      } else {
         double k = slot == 0 ? 1.45 : (slot == 2 ? 1.15 : 1.0);
         int t = scaled(color, k);
         return clamp(Math.round((t >> 16 & 0xFF) / k)) << 16 | clamp(Math.round((t >> 8 & 0xFF) / k)) << 8 | clamp(Math.round((t & 0xFF) / k));
      }
   }
}
