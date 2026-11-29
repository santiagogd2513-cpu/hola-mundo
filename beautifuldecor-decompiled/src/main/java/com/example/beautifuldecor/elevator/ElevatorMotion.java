package com.example.beautifuldecor.elevator;

public final class ElevatorMotion {
   public static final double MAX_ACCEL = 0.015;
   public static final int MIN_RAMP_TICKS = 20;
   public static final double ARRIVED = 1.0E-4;
   public static final double ARRIVE_SNAP = 0.04;
   public static final double STAND_TOLERANCE = 0.001;
   public static final double STAND_BELOW = 0.2;
   public static final double CLIENT_CATCH_UP = 1.0;
   public static final int LINGER_TICKS = 4;
   public static final double LAND_WINDOW = 1.5;
   public static final double RIDE_HEADROOM = 1.0;
   public static final double TINY_MOVE_SQR = 1.0E-7;
   private static final double S_PEAK = 1.875;

   private ElevatorMotion() {
   }

   public static double rampTicks(double peak) {
      return Math.max(20.0, 1.875 * peak / 0.015);
   }

   public static double peakSpeed(double maxSpeed, double distance) {
      double peak = maxSpeed;
      if (distance <= 0.0) {
         return maxSpeed;
      } else {
         if (maxSpeed * rampTicks(maxSpeed) > distance) {
            double shortRamp = distance / 20.0;
            if (1.875 * shortRamp / 0.015 <= 20.0) {
               peak = shortRamp;
            } else {
               peak = Math.sqrt(distance * 0.015 / 1.875);
            }
         }

         return peak;
      }
   }

   private static double ease(double x) {
      double x2 = x * x;
      return x2 * x2 * (x2 - 3.0 * x + 2.5);
   }

   public static double travelledAt(double maxSpeed, double distance, double ticks) {
      if (!(ticks <= 0.0) && !(distance <= 0.0)) {
         double peak = peakSpeed(maxSpeed, distance);
         double ramp = rampTicks(peak);
         double cruise = Math.max(0.0, distance - peak * ramp);
         double cruiseTicks = cruise / peak;
         double total = 2.0 * ramp + cruiseTicks;
         if (ticks >= total) {
            return distance;
         } else if (ticks < ramp) {
            return peak * ramp * ease(ticks / ramp);
         } else {
            return ticks < ramp + cruiseTicks ? peak * ramp * 0.5 + peak * (ticks - ramp) : distance - peak * ramp * ease((total - ticks) / ramp);
         }
      } else {
         return 0.0;
      }
   }

   public static boolean isLastStep(double maxSpeed, double distance, double travelled, int ticks) {
      return distance - travelled <= 0.04 || distance - travelledAt(maxSpeed, distance, ticks + 1.0) <= 0.04;
   }

   public static double stepFor(double maxSpeed, double distance, double travelled, int ticks) {
      double rest = distance - travelled;
      if (rest <= 0.0) {
         return 0.0;
      } else if (isLastStep(maxSpeed, distance, travelled, ticks)) {
         return rest;
      } else {
         double want = travelledAt(maxSpeed, distance, ticks + 1.0);
         return Math.max(0.0, Math.min(want - travelled, rest));
      }
   }

   public static double speedAt(double maxSpeed, double distance, int ticks) {
      return Math.max(0.0, travelledAt(maxSpeed, distance, ticks + 1.0) - travelledAt(maxSpeed, distance, ticks));
   }

   public static int ticksFor(double maxSpeed, double distance, double travelled) {
      if (!(travelled <= 0.0) && !(distance <= 0.0)) {
         int lo = 0;
         int hi = 1;

         while (hi < 10000000 && travelledAt(maxSpeed, distance, hi) < travelled) {
            hi *= 2;
         }

         while (lo < hi) {
            int mid = lo + hi >>> 1;
            if (travelledAt(maxSpeed, distance, mid) < travelled) {
               lo = mid + 1;
            } else {
               hi = mid;
            }
         }

         return lo;
      } else {
         return 0;
      }
   }

   public static double riderTop(int sizeY, double floorTop) {
      return Math.max((double)sizeY, floorTop) + 1.0;
   }

   public static double riderBottom() {
      return 0.0;
   }

   public static boolean isRider(double feet, double height, double bottom, int sizeY, double floorTop) {
      return feet < bottom + riderTop(sizeY, floorTop) && feet + height > bottom + riderBottom();
   }

   public static boolean standing(double feet, double bottom, double top) {
      return feet >= bottom - 0.2 && feet <= top + 0.001;
   }

   public static double liftedFeet(double feet, double bottom, double top) {
      return standing(feet, bottom, top) && feet < top ? top : feet;
   }

   public static double landedFeet(double feet, double finalTop, double rest) {
      double window = Math.max(1.5, Math.abs(rest) + 0.5);
      return feet < finalTop && feet >= finalTop - window ? finalTop : feet;
   }
}
