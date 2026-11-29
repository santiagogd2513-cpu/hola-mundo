package com.example.beautifuldecor.entity;

public final class VehiclePhysics {
   public static final double G = 9.81;
   public static final double AIR_DENSITY = 1.2;
   private static final double DT = 0.05;
   public static final double TICK_TO_MS = 20.0;

   private VehiclePhysics() {
   }

   public static double step(VehiclePhysics.Params p, double vBt, double massKg, double slope, int drive, boolean braking, boolean hand) {
      return step(p, vBt, massKg, slope, drive, braking, hand, 1.0);
   }

   public static double step(VehiclePhysics.Params p, double vBt, double massKg, double slope, int drive, boolean braking, boolean hand, double grip) {
      double m = Math.max(massKg, 1.0);
      double v = vBt * 20.0;
      double sign = v > 0.0 ? 1.0 : (v < 0.0 ? -1.0 : 0.0);
      double av = Math.abs(v);
      double a = 0.0;
      if (drive > 0 && v < p.topSpeedMs()) {
         double force = Math.min(p.maxAccel() * p.massKg(), p.powerW() / Math.max(v, 3.0)) * grip;
         a += force / m;
      } else if (drive < 0 && v > -p.reverseMs()) {
         double force = Math.min(p.maxAccel() * 0.35 * p.massKg(), 0.3 * p.powerW() / Math.max(av, 3.0)) * grip;
         a -= force / m;
      }

      double drag = 0.6 * p.cdA() * v * av / m;
      double roll = av > 0.05 ? p.crr() * 9.81 * sign : 0.0;
      double resist = drag + roll;
      if (drive == 0 && !braking) {
         resist += p.engineBrake() * sign * Math.min(1.0, av / 3.0);
      }

      a -= resist;
      double brake = 0.0;
      if (braking) {
         brake += Math.min(p.brakeAccel(), p.brakeAccel() * p.massKg() * 1.2 / m) * grip;
      }

      if (hand) {
         brake += Math.min(p.handbrakeAccel(), p.handbrakeAccel() * p.massKg() * 1.2 / m) * grip;
      }

      double grade = -9.81 * slope;
      double without = v + (a + grade) * 0.05;
      double result;
      if (brake > 0.0 && av > 0.0) {
         double dec = brake * 0.05;
         result = v + (a + grade) * 0.05 - sign * dec;
         if (sign * result < 0.0 && Math.abs(grade) * 0.05 < dec) {
            result = 0.0;
         }
      } else {
         result = without;
         if (drive == 0 && sign != 0.0 && sign * without < 0.0 && Math.abs(slope) < 0.05) {
            result = 0.0;
         }

         if (drive == 0 && Math.abs(result) < 0.05 && Math.abs(slope) < 0.05) {
            result = 0.0;
         }
      }

      double limit = p.topSpeedMs() * 1.6;
      result = Math.max(-p.reverseMs() * 1.3, Math.min(limit, result));
      return (float)(result / 20.0);
   }

   public static double brakingDistance(VehiclePhysics.Params p, double massKg, double vMs) {
      double v = vMs / 20.0;
      double d = 0.0;

      for (int i = 0; i < 20000 && v > 5.0E-4; i++) {
         d += v;
         v = step(p, v, massKg, 0.0, 0, true, false);
      }

      return d;
   }

   public static double timeToSpeed(VehiclePhysics.Params p, double massKg, double vMs) {
      double v = 0.0;

      for (int i = 0; i < 12000; i++) {
         v = step(p, v, massKg, 0.0, 1, false, false);
         if (v * 20.0 >= vMs) {
            return (i + 1) * 0.05;
         }
      }

      return -1.0;
   }

   public record Params(
      double massKg,
      double powerW,
      double maxAccel,
      double brakeAccel,
      double handbrakeAccel,
      double cdA,
      double crr,
      double engineBrake,
      double topSpeedMs,
      double reverseMs
   ) {
   }
}
