package com.example.beautifuldecor.client;

public final class PaintMath {
   private static final float SCALE = 100.0F;
   private static final int MAIN = 3;

   private PaintMath() {
   }

   public static int[] recolor(int[] base, int[] mask, int[] ref, int[] colors) {
      return recolor(base, mask, null, ref, colors);
   }

   public static int[] recolor(int[] base, int[] mask, int[] regions, int[] ref, int[] colors) {
      int channels = Math.min(ref.length, colors.length);
      int[] out = new int[base.length];
      float[][] delta = new float[channels][3];
      boolean[] active = new boolean[channels];

      for (int ch = 0; ch < channels; ch++) {
         if (ref[ch] >= 0 && colors[ch] >= 0 && (ref[ch] & 16777215) != (colors[ch] & 16777215)) {
            active[ch] = true;
            delta[ch][0] = (colors[ch] >> 16 & 0xFF) - (ref[ch] >> 16 & 0xFF);
            delta[ch][1] = (colors[ch] >> 8 & 0xFF) - (ref[ch] >> 8 & 0xFF);
            delta[ch][2] = (colors[ch] & 0xFF) - (ref[ch] & 0xFF);
         }
      }

      for (int i = 0; i < base.length; i++) {
         int p = base[i];
         int m = mask[i];
         int rm = regions != null ? regions[i] : 0;
         if (((m & 16777215) != 0 || (rm & 65535) != 0) && p >>> 24 != 0) {
            float r = p & 0xFF;
            float g = p >> 8 & 0xFF;
            float b = p >> 16 & 0xFF;

            for (int chx = 0; chx < 3 && chx < channels; chx++) {
               int kb = m >> 8 * chx & 0xFF;
               if (kb != 0 && active[chx]) {
                  float k = kb / 100.0F;
                  r += k * delta[chx][0];
                  g += k * delta[chx][1];
                  b += k * delta[chx][2];
               }
            }

            int region = rm & 0xFF;
            if (region != 0) {
               int chxx = 3 + region - 1;
               int kb = rm >> 8 & 0xFF;
               if (chxx < channels && kb != 0 && active[chxx]) {
                  float k = kb / 100.0F;
                  r += k * delta[chxx][0];
                  g += k * delta[chxx][1];
                  b += k * delta[chxx][2];
               }
            }

            out[i] = p & 0xFF000000 | clamp(b) << 16 | clamp(g) << 8 | clamp(r);
         } else {
            out[i] = p;
         }
      }

      return out;
   }

   private static int clamp(float v) {
      int i = Math.round(v);
      return i < 0 ? 0 : Math.min(i, 255);
   }
}
