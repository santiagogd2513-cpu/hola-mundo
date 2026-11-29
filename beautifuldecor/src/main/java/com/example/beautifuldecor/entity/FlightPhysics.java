package com.example.beautifuldecor.entity;

public final class FlightPhysics {
   private FlightPhysics() {
   }

   public static float airlinerLoad(int items) {
      return 1.0F + Math.max(0, items) / 3500.0F;
   }

   public static float heliLoad(int items) {
      return 1.0F + Math.max(0, items) / 1500.0F;
   }

   public static float takeoffSpeed(float base, float load) {
      return base * (float)Math.sqrt(load);
   }

   public static float stallSpeed(float base, float load) {
      return base * (float)Math.sqrt(load);
   }

   public static float liftFraction(float speed, float rotateSpeed) {
      return clamp((speed - rotateSpeed) / (0.4F * rotateSpeed), 0.0F, 1.0F);
   }

   public static float climbScale(float load) {
      return (float)Math.pow(load, -0.8);
   }

   public static float stallSink(float speed, float stallSpeed) {
      return speed >= stallSpeed ? 0.0F : Math.min(0.7F, (1.0F - speed / stallSpeed) * 1.2F);
   }

   public static float heliLiftMargin(float load) {
      return clamp((2.4F - load) / 1.4F, 0.0F, 1.0F);
   }

   public static float heliRpmFactor(float rpm, float takeoffRpm, float margin) {
      float needed = 0.65F + 0.3F * (1.0F - margin);
      return clamp((rpm - takeoffRpm) / (needed - takeoffRpm), 0.0F, 1.0F);
   }

   public static FlightPhysics.Landing landing(float sink, float load) {
      float s = Math.max(0.0F, sink) * (float)Math.sqrt(load);
      if (s < 0.2F) {
         return new FlightPhysics.Landing(FlightPhysics.Kind.SOFT, s, 0.0F);
      } else {
         return s < 0.4F
            ? new FlightPhysics.Landing(FlightPhysics.Kind.HARD, s, 3.0F + (s - 0.2F) * 25.0F)
            : new FlightPhysics.Landing(FlightPhysics.Kind.CRASH, s, Math.min(40.0F, 8.0F + (s - 0.4F) * 70.0F));
      }
   }

   private static float clamp(float v, float lo, float hi) {
      return v < lo ? lo : Math.min(v, hi);
   }

   public static enum Kind {
      SOFT,
      HARD,
      CRASH;
   }

   public record Landing(FlightPhysics.Kind kind, float severity, float damage) {
   }
}
