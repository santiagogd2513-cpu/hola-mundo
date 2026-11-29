package com.example.beautifuldecor.entity;

public final class TrainPhysics {
   public static final double TOP_KMH = 130.0;
   public static final double TOP_MS = 36.11111111111111;
   public static final double LOCO_MASS_KG = 120000.0;
   public static final double LOCO_POWER_W = 3000000.0;
   public static final double STEAM_MASS_KG = 110000.0;
   public static final double STEAM_POWER_W = 2200000.0;
   public static final double PASSENGER_TOP_KMH = 80.0;
   public static final double ADHESION = 0.22;
   public static final double BRAKE = 1.1;
   public static final double HAND_BRAKE = 0.6;
   public static final double GRADE_FACTOR = 0.12;
   public static final double REVERSE_MS = 4.166666666666667;
   public static final double FUEL_PER_TICK = 0.02;

   private TrainPhysics() {
   }

   public static VehiclePhysics.Params params(double emptyMassKg, double locoMassKg, double powerW, double topMs) {
      double empty = Math.max(emptyMassKg, 1.0);
      double force = 2.1582000000000003 * Math.max(locoMassKg, 0.0);
      return new VehiclePhysics.Params(empty, Math.max(powerW, 0.0), force / empty, 1.1, 0.6, 7.0, 0.002, 0.03, topMs, Math.min(4.166666666666667, topMs));
   }

   public static VehiclePhysics.Params params(double emptyMassKg, int locos) {
      return params(emptyMassKg, 120000.0 * Math.max(locos, 0), 3000000.0 * Math.max(locos, 0), 36.11111111111111);
   }

   public static double step(
      double vBt,
      double emptyMassKg,
      double totalMassKg,
      double locoMassKg,
      double powerW,
      double topMs,
      double slope,
      int drive,
      boolean braking,
      boolean hand
   ) {
      return VehiclePhysics.step(params(emptyMassKg, locoMassKg, powerW, topMs), vBt, totalMassKg, slope * 0.12, drive, braking, hand);
   }

   public static double step(double vBt, double emptyMassKg, double totalMassKg, int locos, double slope, int drive, boolean braking, boolean hand) {
      return step(vBt, emptyMassKg, totalMassKg, 120000.0 * Math.max(locos, 0), 3000000.0 * Math.max(locos, 0), 36.11111111111111, slope, drive, braking, hand);
   }

   public static int units(boolean compactBlock, int count) {
      return count * (compactBlock ? 9 : 1);
   }
}
