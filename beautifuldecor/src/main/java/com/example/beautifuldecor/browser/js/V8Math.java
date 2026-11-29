package com.example.beautifuldecor.browser.js;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

final class V8Math {
   private static final double LG1 = 0.6666666666666735;
   private static final double LG2 = 0.3999999999940942;
   private static final double LG3 = 0.2857142874366239;
   private static final double LG4 = 0.22222198432149784;
   private static final double LG5 = 0.1818357216161805;
   private static final double LG6 = 0.15313837699209373;
   private static final double LG7 = 0.14798198605116586;
   private static final double LN2 = 0.6931471805599453;
   private static final MathContext MC = new MathContext(64);
   private static final BigDecimal BD_LN2 = new BigDecimal(
      "0.693147180559945309417232121458176568075500134360255254120680009493393621969694715605863326996418687"
   );
   private static final BigDecimal BD_TWO = BigDecimal.valueOf(2L);

   private V8Math() {
   }

   private static int hi(double x) {
      return (int)(Double.doubleToRawLongBits(x) >>> 32);
   }

   private static int lo(double x) {
      return (int)Double.doubleToRawLongBits(x);
   }

   static double exp(double x) {
      return x == 1.0 ? 2.718281828459045 : StrictMath.exp(x);
   }

   static double cosh(double x) {
      int ix = hi(x) & 2147483647;
      if (ix < 1071001155) {
         double t = StrictMath.expm1(Math.abs(x));
         double w = 1.0 + t;
         return ix < 1015021568 ? w : 1.0 + t * t / (w + w);
      } else if (ix < 1077280768) {
         double t = exp(Math.abs(x));
         return 0.5 * t + 0.5 / t;
      } else if (ix < 1082535490) {
         return 0.5 * exp(Math.abs(x));
      } else if (Math.abs(x) <= 710.4758600739439) {
         double w = exp(0.5 * Math.abs(x));
         double t = 0.5 * w;
         return t * w;
      } else {
         return ix >= 2146435072 ? x * x : 1.0 / 0.0;
      }
   }

   static double sinh(double x) {
      double h = x < 0.0 ? -0.5 : 0.5;
      double ax = Math.abs(x);
      if (ax < 22.0) {
         if (ax < 3.725290298461914E-9) {
            return x;
         } else {
            double t = StrictMath.expm1(ax);
            return ax < 1.0 ? h * (2.0 * t - t * t / (t + 1.0)) : h * (t + t / (t + 1.0));
         }
      } else if (ax < 709.7822265625) {
         return h * exp(ax);
      } else if (ax <= 710.4758600739439) {
         double w = exp(0.5 * ax);
         double t = h * w;
         return t * w;
      } else {
         return x * 1.0E307;
      }
   }

   static double acosh(double x) {
      int hx = hi(x);
      int lx = lo(x);
      if (hx < 1072693248) {
         return 0.0 / 0.0;
      } else if (hx >= 1102053376) {
         return hx >= 2146435072 ? x + x : StrictMath.log(x) + 0.6931471805599453;
      } else if ((hx - 1072693248 | lx) == 0) {
         return 0.0;
      } else if (hx > 1073741824) {
         double t = x * x;
         return StrictMath.log(2.0 * x - 1.0 / (x + Math.sqrt(t - 1.0)));
      } else {
         double t = x - 1.0;
         return StrictMath.log1p(t + Math.sqrt(2.0 * t + t * t));
      }
   }

   static double asinh(double x) {
      int hx = hi(x);
      int ix = hx & 2147483647;
      if (ix >= 2146435072) {
         return x + x;
      } else if (ix < 1043333120) {
         return x;
      } else {
         double w;
         if (ix > 1102053376) {
            w = StrictMath.log(Math.abs(x)) + 0.6931471805599453;
         } else if (ix > 1073741824) {
            double t = Math.abs(x);
            w = StrictMath.log(2.0 * t + 1.0 / (Math.sqrt(x * x + 1.0) + t));
         } else {
            double t = x * x;
            w = StrictMath.log1p(Math.abs(x) + t / (1.0 + Math.sqrt(1.0 + t)));
         }

         return hx > 0 ? w : -w;
      }
   }

   static double atanh(double x) {
      int hx = hi(x);
      int lx = lo(x);
      int ix = hx & 2147483647;
      if ((ix | (lx | -lx) >>> 31) > 1072693248) {
         return 0.0 / 0.0;
      } else if (ix == 1072693248) {
         return x / 0.0;
      } else if (ix < 1043333120) {
         return x;
      } else {
         double ax = Math.abs(x);
         double t;
         if (ix < 1071644672) {
            t = ax + ax;
            t = 0.5 * StrictMath.log1p(t + t * ax / (1.0 - ax));
         } else {
            t = 0.5 * StrictMath.log1p((ax + ax) / (1.0 - ax));
         }

         return hx >= 0 ? t : -t;
      }
   }

   private static double kLog1p(double f) {
      double s = f / (2.0 + f);
      double z = s * s;
      double w = z * z;
      double t1 = w * (0.3999999999940942 + w * (0.22222198432149784 + w * 0.15313837699209373));
      double t2 = z * (0.6666666666666735 + w * (0.2857142874366239 + w * (0.1818357216161805 + w * 0.14798198605116586)));
      double r = t2 + t1;
      double hfsq = 0.5 * f * f;
      return s * (hfsq + r);
   }

   static double log2(double x0) {
      double two54 = 1.8014398509481984E16;
      double ivln2hi = 1.4426950407214463;
      double ivln2lo = 1.6751713164886512E-10;
      double x = x0;
      int hx = hi(x0);
      int lx = lo(x0);
      int k = 0;
      if (hx < 1048576) {
         if ((hx & 2147483647 | lx) == 0) {
            return -1.0 / 0.0;
         }

         if (hx < 0) {
            return 0.0 / 0.0;
         }

         k -= 54;
         x = x0 * two54;
         hx = hi(x);
      }

      if (hx >= 2146435072) {
         return x + x;
      } else if (hx == 1072693248 && lx == 0) {
         return 0.0;
      } else {
         k += (hx >> 20) - 1023;
         hx &= 1048575;
         int i = hx + 614244 & 1048576;
         long bits = Double.doubleToRawLongBits(x);
         bits = (long)(hx | i ^ 1072693248) << 32 | bits & 4294967295L;
         x = Double.longBitsToDouble(bits);
         k += i >> 20;
         double y = k;
         double f = x - 1.0;
         double hfsq = 0.5 * f * f;
         double r = kLog1p(f);
         double h = f - hfsq;
         h = Double.longBitsToDouble(Double.doubleToRawLongBits(h) & -4294967296L);
         double l = f - h - hfsq + r;
         double valHi = h * ivln2hi;
         double valLo = (l + h) * ivln2lo + l * ivln2hi;
         double w = y + valHi;
         valLo += y - w + valHi;
         return valLo + w;
      }
   }

   static double cbrt(double x) {
      int b1 = 715094163;
      int b2 = 696219795;
      double p0 = 1.87595182427177;
      double p1 = -1.8849797954337717;
      double p2 = 1.6214297201053545;
      double p3 = -0.758397934778766;
      double p4 = 0.14599619288661245;
      int hx = hi(x);
      int low = lo(x);
      int sign = hx & -2147483648;
      hx ^= sign;
      if (hx >= 2146435072) {
         return x + x;
      } else {
         double t;
         if (hx < 1048576) {
            if ((hx | low) == 0) {
               return x;
            }

            t = Double.longBitsToDouble(4850376798678024192L);
            t *= x;
            int high = hi(t);
            t = Double.longBitsToDouble((long)(sign | (high & 2147483647) / 3 + 696219795) << 32);
         } else {
            t = Double.longBitsToDouble((long)(sign | hx / 3 + 715094163) << 32);
         }

         double r = t * t * (t / x);
         t *= 1.87595182427177 + r * (-1.8849797954337717 + r * 1.6214297201053545) + r * r * r * (-0.758397934778766 + r * 0.14599619288661245);
         long bits = Double.doubleToRawLongBits(t);
         bits = bits + 2147483648L & -1073741824L;
         t = Double.longBitsToDouble(bits);
         double s = t * t;
         r = x / s;
         double w = t + t;
         r = (r - t) / (w + r);
         return t + t * r;
      }
   }

   static double hypot(double[] v) {
      boolean nan = false;
      double max = 0.0;

      for (double d : v) {
         if (Double.isInfinite(d)) {
            return 1.0 / 0.0;
         }

         if (Double.isNaN(d)) {
            nan = true;
         } else {
            max = Math.max(max, Math.abs(d));
         }
      }

      if (nan) {
         return 0.0 / 0.0;
      } else if (max == 0.0) {
         return 0.0;
      } else {
         double sum = 0.0;
         double comp = 0.0;

         for (double d : v) {
            double n = Math.abs(d) / max;
            double summand = n * n - comp;
            double prelim = sum + summand;
            comp = prelim - sum - summand;
            sum = prelim;
         }

         return Math.sqrt(sum) * max;
      }
   }

   private static BigDecimal ln(double x) {
      int e = Math.getExponent(x);
      if (e < -1022) {
         x *= 1.8014398509481984E16;
         e = Math.getExponent(x) - 54;
      }

      double m = Math.scalb(x, -Math.getExponent(x));
      int ex = e;
      if (m > 1.4142135623730951) {
         m /= 2.0;
         ex = e + 1;
      }

      BigDecimal bm = new BigDecimal(m);
      BigDecimal z = bm.subtract(BigDecimal.ONE).divide(bm.add(BigDecimal.ONE), MC);
      BigDecimal z2 = z.multiply(z, MC);
      BigDecimal term = z;
      BigDecimal sum = z;
      BigDecimal eps = new BigDecimal("1e-62");

      for (int k = 1; k < 200; k++) {
         term = term.multiply(z2, MC);
         BigDecimal add = term.divide(BigDecimal.valueOf(2L * k + 1L), MC);
         sum = sum.add(add, MC);
         if (add.abs().compareTo(eps) < 0) {
            break;
         }
      }

      return sum.multiply(BD_TWO, MC).add(BD_LN2.multiply(BigDecimal.valueOf((long)ex), MC), MC);
   }

   private static double expScaled(BigDecimal t, int[] k2) {
      BigDecimal kq = t.divide(BD_LN2, MC).setScale(0, RoundingMode.HALF_EVEN);
      int k = kq.intValueExact();
      BigDecimal r = t.subtract(BD_LN2.multiply(kq, MC), MC).divide(BigDecimal.valueOf(256L), MC);
      BigDecimal term = BigDecimal.ONE;
      BigDecimal sum = BigDecimal.ONE;
      BigDecimal eps = new BigDecimal("1e-64");

      for (int n = 1; n < 60; n++) {
         term = term.multiply(r, MC).divide(BigDecimal.valueOf((long)n), MC);
         sum = sum.add(term, MC);
         if (term.abs().compareTo(eps) < 0) {
            break;
         }
      }

      for (int i = 0; i < 8; i++) {
         sum = sum.multiply(sum, MC);
      }

      k2[0] = k;
      return sum.doubleValue();
   }

   static double pow(double x, double y) {
      if (y == 0.0) {
         return 1.0;
      } else if (Double.isNaN(x) || Double.isNaN(y)) {
         return 0.0 / 0.0;
      } else if (y == 1.0) {
         return x;
      } else {
         boolean yInt = y == Math.rint(y);
         if (!Double.isInfinite(x) && !Double.isInfinite(y) && x != 0.0 && (!(x < 0.0) || yInt)) {
            if (x < 0.0) {
               double r = pow(-x, y);
               boolean odd = Math.abs(y) < 9.007199254740992E15 && ((long)y & 1L) != 0L;
               return odd ? -r : r;
            } else if (x == 1.0) {
               return 1.0;
            } else if (y == 2.0) {
               return x * x;
            } else if (y == -1.0) {
               return 1.0 / x;
            } else if (y == 0.5) {
               return Math.sqrt(x);
            } else {
               double est = y * StrictMath.log(x);
               if (est > 710.5) {
                  return 1.0 / 0.0;
               } else if (est < -746.0) {
                  return 0.0;
               } else if (yInt && Math.abs(y) <= 64.0) {
                  int n = (int)Math.abs(y);
                  BigDecimal p = new BigDecimal(x).pow(n);
                  if (y < 0.0) {
                     p = BigDecimal.ONE.divide(p, MC);
                  }

                  return p.doubleValue();
               } else {
                  BigDecimal t = ln(x).multiply(new BigDecimal(y), MC);
                  int[] k = new int[1];
                  double m = expScaled(t, k);
                  return Math.scalb(m, k[0]);
               }
            }
         } else {
            return StrictMath.pow(x, y);
         }
      }
   }
}
