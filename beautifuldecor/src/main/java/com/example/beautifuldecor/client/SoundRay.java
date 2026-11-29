package com.example.beautifuldecor.client;

public final class SoundRay {
   public static double rDist;
   public static double rRefl;
   public static int rAxis;
   private static final double[] BOUNCE_WEIGHT = new double[]{1.0, 0.7, 0.5, 0.35, 0.25};

   private SoundRay() {
   }

   public static double march(
      SoundRay.Blocks blocks, double x0, double y0, double z0, double dx, double dy, double dz, double len, double stopAbs, boolean skipFirst, boolean skipLast
   ) {
      int x = (int)Math.floor(x0);
      int y = (int)Math.floor(y0);
      int z = (int)Math.floor(z0);
      int stepX = dx > 0.0 ? 1 : -1;
      int stepY = dy > 0.0 ? 1 : -1;
      int stepZ = dz > 0.0 ? 1 : -1;
      double tDeltaX = dx == 0.0 ? 1.7976931348623157E308 : Math.abs(1.0 / dx);
      double tDeltaY = dy == 0.0 ? 1.7976931348623157E308 : Math.abs(1.0 / dy);
      double tDeltaZ = dz == 0.0 ? 1.7976931348623157E308 : Math.abs(1.0 / dz);
      double tMaxX = dx == 0.0 ? 1.7976931348623157E308 : (dx > 0.0 ? x + 1 - x0 : x0 - x) * tDeltaX;
      double tMaxY = dy == 0.0 ? 1.7976931348623157E308 : (dy > 0.0 ? y + 1 - y0 : y0 - y) * tDeltaY;
      double tMaxZ = dz == 0.0 ? 1.7976931348623157E308 : (dz > 0.0 ? z + 1 - z0 : z0 - z) * tDeltaZ;
      double t = 0.0;
      double sum = 0.0;
      boolean first = true;
      int lastAxis = 1;
      rDist = len;
      rRefl = 0.0;
      rAxis = 1;

      while (true) {
         double next = Math.min(tMaxX, Math.min(tMaxY, tMaxZ));
         boolean last = next >= len;
         if ((!first || !skipFirst) && (!last || !skipLast)) {
            double a = blocks.absorption(x, y, z);
            if (a > 0.0) {
               if (stopAbs < 1.0 && a >= stopAbs) {
                  rDist = t;
                  rRefl = blocks.reflectivity(x, y, z);
                  rAxis = lastAxis;
                  return sum + a;
               }

               sum += a;
               if (sum > 14.0) {
                  return sum;
               }
            }
         }

         if (last) {
            return sum;
         }

         if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
            x += stepX;
            tMaxX += tDeltaX;
            lastAxis = 0;
         } else if (tMaxY <= tMaxZ) {
            y += stepY;
            tMaxY += tDeltaY;
            lastAxis = 1;
         } else {
            z += stepZ;
            tMaxZ += tDeltaZ;
            lastAxis = 2;
         }

         t = next;
         first = false;
      }
   }

   public static void fib(int i, int n, double[] out) {
      double golden = 3.141592653589793 * (3.0 - Math.sqrt(5.0));
      double y = 1.0 - (i + 0.5) * 2.0 / n;
      double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      double a = golden * i;
      out[0] = Math.cos(a) * r;
      out[1] = y;
      out[2] = Math.sin(a) * r;
   }

   public static void environment(SoundRay.Blocks blocks, double ox, double oy, double oz, int rays, int bounces, double range, SoundRay.Env out) {
      bounces = Math.max(1, Math.min(BOUNCE_WEIGHT.length, bounces));
      double[] sumE = new double[bounces];
      double[] sumD = new double[bounces];
      int[] cnt = new int[bounces];
      double[] dir = new double[3];
      int upRays = 0;
      int skyRays = 0;
      int hitFirst = 0;

      for (int i = 0; i < rays; i++) {
         fib(i, rays, dir);
         double dx = dir[0];
         double dy = dir[1];
         double dz = dir[2];
         boolean up = dy > 0.25;
         if (up) {
            upRays++;
         }

         double px = ox;
         double py = oy;
         double pz = oz;
         double energy = 1.0;
         double total = 0.0;

         for (int b = 0; b < bounces; b++) {
            march(blocks, px, py, pz, dx, dy, dz, range, 0.3, true, false);
            if (rDist >= range - 0.01) {
               if (b == 0 && up) {
                  skyRays++;
               }
               break;
            }

            double hit = rDist;
            int axis = rAxis;
            total += hit;
            energy *= rRefl;
            if (b == 0) {
               hitFirst++;
            }

            sumE[b] += energy;
            sumD[b] += total;
            cnt[b]++;
            px += dx * hit;
            py += dy * hit;
            pz += dz * hit;
            if (axis == 0) {
               dx = -dx;
            } else if (axis == 1) {
               dy = -dy;
            } else {
               dz = -dz;
            }

            px += dx * 0.06;
            py += dy * 0.06;
            pz += dz * 0.06;
         }
      }

      double eSum = 0.0;
      double wSum = 0.0;

      for (int b = 0; b < bounces; b++) {
         eSum += BOUNCE_WEIGHT[b] * sumE[b];
         wSum += BOUNCE_WEIGHT[b] * rays;
      }

      double reflected = wSum > 0.0 ? eSum / wSum : 0.0;
      out.closed = rays == 0 ? 0.0F : (float)hitFirst / rays;
      out.openSky = upRays == 0 ? 0.0F : (float)skyRays / upRays;
      double meanHit = cnt[0] > 0 ? sumD[0] / cnt[0] : range;
      double meanRefl = cnt[0] > 0 ? sumE[0] / cnt[0] : 0.0;
      out.decay = (float)Math.max(0.25, Math.min(8.0, (0.22 + 0.08 * meanHit * (0.4 + meanRefl)) * (1.0 + 0.5 * out.closed)));
      double x = Math.max(0.0, Math.min(1.0, (reflected - 0.3) / 0.45));
      double wet = x * x * (3.0 - 2.0 * x);
      wet *= 1.0 - 0.75 * out.openSky;
      out.wet = (float)Math.max(0.0, Math.min(1.0, wet));
   }

   public interface Blocks {
      double absorption(int var1, int var2, int var3);

      double reflectivity(int var1, int var2, int var3);
   }

   public static final class Env {
      public float wet;
      public float decay = 0.5F;
      public float openSky;
      public float closed;
   }
}
