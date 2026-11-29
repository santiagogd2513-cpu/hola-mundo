package com.example.beautifuldecor.entity;

public final class VehicleBody {
   public static final double G = 9.81;
   private static final double DT = 0.05;
   private static final double SUPPORT = -0.35;
   private static final double EDGE_STEP = 1.35;
   private static final double MAX_CHORD = 38.0;
   public static final double FLIP_NOSE = 32.0;
   public static final double FLIP_TAIL = 50.0;
   public static final double FLIP_ON_GROUND = 62.0;

   private VehicleBody() {
   }

   public static double wrap(double deg) {
      double d = deg % 360.0;
      if (d >= 180.0) {
         d -= 360.0;
      } else if (d < -180.0) {
         d += 360.0;
      }

      return d;
   }

   public static void step(VehicleBody.Sim s, VehicleBody.Geometry g, double[] xs, double[] hs, boolean grounded, double vForward, double vy, double accelMs2) {
      s.slip = 0;
      s.flip = 0;
      boolean wasAir = s.air;
      if (s.hold > 0) {
         s.hold--;
         s.air = !grounded;
      } else {
         int n = xs.length;
         int first = -1;
         int last = -1;
         double bestTop = -1.0 / 0.0;
         int runStart = 0;

         for (int i = 0; i < n; i++) {
            boolean end = i == n - 1 || Math.abs(hs[i + 1] - hs[i]) > 1.35;
            if (end) {
               double top = -1.0 / 0.0;

               for (int j = runStart; j <= i; j++) {
                  top = Math.max(top, hs[j]);
               }

               if (top >= -0.35 && top > bestTop + 1.0E-9) {
                  bestTop = top;
                  first = runStart;
                  last = i;
               }

               runStart = i + 1;
            }
         }

         boolean anySupport = first >= 0;
         double target = 0.0;
         if (anySupport && last > first && xs[last] - xs[first] > 0.8) {
            target = Math.toDegrees(Math.atan2(hs[last] - hs[first], xs[last] - xs[first]));
            target = Math.max(-38.0, Math.min(38.0, target));
         }

         double load = Math.max(-6.0, Math.min(6.0, Math.toDegrees(Math.atan(accelMs2 / 9.81 * g.cogHeight() / Math.max(1.0, g.wheelbase())) * 0.6)));
         if (grounded && anySupport) {
            double supFront = xs[last];
            double supRear = xs[first];
            boolean frontHangs = supFront < g.xFront() - 0.85;
            boolean rearHangs = supRear > g.xRear() + 0.85;
            double k2 = g.gyration() * g.gyration();
            if (frontHangs && g.xCog() > supFront + 0.1) {
               double d = g.xCog() - supFront;
               double alpha = 9.81 * Math.cos(Math.toRadians(s.pitch)) * d / (k2 + d * d);
               s.omega = s.omega - Math.toDegrees(alpha * 0.05 * 0.05);
               s.omega *= 0.985;
               s.pitch = s.pitch + s.omega;
               s.mode = 1;
               if (s.pitch < -22.0 && vForward > -0.02) {
                  s.slip = 1;
               }

               s.chord = target;
            } else if (rearHangs && g.xCog() < supRear - 0.1) {
               double d = supRear - g.xCog();
               double alpha = 9.81 * Math.cos(Math.toRadians(s.pitch)) * d / (k2 + d * d);
               s.omega = s.omega + Math.toDegrees(alpha * 0.05 * 0.05);
               s.omega *= 0.985;
               s.pitch = s.pitch + s.omega;
               s.mode = 2;
               if (s.pitch > 22.0 && vForward < 0.02) {
                  s.slip = -1;
               }

               s.chord = target;
            } else {
               if (wasAir) {
                  double rel = wrap(s.pitch - (target + load));
                  if (rel < -32.0 || rel > 50.0) {
                     s.flip = rel < 0.0 ? 1 : -1;
                     s.pitch = s.flip > 0 ? -90.0 : 90.0;
                     s.omega = 0.0;
                     s.hold = 4;
                     s.mode = 0;
                     s.air = false;
                     s.airTicks = 0;
                     return;
                  }

                  s.omega *= 0.3;
               }

               double goal = target + load;
               double err = wrap(goal - s.pitch);
               s.omega = s.omega + (err * 0.3 - s.omega * 0.8);
               s.omega = Math.max(-7.0, Math.min(7.0, s.omega));
               s.pitch = s.pitch + s.omega;
               s.mode = 0;
               s.chord = target;
            }

            s.air = false;
            s.airTicks = 0;
         } else {
            if (!wasAir) {
               s.omega *= 0.6;
            }

            s.air = true;
            s.airTicks++;
            s.mode = 3;
            double thetaV = Math.toDegrees(Math.atan2(vy, Math.max(Math.abs(vForward), 0.05)));
            if (vForward < -0.02) {
               thetaV = -thetaV;
            }

            double toPath = wrap(thetaV - s.pitch);
            if (Math.abs(toPath) < 100.0) {
               s.omega += toPath * 0.002;
            }

            s.omega *= 0.996;
            s.omega = Math.max(-14.0, Math.min(14.0, s.omega));
            s.pitch = s.pitch + s.omega;
         }

         s.pitch = wrap(s.pitch);
         if (grounded && Math.abs(s.pitch) > 62.0 && s.flip == 0 && !wasAir && s.mode == 0) {
            s.flip = s.pitch < 0.0 ? 1 : -1;
            s.hold = 4;
         }
      }
   }

   public record Geometry(double xFront, double xRear, double xCog, double cogHeight, double track, int wheels, double gyration) {
      public double wheelbase() {
         return this.xFront - this.xRear;
      }

      public double stability() {
         return this.wheels <= 2 ? 99.0 : this.track / (2.0 * Math.max(0.2, this.cogHeight));
      }

      public double tipAngleDeg() {
         return Math.toDegrees(Math.atan(this.stability()));
      }

      public double tipLimit() {
         return this.wheels <= 2 ? 0.0 : Math.max(0.5, Math.min(2.0, this.stability()));
      }

      public static VehicleBody.Geometry of(double width, double length, double hullFront, double cogHeight, int wheels) {
         double wb = (wheels <= 2 ? 0.7 : 0.64) * length;
         double track = wheels <= 2 ? 0.3 : width * 0.85;
         return new VehicleBody.Geometry(hullFront + wb * 0.5, hullFront - wb * 0.5, hullFront, cogHeight, track, wheels, 0.28 * length);
      }
   }

   public static final class Sim {
      public double pitch;
      public double omega;
      public int slip;
      public int flip;
      public boolean air;
      public int airTicks;
      public int hold;
      public double chord;
      public int mode;

      public void reset() {
         this.pitch = 0.0;
         this.omega = 0.0;
         this.slip = 0;
         this.flip = 0;
         this.air = false;
         this.airTicks = 0;
         this.hold = 0;
         this.chord = 0.0;
         this.mode = 0;
      }
   }
}
