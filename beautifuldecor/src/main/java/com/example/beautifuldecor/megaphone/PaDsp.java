package com.example.beautifuldecor.megaphone;

public final class PaDsp {
   public static final int RATE = 16000;
   public static final int FRAME = 640;
   public static final double FULL_RANGE = 3.0;
   public static final double HEAR_RANGE = 48.0;

   private PaDsp() {
   }

   public static float rms(short[] pcm, int n) {
      if (n <= 0) {
         return 0.0F;
      } else {
         double sum = 0.0;

         for (int i = 0; i < n; i++) {
            sum += (double)pcm[i] * pcm[i];
         }

         return (float)Math.sqrt(sum / n);
      }
   }

   public static float meter(float rms) {
      if (rms <= 0.0F) {
         return 0.0F;
      } else {
         double db = 20.0 * Math.log10(rms / 32768.0);
         return (float)Math.max(0.0, Math.min(1.0, (db + 60.0) / 60.0));
      }
   }

   public static float threshold(float sensitivity) {
      double s = Math.max(0.0, Math.min(1.0, (double)sensitivity));
      return (float)(900.0 * Math.pow(0.06666666666666667, s));
   }

   public static float distanceGain(double distance) {
      if (distance <= 3.0) {
         return 1.0F;
      } else if (distance >= 48.0) {
         return 0.0F;
      } else {
         double t = 1.0 - (distance - 3.0) / 45.0;
         return (float)Math.pow(t, 1.5);
      }
   }

   public static void applyGain(short[] pcm, int n, float gain) {
      for (int i = 0; i < n; i++) {
         float v = pcm[i] * gain / 32768.0F;
         float a = Math.abs(v);
         if (a > 0.7F) {
            float over = Math.min(1.0F, (a - 0.7F) / 0.3F);
            a = 0.7F + 0.3F * (float)Math.tanh(over * 1.6F) / (float)Math.tanh(1.600000023841858);
            v = v < 0.0F ? -a : a;
         }

         pcm[i] = (short)Math.max(-32768.0F, Math.min(32767.0F, v * 32767.0F));
      }
   }

   public static void highPass(short[] pcm, int n, float[] st) {
      float r = 0.96F;
      float x1 = st[0];
      float y1 = st[1];

      for (int i = 0; i < n; i++) {
         float x = pcm[i];
         float y = x - x1 + 0.96F * y1;
         x1 = x;
         y1 = y;
         pcm[i] = (short)Math.max(-32768.0F, Math.min(32767.0F, y));
      }

      st[0] = x1;
      st[1] = y1;
   }

   public static final class Agc {
      public static final float TARGET = 3000.0F;
      public static final float MAX_GAIN = 6.0F;
      private float gain = 1.0F;

      public float gain() {
         return this.gain;
      }

      public float update(float rms) {
         float want = rms < 1.0F ? this.gain : Math.max(1.0F, Math.min(6.0F, 3000.0F / rms));
         float k = want < this.gain ? 0.5F : 0.1F;
         this.gain = this.gain + (want - this.gain) * k;
         return this.gain;
      }

      public void reset() {
         this.gain = 1.0F;
      }
   }

   public static final class Gate {
      public static final int HANGOVER = 6;
      private int hold;

      public boolean accept(float rms, float threshold) {
         if (rms >= threshold) {
            this.hold = 6;
            return true;
         } else if (this.hold > 0) {
            this.hold--;
            return true;
         } else {
            return false;
         }
      }

      public boolean isOpen() {
         return this.hold > 0;
      }

      public void reset() {
         this.hold = 0;
      }
   }

   public static final class NoiseFloor {
      private float floor = -1.0F;

      public void update(float rms, boolean talking) {
         if (this.floor < 0.0F) {
            this.floor = rms;
         } else if (!talking) {
            this.floor = this.floor + (rms - this.floor) * (rms < this.floor ? 0.3F : 0.04F);
         }
      }

      public float threshold(float menu) {
         float auto = Math.min(this.floor < 0.0F ? 0.0F : this.floor * 2.6F, 2200.0F);
         return Math.max(menu, auto);
      }

      public void reset() {
         this.floor = -1.0F;
      }
   }
}
