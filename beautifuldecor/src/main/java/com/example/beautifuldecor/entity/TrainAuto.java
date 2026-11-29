package com.example.beautifuldecor.entity;

import java.util.LinkedHashSet;
import java.util.Set;

public final class TrainAuto {
   public static final double BRAKE_USE = 0.75;
   public static final double MIN_DECEL = 0.12;
   public static final double ARRIVE_DIST = 0.35;
   public static final double DEPART_ZONE = 120.0;
   public static final double WINDOW = 700.0;
   public static final double STEP = 0.5;
   public static final double CREEP = 0.6;
   public static final double SAFE_GAP = 8.0;

   public static double decel(double emptyKg, double totalKg) {
      double full = 1.1 * Math.min(1.0, 1.2 * Math.max(emptyKg, 1.0) / Math.max(totalKg, 1.0));
      return Math.max(0.12, full * 0.75);
   }

   private TrainAuto() {
   }

   public static double hourOf(long dayTime) {
      double h = (dayTime % 24000L + 24000L) % 24000L / 1000.0;
      return (h + 6.0) % 24.0;
   }

   public static boolean isOpen(double hour, int open, int close) {
      if (open == close) {
         return true;
      } else {
         return open < close ? hour >= open && hour < close : hour >= open || hour < close;
      }
   }

   public static double brakeSpeed(double dist, double decel) {
      return dist <= 0.0 ? 0.0 : Math.sqrt(2.0 * decel * dist);
   }

   public static double targetSpeed(double dist, double cruise, double decel) {
      if (dist <= 0.35) {
         return 0.0;
      } else {
         double v = brakeSpeed(dist - 0.35, decel);
         v = Math.max(v, Math.min(0.6, dist * 1.5));
         return Math.min(cruise, v);
      }
   }

   public static int decide(double v, double target) {
      if (v < target - 0.35) {
         return 1;
      } else {
         return v > target + 0.35 ? -1 : 0;
      }
   }

   public static TrainAuto.Ahead look(RailPath.Cursor from, RailPath.Lookup lk, int tx, int ty, int tz, double window) {
      TrainAuto.Ahead out = new TrainAuto.Ahead();
      RailPath.Cursor c = from.copy();
      double walked = 0.0;
      boolean inTarget = c.x == tx && c.y == ty && c.z == tz;
      if (inTarget) {
         double d = (c.shape.length() / 2.0 - c.s) * c.dir;
         if (d >= -1.0E-6) {
            out.found = d;
         }
      }

      out.chunks.add(chunkKey(c.x, c.z));

      while (out.found < 0.0 && walked < window) {
         double moved = c.advance(0.5, lk);
         walked += moved;
         out.chunks.add(chunkKey(c.x, c.z));
         if (moved < 0.499999) {
            out.cut = true;
            out.endX = c.x;
            out.endZ = c.z;
            break;
         }

         if (c.x == tx && c.y == ty && c.z == tz) {
            double d = (c.shape.length() / 2.0 - c.s) * c.dir;
            if (d >= -1.0E-6) {
               out.found = walked + d;
            }
         }
      }

      out.known = walked;
      return out;
   }

   public static long chunkKey(int blockX, int blockZ) {
      return blockX >> 4 & 4294967295L | (blockZ >> 4 & 4294967295L) << 32;
   }

   public static final class Ahead {
      public double found = -1.0;
      public double known;
      public final Set<Long> chunks = new LinkedHashSet<>();
      public int endX;
      public int endZ;
      public boolean cut;
   }
}
