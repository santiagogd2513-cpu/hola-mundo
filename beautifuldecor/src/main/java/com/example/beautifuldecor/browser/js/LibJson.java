package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.List;

final class LibJson {
   private LibJson() {
   }

   static Object parse(Realm r, String text) {
      LibJson.Reader rd = new LibJson.Reader(r, text);
      Object v = rd.value(0);
      rd.ws();
      if (rd.p < text.length()) {
         throw Js.syntaxError("Unexpected non-whitespace character after JSON " + rd.loc(rd.p));
      } else {
         return v;
      }
   }

   private static Object revive(Realm r, JsObject holder, String key, JsFunction reviver) {
      Object val = holder.get(key);
      if (val instanceof JsArray arr) {
         for (int i = 0; i < arr.list.size(); i++) {
            String k = Integer.toString(i);
            Object nv = revive(r, arr, k, reviver);
            if (nv == Js.UNDEFINED) {
               arr.deleteOwn(k);
            } else {
               arr.defineOwn(k, new Prop(nv, 7));
            }
         }
      } else if (val instanceof JsObject o) {
         for (Object k : o.ownKeys()) {
            if (k instanceof String ks) {
               Prop p = o.getOwn(ks);
               if (p != null && (p.flags & 2) != 0) {
                  Object nv = revive(r, o, ks, reviver);
                  if (nv == Js.UNDEFINED) {
                     o.deleteOwn(ks);
                  } else {
                     o.defineOwn(ks, new Prop(nv, 7));
                  }
               }
            }
         }
      }

      return reviver.call(holder, new Object[]{key, val});
   }

   static String quote(String s) {
      StringBuilder sb = new StringBuilder(s.length() + 2);
      sb.append('"');

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         switch (c) {
            case '\b':
               sb.append("\\b");
               break;
            case '\t':
               sb.append("\\t");
               break;
            case '\n':
               sb.append("\\n");
               break;
            case '\f':
               sb.append("\\f");
               break;
            case '\r':
               sb.append("\\r");
               break;
            case '"':
               sb.append("\\\"");
               break;
            case '\\':
               sb.append("\\\\");
               break;
            default:
               if (c < ' ') {
                  sb.append(String.format("\\u%04x", Integer.valueOf(c)));
               } else if (Character.isHighSurrogate(c) && i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
                  sb.append(c).append(s.charAt(i + 1));
                  i++;
               } else if (Character.isSurrogate(c)) {
                  sb.append(String.format("\\u%04x", Integer.valueOf(c)));
               } else {
                  sb.append(c);
               }
         }
      }

      return sb.append('"').toString();
   }

   static Object stringify(Realm r, Object value, Object replacer, Object space) {
      LibJson.Writer w = new LibJson.Writer(r);
      if (replacer instanceof JsFunction f) {
         w.replacer = f;
      } else if (replacer instanceof JsArray ra) {
         w.allow = new ArrayList<>();

         for (int i = 0; i < ra.list.size(); i++) {
            Object e = ra.get(Integer.toString(i));
            String k = null;
            if (e instanceof String s) {
               k = s;
            } else if (e instanceof Number) {
               k = Js.toStr(e);
            } else if (e instanceof JsWrapper) {
               k = Js.toStr(e);
            }

            if (k != null && !w.allow.contains(k)) {
               w.allow.add(k);
            }
         }
      }

      Object sp = space;
      if (space instanceof JsWrapper sw) {
         sp = sw.prim instanceof String ? Js.toStr(space) : (sw.prim instanceof Double ? Js.num(Js.toNumber(space)) : space);
      }

      if (sp instanceof Number n) {
         int kx = (int)Math.max(0.0, Math.min(10.0, Js.toInteger(n)));
         w.gap = " ".repeat(kx);
      } else if (sp instanceof String s) {
         w.gap = s.length() > 10 ? s.substring(0, 10) : s;
      }

      JsObject holder = new JsObject(r.objectProto);
      holder.setData("", value);

      String out;
      try {
         out = w.ser(holder, "", value, "");
      } catch (StackOverflowError ignored) {
         throw Js.rangeError("Maximum call stack size exceeded");
      }

      return out == null ? Js.UNDEFINED : out;
   }

   static void install(Realm r) {
      JsObject json = new JsObject(r.objectProto);
      Lib.tag(json, "JSON");
      r.global.setHidden("JSON", json);
      Lib.method(r, json, "parse", 2, (t, a) -> {
         Object v = parse(r, Js.toStr(Js.arg(a, 0)));
         if (Js.arg(a, 1) instanceof JsFunction rev) {
            JsObject holder = new JsObject(r.objectProto);
            holder.setData("", v);
            return revive(r, holder, "", rev);
         } else {
            return v;
         }
      });
      Lib.method(r, json, "stringify", 3, (t, a) -> stringify(r, Js.arg(a, 0), Js.arg(a, 1), Js.arg(a, 2)));
   }

   private static final class Reader {
      final Realm r;
      final String s;
      int p;

      Reader(Realm r, String s) {
         this.r = r;
         this.s = s;
      }

      String loc(int pos) {
         int line = 1;
         int lineStart = 0;

         for (int i = 0; i < pos && i < this.s.length(); i++) {
            char c = this.s.charAt(i);
            if (c == '\n' || c == '\r' && (i + 1 >= this.s.length() || this.s.charAt(i + 1) != '\n')) {
               line++;
               lineStart = i + 1;
            }
         }

         return "at position " + pos + " (line " + line + " column " + (pos - lineStart + 1) + ")";
      }

      JsException errAt(String what, int pos) {
         return Js.syntaxError(what + " in JSON " + this.loc(pos));
      }

      JsException fail() {
         int n = this.s.length();
         if (this.p >= n) {
            return Js.syntaxError("Unexpected end of JSON input");
         } else {
            char c = this.s.charAt(this.p);
            if (c == '"') {
               return this.errAt("Unexpected string", this.p);
            } else if (c != '-' && (c < '0' || c > '9')) {
               if (!this.s.equals("NaN") && !this.s.equals("Infinity") && !this.s.equals("undefined") && !this.s.equals("[object Object]")) {
                  String head = "Unexpected token '" + c + "', ";
                  if (n < 21) {
                     return Js.syntaxError(head + "\"" + this.s + "\" is not valid JSON");
                  } else if (this.p < 10) {
                     return Js.syntaxError(head + "\"" + this.s.substring(0, this.p + 10) + "\"... is not valid JSON");
                  } else {
                     return this.p < n - 10
                        ? Js.syntaxError(head + "...\"" + this.s.substring(this.p - 10, this.p + 10) + "\"... is not valid JSON")
                        : Js.syntaxError(head + "...\"" + this.s.substring(this.p - 10) + "\" is not valid JSON");
                  }
               } else {
                  return Js.syntaxError("\"" + this.s + "\" is not valid JSON");
               }
            } else {
               return this.errAt("Unexpected number", this.p);
            }
         }
      }

      private static int hexDigit(char c) {
         if (c >= '0' && c <= '9') {
            return c - 48;
         } else if (c >= 'a' && c <= 'f') {
            return c - 97 + 10;
         } else {
            return c >= 65 && c <= 70 ? c - 65 + 10 : -1;
         }
      }

      void ws() {
         while (this.p < this.s.length()) {
            char c = this.s.charAt(this.p);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
               this.p++;
               continue;
            }
            break;
         }
      }

      Object value(int depth) {
         if (depth > 2000) {
            throw Js.rangeError("Maximum call stack size exceeded");
         } else {
            this.ws();
            if (this.p >= this.s.length()) {
               throw this.fail();
            } else {
               char c = this.s.charAt(this.p);
               switch (c) {
                  case '"':
                     return this.string();
                  case '[':
                     this.p++;
                     ArrayList<Object> items = new ArrayList<>();
                     this.ws();
                     if (this.p < this.s.length() && this.s.charAt(this.p) == ']') {
                        this.p++;
                        return new JsArray(this.r.arrayProto, items);
                     } else {
                        while (true) {
                           items.add(this.value(depth + 1));
                           this.ws();
                           char d = this.p < this.s.length() ? this.s.charAt(this.p) : 0;
                           if (d != ',') {
                              if (d == ']') {
                                 this.p++;
                                 return new JsArray(this.r.arrayProto, items);
                              }

                              throw this.errAt("Expected ',' or ']' after array element", this.p);
                           }

                           this.p++;
                        }
                     }
                  case 'f':
                     return this.lit("false", Boolean.FALSE);
                  case 'n':
                     return this.lit("null", Js.NULL);
                  case 't':
                     return this.lit("true", Boolean.TRUE);
                  case '{':
                     this.p++;
                     JsObject o = new JsObject(this.r.objectProto);
                     this.ws();
                     if (this.p < this.s.length() && this.s.charAt(this.p) == '}') {
                        this.p++;
                        return o;
                     } else {
                        boolean first = true;

                        while (true) {
                           this.ws();
                           if (this.p < this.s.length() && this.s.charAt(this.p) == '"') {
                              first = false;
                              String k = this.string();
                              this.ws();
                              if (this.p < this.s.length() && this.s.charAt(this.p) == ':') {
                                 this.p++;
                                 Object v = this.value(depth + 1);
                                 o.defineOwn(k, new Prop(v, 7));
                                 this.ws();
                                 char d = this.p < this.s.length() ? this.s.charAt(this.p) : 0;
                                 if (d != ',') {
                                    if (d == '}') {
                                       this.p++;
                                       return o;
                                    }

                                    throw this.errAt("Expected ',' or '}' after property value", this.p);
                                 }

                                 this.p++;
                                 continue;
                              }

                              throw this.errAt("Expected ':' after property name", this.p);
                           }

                           throw this.errAt(first ? "Expected property name or '}'" : "Expected double-quoted property name", this.p);
                        }
                     }
                  default:
                     if (c != '-' && (c < '0' || c > '9')) {
                        throw this.fail();
                     } else {
                        return this.number();
                     }
               }
            }
         }
      }

      Object lit(String word, Object v) {
         for (int i = 0; i < word.length(); i++) {
            if (this.p + i >= this.s.length() || this.s.charAt(this.p + i) != word.charAt(i)) {
               this.p += i;
               throw this.fail();
            }
         }

         this.p = this.p + word.length();
         return v;
      }

      Object number() {
         int start = this.p;
         if (this.s.charAt(this.p) == '-') {
            this.p++;
         }

         char c = this.p < this.s.length() ? this.s.charAt(this.p) : 0;
         if (c == '0') {
            this.p++;
            if (this.p < this.s.length() && this.s.charAt(this.p) >= '0' && this.s.charAt(this.p) <= '9') {
               throw this.errAt("Unexpected number", this.p);
            }
         } else {
            if (c < '1' || c > '9') {
               throw this.errAt("No number after minus sign", this.p);
            }

            while (this.p < this.s.length() && this.s.charAt(this.p) >= '0' && this.s.charAt(this.p) <= '9') {
               this.p++;
            }
         }

         if (this.p < this.s.length() && this.s.charAt(this.p) == '.') {
            this.p++;
            int d = this.p;

            while (this.p < this.s.length() && this.s.charAt(this.p) >= '0' && this.s.charAt(this.p) <= '9') {
               this.p++;
            }

            if (d == this.p) {
               throw this.errAt("Unterminated fractional number", this.p);
            }
         }

         if (this.p < this.s.length() && (this.s.charAt(this.p) == 'e' || this.s.charAt(this.p) == 'E')) {
            this.p++;
            if (this.p < this.s.length() && (this.s.charAt(this.p) == '+' || this.s.charAt(this.p) == '-')) {
               this.p++;
            }

            int d = this.p;

            while (this.p < this.s.length() && this.s.charAt(this.p) >= '0' && this.s.charAt(this.p) <= '9') {
               this.p++;
            }

            if (d == this.p) {
               throw this.errAt("Exponent part is missing a number", this.p);
            }
         }

         return Js.num(Double.parseDouble(this.s.substring(start, this.p)));
      }

      String string() {
         this.p++;
         StringBuilder sb = new StringBuilder();

         while (this.p < this.s.length()) {
            char c = this.s.charAt(this.p++);
            if (c == '"') {
               return sb.toString();
            }

            if (c < ' ') {
               this.p--;
               throw this.errAt("Bad control character in string literal", this.p);
            }

            if (c != '\\') {
               sb.append(c);
            } else {
               if (this.p >= this.s.length()) {
                  throw this.fail();
               }

               char e = this.s.charAt(this.p++);
               switch (e) {
                  case '"':
                     sb.append('"');
                     break;
                  case '/':
                     sb.append('/');
                     break;
                  case '\\':
                     sb.append('\\');
                     break;
                  case 'b':
                     sb.append('\b');
                     break;
                  case 'f':
                     sb.append('\f');
                     break;
                  case 'n':
                     sb.append('\n');
                     break;
                  case 'r':
                     sb.append('\r');
                     break;
                  case 't':
                     sb.append('\t');
                     break;
                  case 'u':
                     int v = 0;

                     for (int i = 0; i < 4; i++) {
                        int d = this.p + i < this.s.length() ? hexDigit(this.s.charAt(this.p + i)) : -1;
                        if (d < 0) {
                           throw this.errAt("Bad Unicode escape", Math.min(this.p + i, this.s.length()));
                        }

                        v = v * 16 + d;
                     }

                     this.p += 4;
                     sb.append((char)v);
                     break;
                  default:
                     this.p--;
                     throw this.errAt("Bad escaped character", this.p);
               }
            }
         }

         throw this.errAt("Unterminated string", this.p);
      }
   }

   private static final class Writer {
      final Realm r;
      JsFunction replacer;
      List<String> allow;
      String gap = "";
      final ArrayList<Object> stack = new ArrayList<>();

      Writer(Realm r) {
         this.r = r;
      }

      String ser(JsObject holder, String key, Object value, String indent) {
         Object v = value;
         if (value instanceof JsObject && Js.getMember(this.r, value, "toJSON") instanceof JsFunction f) {
            v = f.call(value, new Object[]{key});
         }

         if (this.replacer != null) {
            v = this.replacer.call(holder, new Object[]{key, v});
         }

         if (v instanceof JsWrapper w) {
            if (w.prim instanceof Double) {
               v = Js.num(Js.toNumber(v));
            } else if (w.prim instanceof String) {
               v = Js.toStr(v);
            } else if (w.prim instanceof Boolean) {
               v = w.prim;
            }
         }

         if (v == Js.NULL) {
            return "null";
         } else if (v instanceof Boolean b) {
            return b ? "true" : "false";
         } else if (v instanceof String s) {
            return LibJson.quote(s);
         } else if (!(v instanceof Number n)) {
            if (v instanceof JsObject o && !(v instanceof JsFunction)) {
               for (Object s : this.stack) {
                  if (s == o) {
                     throw Js.typeError(
                        "Converting circular structure to JSON\n    --> starting at object with constructor 'Object'\n    --- property '"
                           + key
                           + "' closes the circle"
                     );
                  }
               }

               this.stack.add(o);

               String var20;
               try {
                  var20 = o instanceof JsArray a ? this.array(a, indent) : this.object(o, indent);
               } finally {
                  this.stack.remove(this.stack.size() - 1);
               }

               return var20;
            } else {
               return null;
            }
         } else {
            double d = n.doubleValue();
            return !Double.isNaN(d) && !Double.isInfinite(d) ? Js.numToString(d) : "null";
         }
      }

      String array(JsArray a, String indent) {
         int n = a.list.size();
         if (n == 0) {
            return "[]";
         } else {
            String inner = indent + this.gap;
            StringBuilder sb = new StringBuilder("[");

            for (int i = 0; i < n; i++) {
               if (i > 0) {
                  sb.append(',');
               }

               if (!this.gap.isEmpty()) {
                  sb.append('\n').append(inner);
               }

               Object el = a.get(Integer.toString(i));
               String s = this.ser(a, Integer.toString(i), el, inner);
               sb.append(s == null ? "null" : s);
            }

            if (!this.gap.isEmpty()) {
               sb.append('\n').append(indent);
            }

            return sb.append(']').toString();
         }
      }

      String object(JsObject o, String indent) {
         List<String> keys = new ArrayList<>();
         if (this.allow != null) {
            keys.addAll(this.allow);
         } else {
            for (Object k : o.ownKeys()) {
               if (k instanceof String ks) {
                  Prop p = o.getOwn(ks);
                  if (p != null && (p.flags & 2) != 0) {
                     keys.add(ks);
                  }
               }
            }
         }

         String inner = indent + this.gap;
         StringBuilder sb = new StringBuilder("{");
         boolean any = false;

         for (String kx : keys) {
            String s = this.ser(o, kx, o.get(kx), inner);
            if (s != null) {
               if (any) {
                  sb.append(',');
               }

               any = true;
               if (!this.gap.isEmpty()) {
                  sb.append('\n').append(inner);
               }

               sb.append(LibJson.quote(kx)).append(':');
               if (!this.gap.isEmpty()) {
                  sb.append(' ');
               }

               sb.append(s);
            }
         }

         if (!any) {
            return "{}";
         } else {
            if (!this.gap.isEmpty()) {
               sb.append('\n').append(indent);
            }

            return sb.append('}').toString();
         }
      }
   }
}
