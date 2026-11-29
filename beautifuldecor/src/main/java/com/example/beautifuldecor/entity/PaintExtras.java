package com.example.beautifuldecor.entity;

import java.util.Arrays;

public final class PaintExtras {
   public static final String EMPTY = "";
   private String lastText = "";
   private int[] last = fresh();

   private static int[] fresh() {
      int[] out = new int[14];
      Arrays.fill(out, -1);
      return out;
   }

   public static int[] decode(String text) {
      int[] out = fresh();
      if (text != null && !text.isEmpty()) {
         String[] parts = text.split(",", -1);

         for (int i = 0; i < out.length && i < parts.length; i++) {
            try {
               int value = Integer.parseInt(parts[i].trim());
               out[i] = value < 0 ? -1 : value & 16777215;
            } catch (NumberFormatException ignored) {
               out[i] = -1;
            }
         }

         return out;
      } else {
         return out;
      }
   }

   public static String encode(int[] values) {
      StringBuilder sb = new StringBuilder();
      boolean any = false;

      for (int i = 0; i < 14; i++) {
         int value = i < values.length ? values[i] : -1;
         if (value >= 0) {
            any = true;
            value &= 16777215;
         } else {
            value = -1;
         }

         if (i > 0) {
            sb.append(',');
         }

         sb.append(value);
      }

      return any ? sb.toString() : "";
   }

   public int get(String text, int index) {
      if (index >= 0 && index < 14) {
         if (!text.equals(this.lastText)) {
            this.last = decode(text);
            this.lastText = text;
         }

         return this.last[index];
      } else {
         return -1;
      }
   }

   public static String with(String text, int index, int value) {
      int[] values = decode(text);
      if (index >= 0 && index < values.length) {
         values[index] = value < 0 ? -1 : value & 16777215;
      }

      return encode(values);
   }
}
