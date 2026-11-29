package com.example.beautifuldecor.browser.js;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

final class NumFmt {
   private static final String DIGITS = "0123456789abcdefghijklmnopqrstuvwxyz";

   private NumFmt() {
   }

   static String toString(double d) {
      if (d != d) {
         return "NaN";
      } else if (d == 0.0) {
         return "0";
      } else if (Double.isInfinite(d)) {
         return d > 0.0 ? "Infinity" : "-Infinity";
      } else if (d == Math.rint(d) && Math.abs(d) < 1.0E15) {
         return Long.toString((long)d);
      } else {
         boolean neg = d < 0.0;
         double a = Math.abs(d);
         String s = Double.toString(a);
         int e = s.indexOf(69);
         int exp = 0;
         String m = s;
         if (e >= 0) {
            exp = Integer.parseInt(s.substring(e + 1));
            m = s.substring(0, e);
         }

         int dot = m.indexOf(46);
         String all;
         int n;
         if (dot < 0) {
            all = m;
            n = m.length() + exp;
         } else {
            all = m.substring(0, dot) + m.substring(dot + 1);
            n = dot + exp;
         }

         int lead;
         for (lead = 0; lead < all.length() - 1 && all.charAt(lead) == '0'; n--) {
            lead++;
         }

         all = all.substring(lead);
         int end = all.length();

         while (end > 1 && all.charAt(end - 1) == '0') {
            end--;
         }

         all = all.substring(0, end);
         BigDecimal exact = null;

         for (int k = all.length() - 1; k >= 1; k--) {
            if (exact == null) {
               exact = new BigDecimal(a);
            }

            BigDecimal r = exact.round(new MathContext(k, RoundingMode.HALF_EVEN));
            if (r.doubleValue() != a) {
               break;
            }

            String u = r.unscaledValue().toString();
            int ue = u.length();

            while (ue > 1 && u.charAt(ue - 1) == '0') {
               ue--;
            }

            all = u.substring(0, ue);
            n = r.precision() - r.scale();
         }

         String body = layout(all, n);
         return neg ? "-" + body : body;
      }
   }

   private static String layout(String digits, int n) {
      int k = digits.length();
      StringBuilder sb = new StringBuilder();
      if (k <= n && n <= 21) {
         sb.append(digits);

         for (int i = 0; i < n - k; i++) {
            sb.append('0');
         }
      } else if (0 < n && n <= 21) {
         sb.append(digits, 0, n).append('.').append(digits, n, k);
      } else if (-6 < n && n <= 0) {
         sb.append("0.");

         for (int i = 0; i < -n; i++) {
            sb.append('0');
         }

         sb.append(digits);
      } else {
         int e = n - 1;
         sb.append(digits.charAt(0));
         if (k > 1) {
            sb.append('.').append(digits, 1, k);
         }

         sb.append('e').append((char)(e < 0 ? '-' : '+')).append(Math.abs(e));
      }

      return sb.toString();
   }

   static String toRadix(double value, int radix) {
      if (value != value) {
         return "NaN";
      } else if (value == 0.0) {
         return "0";
      } else if (Double.isInfinite(value)) {
         return value > 0.0 ? "Infinity" : "-Infinity";
      } else {
         boolean neg = value < 0.0;
         double v = Math.abs(value);
         double integer = Math.floor(v);
         double fraction = v - integer;
         double delta = 0.5 * (Math.nextUp(v) - v);
         delta = Math.max(Math.nextUp(0.0), delta);
         StringBuilder frac = new StringBuilder();
         if (fraction >= delta) {
            label76:
            do {
               fraction *= radix;
               delta *= radix;
               int digit = (int)fraction;
               frac.append("0123456789abcdefghijklmnopqrstuvwxyz".charAt(digit));
               fraction -= digit;
               if ((fraction > 0.5 || fraction == 0.5 && (digit & 1) != 0) && fraction + delta > 1.0) {
                  while (frac.length() != 0) {
                     char c = frac.charAt(frac.length() - 1);
                     frac.setLength(frac.length() - 1);
                     int dg = c > '9' ? c - 'a' + 10 : c - '0';
                     if (dg + 1 < radix) {
                        frac.append("0123456789abcdefghijklmnopqrstuvwxyz".charAt(dg + 1));
                        break label76;
                     }
                  }

                  integer++;
                  break;
               }
            } while (fraction >= delta);
         }

         StringBuilder ip = new StringBuilder();

         while (integer / radix >= 9.007199254740992E15) {
            integer /= radix;
            ip.append('0');
         }

         do {
            double rem = integer % radix;
            ip.append("0123456789abcdefghijklmnopqrstuvwxyz".charAt((int)rem));
            integer = (integer - rem) / radix;
         } while (integer > 0.0);

         ip.reverse();
         StringBuilder sb = new StringBuilder();
         if (neg) {
            sb.append('-');
         }

         sb.append((CharSequence)ip);
         if (frac.length() > 0) {
            sb.append('.').append((CharSequence)frac);
         }

         return sb.toString();
      }
   }

   static String toFixed(double x, int f) {
      if (x != x) {
         return "NaN";
      } else if (!(Math.abs(x) >= 1.0E21) && !Double.isInfinite(x)) {
         boolean neg = x < 0.0;
         BigDecimal bd = new BigDecimal(Math.abs(x)).setScale(f, RoundingMode.HALF_UP);
         String s = bd.toPlainString();
         return neg ? "-" + s : s;
      } else {
         return toString(x);
      }
   }

   static String toPrecision(double x, int p) {
      if (x == x && !Double.isInfinite(x)) {
         boolean neg = x < 0.0;
         double a = Math.abs(x);
         String digits;
         int e;
         if (a == 0.0) {
            digits = "0".repeat(p);
            e = 0;
         } else {
            BigDecimal bd = new BigDecimal(a).round(new MathContext(p, RoundingMode.HALF_UP));
            digits = bd.unscaledValue().toString();
            e = bd.precision() - bd.scale() - 1;
            if (digits.length() < p) {
               digits = digits + "0".repeat(p - digits.length());
            } else if (digits.length() > p) {
               digits = digits.substring(0, p);
            }
         }

         StringBuilder sb = new StringBuilder();
         if (neg) {
            sb.append('-');
         }

         if (e < -6 || e >= p) {
            sb.append(digits.charAt(0));
            if (p > 1) {
               sb.append('.').append(digits, 1, p);
            }

            sb.append('e').append((char)(e < 0 ? '-' : '+')).append(Math.abs(e));
         } else if (e == p - 1) {
            sb.append(digits);
         } else if (e >= 0) {
            sb.append(digits, 0, e + 1).append('.').append(digits, e + 1, p);
         } else {
            sb.append("0.");

            for (int i = 0; i < -(e + 1); i++) {
               sb.append('0');
            }

            sb.append(digits);
         }

         return sb.toString();
      } else {
         return toString(x);
      }
   }

   static String toExponential(double x, int f) {
      if (x == x && !Double.isInfinite(x)) {
         boolean neg = x < 0.0;
         double a = Math.abs(x);
         String digits;
         int e;
         if (a == 0.0) {
            digits = "0".repeat(Math.max(f, 0) + 1);
            e = 0;
         } else if (f < 0) {
            String s = toString(a);
            BigDecimal bd = new BigDecimal(s);
            String u = bd.unscaledValue().toString();
            e = bd.precision() - bd.scale() - 1;
            int end = u.length();

            while (end > 1 && u.charAt(end - 1) == '0') {
               end--;
            }

            digits = u.substring(0, end);
         } else {
            BigDecimal bd = new BigDecimal(a).round(new MathContext(f + 1, RoundingMode.HALF_UP));
            digits = bd.unscaledValue().toString();
            e = bd.precision() - bd.scale() - 1;
            if (digits.length() < f + 1) {
               digits = digits + "0".repeat(f + 1 - digits.length());
            } else if (digits.length() > f + 1) {
               digits = digits.substring(0, f + 1);
            }
         }

         StringBuilder sb = new StringBuilder();
         if (neg) {
            sb.append('-');
         }

         sb.append(digits.charAt(0));
         if (digits.length() > 1) {
            sb.append('.').append(digits, 1, digits.length());
         }

         sb.append('e').append((char)(e < 0 ? '-' : '+')).append(Math.abs(e));
         return sb.toString();
      } else {
         return toString(x);
      }
   }

   static String localeString(double x, int minFrac, int maxFrac, boolean grouping) {
      if (x != x) {
         return "NaN";
      } else if (Double.isInfinite(x)) {
         return x > 0.0 ? "∞" : "-∞";
      } else {
         boolean neg = x < 0.0 || x == 0.0 && 1.0 / x < 0.0;
         BigDecimal bd = new BigDecimal(toString(Math.abs(x))).setScale(maxFrac, RoundingMode.HALF_UP);
         String plain = bd.toPlainString();
         String ip = plain;
         String fp = "";
         int dot = plain.indexOf(46);
         if (dot >= 0) {
            ip = plain.substring(0, dot);
            fp = plain.substring(dot + 1);
         }

         int end = fp.length();

         while (end > minFrac && fp.charAt(end - 1) == '0') {
            end--;
         }

         fp = fp.substring(0, end);
         StringBuilder sb = new StringBuilder();
         if (grouping) {
            for (int i = 0; i < ip.length(); i++) {
               if (i > 0 && (ip.length() - i) % 3 == 0) {
                  sb.append(',');
               }

               sb.append(ip.charAt(i));
            }
         } else {
            sb.append(ip);
         }

         if (!fp.isEmpty()) {
            sb.append('.').append(fp);
         }

         boolean zero = bd.signum() == 0;
         return neg && !zero ? "-" + sb : (neg && x < 0.0 ? "-" + sb : sb.toString());
      }
   }

   static boolean isWs(char c) {
      return c == ' '
         || c == '\t'
         || c == '\n'
         || c == '\r'
         || c == 11
         || c == '\f'
         || c == 160
         || c == '\ufeff'
         || c == 5760
         || c >= 8192 && c <= 8202
         || c == 8232
         || c == 8233
         || c == 8239
         || c == 8287
         || c == 12288;
   }

   static String trim(String s) {
      int a = 0;
      int b = s.length();

      while (a < b && isWs(s.charAt(a))) {
         a++;
      }

      while (b > a && isWs(s.charAt(b - 1))) {
         b--;
      }

      return s.substring(a, b);
   }

   static double parse(String raw) {
      String s = trim(raw);
      if (s.isEmpty()) {
         return 0.0;
      } else {
         if (s.length() > 2 && s.charAt(0) == '0') {
            char c = s.charAt(1);
            int radix = c == 'x' || c == 'X' ? 16 : (c == 'o' || c == 'O' ? 8 : (c != 'b' && c != 'B' ? 0 : 2));
            if (radix != 0) {
               double v = 0.0;

               for (int i = 2; i < s.length(); i++) {
                  int dg = Character.digit(s.charAt(i), radix);
                  if (dg < 0) {
                     return 0.0 / 0.0;
                  }

                  v = v * radix + dg;
               }

               return v;
            }
         }

         int end = decimalPrefix(s, 0);
         return end != s.length() ? 0.0 / 0.0 : decimalValue(s);
      }
   }

   private static double decimalValue(String s) {
      if (s.endsWith("Infinity")) {
         return s.charAt(0) == '-' ? -1.0 / 0.0 : 1.0 / 0.0;
      } else {
         return Double.parseDouble(s);
      }
   }

   static int decimalPrefix(String s, int from) {
      int i = from;
      int n = s.length();
      if (from < n && (s.charAt(from) == '+' || s.charAt(from) == '-')) {
         i = from + 1;
      }

      if (s.startsWith("Infinity", i)) {
         return i + 8;
      } else {
         int digits;
         for (digits = 0; i < n && s.charAt(i) >= '0' && s.charAt(i) <= '9'; digits++) {
            i++;
         }

         if (i < n && s.charAt(i) == '.') {
            int j = i + 1;

            int fd;
            for (fd = 0; j < n && s.charAt(j) >= '0' && s.charAt(j) <= '9'; fd++) {
               j++;
            }

            if (digits > 0 || fd > 0) {
               i = j;
               digits += fd;
            }
         }

         if (digits == 0) {
            return from;
         } else {
            if (i < n && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
               int j = i + 1;
               if (j < n && (s.charAt(j) == '+' || s.charAt(j) == '-')) {
                  j++;
               }

               int ed;
               for (ed = 0; j < n && s.charAt(j) >= '0' && s.charAt(j) <= '9'; ed++) {
                  j++;
               }

               if (ed > 0) {
                  i = j;
               }
            }

            return i;
         }
      }
   }

   static double parseFloat(String raw) {
      String s = trim(raw);
      int end = decimalPrefix(s, 0);
      return end == 0 ? 0.0 / 0.0 : decimalValue(s.substring(0, end));
   }

   static double parseInt(String raw, int radix) {
      String s = trim(raw);
      int i = 0;
      boolean neg = false;
      if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
         neg = s.charAt(i) == '-';
         i++;
      }

      boolean strip = true;
      if (radix != 0) {
         if (radix < 2 || radix > 36) {
            return 0.0 / 0.0;
         }

         if (radix != 16) {
            strip = false;
         }
      } else {
         radix = 10;
      }

      if (strip && i + 1 < s.length() && s.charAt(i) == '0' && (s.charAt(i + 1) == 'x' || s.charAt(i + 1) == 'X')) {
         i += 2;
         radix = 16;
      }

      int start = i;

      double v;
      for (v = 0.0; i < s.length(); i++) {
         int dg = Character.digit(s.charAt(i), radix);
         if (dg < 0 || s.charAt(i) > 127) {
            break;
         }

         v = v * radix + dg;
      }

      if (i == start) {
         return 0.0 / 0.0;
      } else {
         if (radix == 10 && i - start > 15) {
            v = Double.parseDouble(s.substring(start, i));
         }

         return neg ? -v : v;
      }
   }
}
