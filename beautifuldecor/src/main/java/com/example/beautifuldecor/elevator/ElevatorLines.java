package com.example.beautifuldecor.elevator;

public final class ElevatorLines {
   public static final int AXIS_X = 0;
   public static final int AXIS_Y = 1;
   public static final int AXIS_Z = 2;
   public static final int NO_LINE = -1;
   public static final int ROW_RANGE = 128;
   public static final int SIDE_CLEARANCE = 3;
   public static final int NO_SLICE = -2147483648;

   private ElevatorLines() {
   }

   public static int lineAxis(int ax, int ay, int az, int bx, int by, int bz) {
      if (ax == bx && az == bz) {
         return 1;
      } else if (ay == by && az == bz) {
         return 0;
      } else {
         return ay == by && ax == bx ? 2 : -1;
      }
   }

   public static boolean inRange(int axis, int ax, int az, int bx, int bz) {
      if (axis == 0) {
         return Math.abs(ax - bx) <= 128;
      } else {
         return axis == 2 ? Math.abs(az - bz) <= 128 : axis == 1;
      }
   }

   public static int leadingSlice(double oldMin, double newMin, int size) {
      if (newMin > oldMin) {
         int next = (int)Math.ceil(newMin + size - 1.0E-6) - 1;
         int now = (int)Math.ceil(oldMin + size - 1.0E-6) - 1;
         return next != now ? next : -2147483648;
      } else if (newMin < oldMin) {
         int next = (int)Math.floor(newMin + 1.0E-6);
         int now = (int)Math.floor(oldMin + 1.0E-6);
         return next != now ? next : -2147483648;
      } else {
         return -2147483648;
      }
   }

   public static int sweepHeight(int axis, int sizeY) {
      return axis == 1 ? sizeY : Math.max(sizeY, 3);
   }

   public static int stuckBase(double pos, int dir) {
      return dir > 0 ? (int)Math.floor(pos + 1.0E-6) : (int)Math.ceil(pos - 1.0E-6);
   }

   public static String directionKey(int axis, int from, int to) {
      if (axis == 0) {
         return to > from ? "east" : "west";
      } else if (axis == 2) {
         return to > from ? "south" : "north";
      } else {
         return to > from ? "up" : "down";
      }
   }

   public static int along(int axis, int x, int y, int z) {
      return axis == 0 ? x : (axis == 2 ? z : y);
   }
}
