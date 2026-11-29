package com.example.beautifuldecor.entity;

public final class RailPath {
   public static final double RAIL_TOP = 0.25;

   private RailPath() {
   }

   public static float yawOf(double dx, double dz) {
      return (float)Math.toDegrees(Math.atan2(-dx, dz));
   }

   public static final class Cursor {
      public int x;
      public int y;
      public int z;
      public RailPath.Piece shape;
      public double s;
      public int dir = 1;

      public Cursor(int x, int y, int z, RailPath.Piece shape, double s, int dir) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.shape = shape;
         this.s = s;
         this.dir = dir;
      }

      public RailPath.Cursor copy() {
         return new RailPath.Cursor(this.x, this.y, this.z, this.shape, this.s, this.dir);
      }

      public double advance(double dist, RailPath.Lookup lookup) {
         if (dist == 0.0) {
            return 0.0;
         } else {
            double sign = dist > 0.0 ? 1.0 : -1.0;
            double left = Math.abs(dist);
            double moved = 0.0;

            for (int guard = 0; guard < 200 && left > 1.0E-9; guard++) {
               double motion = this.dir * sign;
               double toEnd = motion > 0.0 ? this.shape.length() - this.s : this.s;
               if (left <= toEnd) {
                  this.s += motion * left;
                  moved += left;
                  left = 0.0;
                  break;
               }

               RailPath.Side side = motion > 0.0 ? this.shape.sideB() : this.shape.sideA();
               int height = motion > 0.0 ? this.shape.hB() : this.shape.hA();
               double along = this.shape.alongAt(motion > 0.0 ? 1 : 0);
               int nx = this.x + side.dx;
               int nz = this.z + side.dz;
               RailPath.Side entry = side.opposite();
               boolean found = false;

               for (int k = 0; k < 2 && !found; k++) {
                  int ny = this.y + height - k;
                  int need = k == 0 ? 0 : 1;
                  RailPath.Piece next = lookup.shapeAt(nx, ny, nz);
                  if (next != null) {
                     int end = next.endAt(entry, need, along);
                     if (end >= 0) {
                        moved += toEnd;
                        left -= toEnd;
                        this.x = nx;
                        this.y = ny;
                        this.z = nz;
                        this.shape = next;
                        this.s = end == 0 ? 0.0 : next.length();
                        int motionNew = end == 0 ? 1 : -1;
                        this.dir = (int)(motionNew * sign);
                        found = true;
                     }
                  }
               }

               if (!found) {
                  this.s = motion > 0.0 ? this.shape.length() : 0.0;
                  moved += toEnd;
                  left = 0.0;
                  return sign * Math.min(Math.abs(moved), Math.abs(dist));
               }
            }

            return sign * moved;
         }
      }

      public void worldPoint(double[] out) {
         this.shape.point(this.s, out);
         out[0] += this.x;
         out[1] += this.y + 0.25;
         out[2] += this.z;
      }

      public double slope() {
         return this.dir * this.shape.slopeAB();
      }
   }

   public interface Lookup {
      RailPath.Piece shapeAt(int var1, int var2, int var3);
   }

   public interface Piece {
      RailPath.Side sideA();

      int hA();

      RailPath.Side sideB();

      int hB();

      double length();

      void point(double var1, double[] var3);

      void tangent(double var1, double[] var3);

      double slopeAB();

      double alongAt(int var1);

      int endAt(RailPath.Side var1, int var2, double var3);
   }

   public static enum Shape implements RailPath.Piece {
      NORTH_SOUTH(RailPath.Side.NORTH, 0, RailPath.Side.SOUTH, 0, false),
      EAST_WEST(RailPath.Side.WEST, 0, RailPath.Side.EAST, 0, false),
      ASCENDING_EAST(RailPath.Side.WEST, 0, RailPath.Side.EAST, 1, false),
      ASCENDING_WEST(RailPath.Side.EAST, 0, RailPath.Side.WEST, 1, false),
      ASCENDING_NORTH(RailPath.Side.SOUTH, 0, RailPath.Side.NORTH, 1, false),
      ASCENDING_SOUTH(RailPath.Side.NORTH, 0, RailPath.Side.SOUTH, 1, false),
      SOUTH_EAST(RailPath.Side.SOUTH, 0, RailPath.Side.EAST, 0, true),
      SOUTH_WEST(RailPath.Side.SOUTH, 0, RailPath.Side.WEST, 0, true),
      NORTH_WEST(RailPath.Side.NORTH, 0, RailPath.Side.WEST, 0, true),
      NORTH_EAST(RailPath.Side.NORTH, 0, RailPath.Side.EAST, 0, true);

      public final RailPath.Side sideA;
      public final int hA;
      public final RailPath.Side sideB;
      public final int hB;
      public final boolean curve;
      private final double length;
      private final double cx;
      private final double cz;
      private final double uax;
      private final double uaz;
      private final double ubx;
      private final double ubz;

      private Shape(RailPath.Side a, int hA, RailPath.Side b, int hB, boolean curve) {
         this.sideA = a;
         this.hA = hA;
         this.sideB = b;
         this.hB = hB;
         this.curve = curve;
         if (curve) {
            this.length = 0.7853981633974483;
            this.cx = b.mx;
            this.cz = a.mz;
            this.uax = (a.mx - this.cx) / 0.5;
            this.uaz = (a.mz - this.cz) / 0.5;
            this.ubx = (b.mx - this.cx) / 0.5;
            this.ubz = (b.mz - this.cz) / 0.5;
         } else {
            this.length = hA != hB ? Math.sqrt(2.0) : 1.0;
            this.cx = this.cz = this.uax = this.uaz = this.ubx = this.ubz = 0.0;
         }
      }

      @Override
      public RailPath.Side sideA() {
         return this.sideA;
      }

      @Override
      public int hA() {
         return this.hA;
      }

      @Override
      public RailPath.Side sideB() {
         return this.sideB;
      }

      @Override
      public int hB() {
         return this.hB;
      }

      @Override
      public double alongAt(int end) {
         return 0.5;
      }

      @Override
      public int endAt(RailPath.Side side, int height, double along) {
         return Math.abs(along - 0.5) < 1.0E-4 ? this.endAt(side, height) : -1;
      }

      @Override
      public double length() {
         return this.length;
      }

      public boolean ascending() {
         return this.hA != this.hB;
      }

      @Override
      public void point(double s, double[] out) {
         double c = Math.max(0.0, Math.min(this.length, s));
         if (this.curve) {
            double phi = c / 0.5;
            out[0] = this.cx + 0.5 * (this.uax * Math.cos(phi) + this.ubx * Math.sin(phi));
            out[1] = 0.0;
            out[2] = this.cz + 0.5 * (this.uaz * Math.cos(phi) + this.ubz * Math.sin(phi));
         } else {
            double t = c / this.length;
            out[0] = this.sideA.mx + (this.sideB.mx - this.sideA.mx) * t;
            out[1] = this.hA + (this.hB - this.hA) * t;
            out[2] = this.sideA.mz + (this.sideB.mz - this.sideA.mz) * t;
         }
      }

      @Override
      public void tangent(double s, double[] out) {
         if (this.curve) {
            double phi = Math.max(0.0, Math.min(this.length, s)) / 0.5;
            out[0] = -this.uax * Math.sin(phi) + this.ubx * Math.cos(phi);
            out[1] = -this.uaz * Math.sin(phi) + this.ubz * Math.cos(phi);
         } else {
            double dx = this.sideB.mx - this.sideA.mx;
            double dz = this.sideB.mz - this.sideA.mz;
            double n = Math.sqrt(dx * dx + dz * dz);
            out[0] = dx / n;
            out[1] = dz / n;
         }
      }

      @Override
      public double slopeAB() {
         return this.ascending() ? (this.hB - this.hA) / this.length : 0.0;
      }

      public int endAt(RailPath.Side side, int height) {
         if (this.sideA == side && this.hA == height) {
            return 0;
         } else {
            return this.sideB == side && this.hB == height ? 1 : -1;
         }
      }
   }

   public static enum Side {
      NORTH(0, -1, 0.5, 0.0),
      EAST(1, 0, 1.0, 0.5),
      SOUTH(0, 1, 0.5, 1.0),
      WEST(-1, 0, 0.0, 0.5);

      public final int dx;
      public final int dz;
      public final double mx;
      public final double mz;

      private Side(int dx, int dz, double mx, double mz) {
         this.dx = dx;
         this.dz = dz;
         this.mx = mx;
         this.mz = mz;
      }

      public RailPath.Side opposite() {
         return switch (this) {
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case EAST -> WEST;
            default -> EAST;
         };
      }
   }
}
