package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Js {
   public static final Object UNDEFINED = new Js.Undefined();
   public static final Object NULL = new Js.Null();
   public static final Object[] EMPTY = new Object[0];
   public static final Double NAN = 0.0 / 0.0;

   private Js() {
   }

   public static Double num(double d) {
      return d;
   }

   public static Object arg(Object[] a, int i) {
      return i < a.length ? a[i] : UNDEFINED;
   }

   public static boolean isNullish(Object v) {
      return v == UNDEFINED || v == NULL;
   }

   public static JsException typeError(String msg) {
      return Realm.cur().error("TypeError", msg);
   }

   public static JsException rangeError(String msg) {
      return Realm.cur().error("RangeError", msg);
   }

   public static JsException referenceError(String msg) {
      return Realm.cur().error("ReferenceError", msg);
   }

   public static JsException syntaxError(String msg) {
      return Realm.cur().error("SyntaxError", msg);
   }

   public static String describeError(Object v) {
      if (v instanceof JsObject o) {
         Object stack = o.get("stack");
         Object name = o.get("name");
         Object msg = o.get("message");
         if (o.hasProperty("message") || o.hasProperty("stack")) {
            String n = name == UNDEFINED ? "Error" : toStr(name);
            String m = msg == UNDEFINED ? "" : toStr(msg);
            if (stack instanceof String && o.getOwn("stack") != null && m.isEmpty() && n.isEmpty()) {
               return (String)stack;
            } else {
               return m.isEmpty() ? n : (n.isEmpty() ? m : n + ": " + m);
            }
         }
      }

      return v instanceof JsSymbol ? v.toString() : toStr(v);
   }

   public static boolean truthy(Object v) {
      if (v instanceof Boolean b) {
         return b;
      } else if (v instanceof Double d) {
         double x = d;
         return x != 0.0 && x == x;
      } else if (v instanceof String s) {
         return !s.isEmpty();
      } else if (v == UNDEFINED || v == NULL) {
         return false;
      } else if (!(v instanceof Number n)) {
         return true;
      } else {
         double x = n.doubleValue();
         return x != 0.0 && x == x;
      }
   }

   public static Object toPrimitive(Object v, String hint) {
      if (v instanceof JsObject o) {
         Object ex = o.get(JsSymbol.TO_PRIMITIVE);
         if (ex == UNDEFINED || ex == NULL) {
            String first = hint.equals("string") ? "toString" : "valueOf";
            String second = hint.equals("string") ? "valueOf" : "toString";
            if (o.get(first) instanceof JsFunction fn) {
               Object r = fn.call(o, EMPTY);
               if (!(r instanceof JsObject)) {
                  return r;
               }
            }

            if (o.get(second) instanceof JsFunction fnx) {
               Object r = fnx.call(o, EMPTY);
               if (!(r instanceof JsObject)) {
                  return r;
               }
            }

            throw typeError("Cannot convert object to primitive value");
         } else if (ex instanceof JsFunction f) {
            Object r = f.call(o, new Object[]{hint});
            if (!(r instanceof JsObject)) {
               return r;
            } else {
               throw typeError("Cannot convert object to primitive value");
            }
         } else {
            throw typeError("Symbol.toPrimitive is not a function");
         }
      } else {
         return v;
      }
   }

   public static double toNumber(Object v) {
      if (v instanceof Double d) {
         return d;
      } else if (v instanceof String s) {
         return NumFmt.parse(s);
      } else if (v instanceof Boolean b) {
         return b ? 1.0 : 0.0;
      } else if (v == UNDEFINED) {
         return 0.0 / 0.0;
      } else if (v == NULL) {
         return 0.0;
      } else if (v instanceof Number n) {
         return n.doubleValue();
      } else if (v instanceof JsSymbol) {
         throw typeError("Cannot convert a Symbol value to a number");
      } else {
         return toNumber(toPrimitive(v, "number"));
      }
   }

   public static String toStr(Object v) {
      if (v instanceof String s) {
         return s;
      } else if (v instanceof Double d) {
         return NumFmt.toString(d);
      } else if (v instanceof Boolean b) {
         return b ? "true" : "false";
      } else if (v == UNDEFINED) {
         return "undefined";
      } else if (v == NULL) {
         return "null";
      } else if (v instanceof Number n) {
         return NumFmt.toString(n.doubleValue());
      } else if (v instanceof JsSymbol) {
         throw typeError("Cannot convert a Symbol value to a string");
      } else {
         return toStr(toPrimitive(v, "string"));
      }
   }

   public static String numToString(double d) {
      return NumFmt.toString(d);
   }

   public static Object toKey(Object v) {
      if (v instanceof String || v instanceof JsSymbol || v instanceof PrivateName) {
         return v;
      } else if (v instanceof Double d) {
         double x = d;
         int i = (int)x;
         return i == x && i >= 0 ? Integer.toString(i) : NumFmt.toString(x);
      } else if (v instanceof JsObject) {
         Object p = toPrimitive(v, "string");
         return p instanceof JsSymbol ? p : toStr(p);
      } else {
         return toStr(v);
      }
   }

   public static JsObject toObject(Realm r, Object v) {
      if (v instanceof JsObject o) {
         return o;
      } else if (v == UNDEFINED || v == NULL) {
         throw typeError("Cannot convert undefined or null to object");
      } else if (v instanceof String) {
         return new JsWrapper(r.stringProto, v);
      } else if (v instanceof Boolean) {
         return new JsWrapper(r.booleanProto, v);
      } else {
         return v instanceof JsSymbol ? new JsWrapper(r.symbolProto, v) : new JsWrapper(r.numberProto, v);
      }
   }

   public static int toInt32(double d) {
      int i = (int)d;
      if (i == d) {
         return i;
      } else if (d == d && !Double.isInfinite(d)) {
         d = d < 0.0 ? Math.ceil(d) : Math.floor(d);
         d %= 4.294967296E9;
         return (int)((long)d);
      } else {
         return 0;
      }
   }

   public static int toInt32(Object v) {
      return toInt32(toNumber(v));
   }

   public static double toUint32(double d) {
      return toInt32(d) & 4294967295L;
   }

   public static double toInteger(Object v) {
      double d = toNumber(v);
      if (d != d) {
         return 0.0;
      } else if (Double.isInfinite(d)) {
         return d;
      } else {
         return d < 0.0 ? Math.ceil(d) : Math.floor(d);
      }
   }

   public static int relIndex(Object v, int len, int dflt) {
      if (v == UNDEFINED) {
         return dflt;
      } else {
         double d = toInteger(v);
         if (d < 0.0) {
            d = Math.max(0.0, len + d);
         } else {
            d = Math.min(d, (double)len);
         }

         return (int)d;
      }
   }

   public static int arrayIndex(String s) {
      int n = s.length();
      if (n != 0 && n <= 10) {
         char c0 = s.charAt(0);
         if (c0 >= '0' && c0 <= '9' && (c0 != '0' || n <= 1)) {
            long v = 0L;

            for (int i = 0; i < n; i++) {
               char c = s.charAt(i);
               if (c < '0' || c > '9') {
                  return -1;
               }

               v = v * 10L + (c - '0');
            }

            return v <= 2147483646L ? (int)v : -1;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   public static String typeOf(Object v) {
      if (v instanceof String) {
         return "string";
      } else if (v instanceof Double || v instanceof Number) {
         return "number";
      } else if (v instanceof Boolean) {
         return "boolean";
      } else if (v == UNDEFINED) {
         return "undefined";
      } else if (v == NULL) {
         return "object";
      } else if (v instanceof JsSymbol) {
         return "symbol";
      } else {
         return v instanceof JsFunction ? "function" : "object";
      }
   }

   public static boolean strictEquals(Object a, Object b) {
      if (a instanceof Double x) {
         return b instanceof Double y && x == y;
      } else if (a == b) {
         return true;
      } else if (a instanceof String x) {
         return b instanceof String y && x.equals(y);
      } else {
         return !(a instanceof Boolean x) ? false : b instanceof Boolean y && x == y;
      }
   }

   public static boolean looseEquals(Object a, Object b) {
      if (!(a instanceof Double) && !(a instanceof String) && !(a instanceof Boolean)
         || !(b instanceof Double) && !(b instanceof String) && !(b instanceof Boolean)) {
         if (a == b) {
            return !(a instanceof Double d && d.isNaN());
         } else {
            boolean an = isNullish(a);
            boolean bn = isNullish(b);
            if (an || bn) {
               return an && bn;
            } else if (a instanceof JsObject && b instanceof JsObject) {
               return false;
            } else if (a instanceof JsObject) {
               return b instanceof JsSymbol ? looseEquals(toPrimitive(a, "default"), b) : looseEquals(toPrimitive(a, "default"), b);
            } else if (b instanceof JsObject) {
               return looseEquals(a, toPrimitive(b, "default"));
            } else {
               return !(a instanceof JsSymbol) && !(b instanceof JsSymbol) ? toNumber(a) == toNumber(b) : false;
            }
         }
      } else {
         return a.getClass() == b.getClass() ? strictEquals(a, b) : toNumber(a) == toNumber(b);
      }
   }

   public static boolean sameValueZero(Object a, Object b) {
      if (a instanceof Double x && b instanceof Double y) {
         double p = x;
         double q = y;
         return p == q || p != p && q != q;
      } else {
         return strictEquals(a, b);
      }
   }

   public static boolean sameValue(Object a, Object b) {
      return a instanceof Double x && b instanceof Double y ? x.equals(y) : strictEquals(a, b);
   }

   public static boolean lt(Object a, Object b) {
      if (a instanceof Double x && b instanceof Double y) {
         return x < y;
      } else {
         a = toPrimitive(a, "number");
         b = toPrimitive(b, "number");
         return a instanceof String x && b instanceof String y ? x.compareTo(y) < 0 : toNumber(a) < toNumber(b);
      }
   }

   public static boolean gt(Object a, Object b) {
      if (a instanceof Double x && b instanceof Double y) {
         return x > y;
      } else {
         a = toPrimitive(a, "number");
         b = toPrimitive(b, "number");
         return a instanceof String x && b instanceof String y ? x.compareTo(y) > 0 : toNumber(a) > toNumber(b);
      }
   }

   public static boolean le(Object a, Object b) {
      if (a instanceof Double x && b instanceof Double y) {
         return x <= y;
      } else {
         a = toPrimitive(a, "number");
         b = toPrimitive(b, "number");
         return a instanceof String x && b instanceof String y ? x.compareTo(y) <= 0 : toNumber(a) <= toNumber(b);
      }
   }

   public static boolean ge(Object a, Object b) {
      if (a instanceof Double x && b instanceof Double y) {
         return x >= y;
      } else {
         a = toPrimitive(a, "number");
         b = toPrimitive(b, "number");
         return a instanceof String x && b instanceof String y ? x.compareTo(y) >= 0 : toNumber(a) >= toNumber(b);
      }
   }

   public static Object add(Object a, Object b) {
      if (a instanceof Double x && b instanceof Double y) {
         return x + y;
      } else if (a instanceof String x && b instanceof String y) {
         return x.concat(y);
      } else {
         a = toPrimitive(a, "default");
         b = toPrimitive(b, "default");
         return !(a instanceof String) && !(b instanceof String) ? toNumber(a) + toNumber(b) : toStr(a).concat(toStr(b));
      }
   }

   private static String keyText(Object key) {
      return key instanceof JsSymbol ? key.toString() : String.valueOf(key);
   }

   static Object privateGet(Object base, PrivateName pn) {
      if (base instanceof JsObject o && o.findProp(pn) != null) {
         return o.get(pn, o);
      } else {
         throw typeError("Cannot read private member " + pn + " from an object whose class did not declare it");
      }
   }

   public static Object getMember(Realm r, Object base, Object key) {
      if (key instanceof PrivateName pn) {
         return privateGet(base, pn);
      } else if (base instanceof JsObject o) {
         if (key instanceof Double d && o instanceof JsArray a) {
            double x = d;
            int i = (int)x;
            if (i == x && i >= 0) {
               return a.getIndex(i);
            }
         }

         return o.get(toKey(key), o);
      } else if (base instanceof String s) {
         if (key instanceof Double dx) {
            double x = dx;
            int i = (int)x;
            if (i == x && i >= 0) {
               return i < s.length() ? String.valueOf(s.charAt(i)) : UNDEFINED;
            }
         }

         Object k = toKey(key);
         if (k instanceof String ks) {
            if (ks.equals("length")) {
               return num(s.length());
            }

            int i = arrayIndex(ks);
            if (i >= 0) {
               return i < s.length() ? String.valueOf(s.charAt(i)) : UNDEFINED;
            }
         }

         return r.stringProto.get(k, base);
      } else if (base != UNDEFINED && base != NULL) {
         Object k = toKey(key);
         if (base instanceof Boolean) {
            return r.booleanProto.get(k, base);
         } else {
            return base instanceof JsSymbol ? r.symbolProto.get(k, base) : r.numberProto.get(k, base);
         }
      } else if (toKey(key) == JsSymbol.ITERATOR) {
         throw typeError((base == NULL ? "object null" : "undefined") + " is not iterable (cannot read property Symbol(Symbol.iterator))");
      } else {
         throw typeError("Cannot read properties of " + base + " (reading '" + keyText(toKey(key)) + "')");
      }
   }

   public static Object getProp(Realm r, Object base, String name) {
      return base instanceof JsObject o ? o.get(name, o) : getMember(r, base, name);
   }

   public static void setMember(Realm r, Object base, Object key, Object value, boolean strict) {
      if (key instanceof PrivateName pn) {
         if (base instanceof JsObject po && po.findProp(pn) != null) {
            po.set(pn, value, po);
         } else {
            throw typeError("Cannot write private member " + pn + " to an object whose class did not declare it");
         }
      } else if (base instanceof JsObject o) {
         if (key instanceof Double d && o instanceof JsArray a) {
            double x = d;
            int i = (int)x;
            if (i == x && i >= 0) {
               if (!a.setIndex(i, value) && strict) {
                  throw typeError("Cannot assign to read only property '" + i + "' of object '[object Array]'");
               }

               return;
            }
         }

         Object k = toKey(key);
         if (!o.set(k, value, o) && strict) {
            throw typeError("Cannot assign to read only property '" + keyText(k) + "' of object '" + objectLabel(o) + "'");
         }
      } else if (base != UNDEFINED && base != NULL) {
         Object k = toKey(key);
         JsObject proto = base instanceof String
            ? r.stringProto
            : (base instanceof Boolean ? r.booleanProto : (base instanceof JsSymbol ? r.symbolProto : r.numberProto));
         Prop p = proto.findProp(k);
         if (p != null && p.accessor && p.setter != null) {
            p.setter.call(base, new Object[]{value});
         } else if (strict) {
            throw typeError("Cannot create property '" + keyText(k) + "' on " + typeOf(base) + " '" + toStr(base) + "'");
         }
      } else {
         throw typeError("Cannot set properties of " + base + " (setting '" + keyText(toKey(key)) + "')");
      }
   }

   static String objectLabel(JsObject o) {
      if (o instanceof JsFunction) {
         return "function";
      } else {
         return o instanceof JsArray ? "[object Array]" : "#<Object>";
      }
   }

   public static boolean deleteMember(Realm r, Object base, Object key, boolean strict) {
      if (base instanceof JsObject o) {
         boolean ok = o.delete(toKey(key));
         if (!ok && strict) {
            throw typeError("Cannot delete property '" + keyText(toKey(key)) + "' of " + objectLabel(o));
         } else {
            return ok;
         }
      } else if (base != UNDEFINED && base != NULL) {
         return true;
      } else {
         throw typeError("Cannot convert undefined or null to object");
      }
   }

   public static boolean hasProperty(Object obj, Object key) {
      if (obj instanceof JsObject o) {
         return o.hasProperty(toKey(key));
      } else {
         throw typeError("Cannot use 'in' operator to search for '" + keyText(toKey(key)) + "' in " + toStr(obj));
      }
   }

   public static Object call(Object f, Object thiz, Object... args) {
      if (f instanceof JsFunction fn) {
         return fn.call(thiz, args);
      } else {
         throw typeError(display(f) + " is not a function");
      }
   }

   public static Object construct(Object f, Object... args) {
      if (f instanceof JsFunction fn && fn.isConstructor()) {
         return fn.construct(args, fn);
      } else {
         throw typeError(display(f) + " is not a constructor");
      }
   }

   public static String display(Object v) {
      if (v instanceof String s) {
         return "\"" + s + "\"";
      } else if (v instanceof JsFunction f) {
         return f.fname.isEmpty() ? "function" : f.fname;
      } else if (v instanceof JsArray) {
         return "[object Array]";
      } else if (v instanceof JsObject) {
         return "#<Object>";
      } else {
         return v instanceof JsSymbol ? v.toString() : toStr(v);
      }
   }

   public static boolean instanceOf(Object v, Object target) {
      if (target instanceof JsObject t) {
         if (t.get(JsSymbol.HAS_INSTANCE) instanceof JsFunction hf) {
            return truthy(hf.call(t, new Object[]{v}));
         } else if (target instanceof JsFunction f) {
            return ordinaryHasInstance(f, v);
         } else {
            throw typeError("Right-hand side of 'instanceof' is not callable");
         }
      } else {
         throw typeError("Right-hand side of 'instanceof' is not an object");
      }
   }

   public static boolean ordinaryHasInstance(JsFunction f, Object v) {
      if (f instanceof BoundFunction b) {
         return instanceOf(v, b.target);
      } else if (v instanceof JsObject o) {
         Object p = f.get("prototype");
         if (p instanceof JsObject proto) {
            for (JsObject x = o.proto; x != null; x = x.proto) {
               if (x == proto) {
                  return true;
               }
            }

            return false;
         } else {
            throw typeError("Function has non-object prototype '" + display(p) + "' in instanceof check");
         }
      } else {
         return false;
      }
   }

   private static String notIterableLibrary(Object v) {
      String t;
      if (v == UNDEFINED) {
         t = "undefined";
      } else if (v == NULL) {
         t = "object null";
      } else if (v instanceof JsFunction) {
         t = "function";
      } else if (v instanceof JsObject) {
         t = "object";
      } else {
         t = typeOf(v) + " " + display(v);
      }

      return t + " is not iterable (cannot read property Symbol(Symbol.iterator))";
   }

   public static IterRec iterate(Object iterable) {
      return iterate(iterable, null);
   }

   public static IterRec iterate(Object iterable, String label) {
      Realm r = Realm.cur();
      if (iterable instanceof JsArray a && a.get(JsSymbol.ITERATOR) == r.arrayValues) {
         return new IterRec() {
            private int i;

            @Override
            public Object next() {
               return this.i >= a.list.size() ? DONE : a.getIndex(this.i++);
            }
         };
      } else if (iterable instanceof String s) {
         return new IterRec() {
            private int i;

            @Override
            public Object next() {
               if (this.i >= s.length()) {
                  return DONE;
               } else {
                  int cp = s.codePointAt(this.i);
                  int n = Character.charCount(cp);
                  String out = s.substring(this.i, this.i + n);
                  this.i += n;
                  return out;
               }
            }
         };
      } else if (isNullish(iterable)) {
         throw typeError(label != null ? label + " is not iterable" : notIterableLibrary(iterable));
      } else if (getMember(r, iterable, JsSymbol.ITERATOR) instanceof JsFunction mf) {
         if (mf.call(iterable, EMPTY) instanceof JsObject io) {
            final Object next = io.get("next");
            return new IterRec() {
               private boolean done;

               @Override
               public Object next() {
                  if (this.done) {
                     return DONE;
                  } else {
                     Object res;
                     try {
                        res = Js.call(next, io);
                     } catch (RuntimeException var3) {
                        this.done = true;
                        throw var3;
                     }

                     if (res instanceof JsObject ro) {
                        if (Js.truthy(ro.get("done"))) {
                           this.done = true;
                           return DONE;
                        } else {
                           return ro.get("value");
                        }
                     } else {
                        this.done = true;
                        throw Js.typeError("Iterator result " + Js.display(res) + " is not an object");
                     }
                  }
               }

               @Override
               public void close() {
                  if (!this.done) {
                     this.done = true;
                     if (io.get("return") instanceof JsFunction rf) {
                        rf.call(io, Js.EMPTY);
                     }
                  }
               }
            };
         } else {
            throw typeError("Result of the Symbol.iterator method is not an object");
         }
      } else {
         throw typeError(label != null ? label + " is not iterable" : notIterableLibrary(iterable));
      }
   }

   public static ArrayList<Object> toList(Object iterable) {
      ArrayList<Object> out = new ArrayList<>();
      IterRec it = iterate(iterable);

      for (Object v = it.next(); v != IterRec.DONE; v = it.next()) {
         out.add(v);
      }

      return out;
   }

   static void copyDataProps(Realm r, JsObject target, Object src, Set<Object> exclude) {
      if (src != UNDEFINED && src != NULL) {
         JsObject from = toObject(r, src);

         for (Object k : from.ownKeys()) {
            if (exclude == null || !exclude.contains(k)) {
               Prop p = from.getOwn(k);
               if (p != null && p.enumerable()) {
                  target.defineOwn(k, new Prop(from.get(k), 7));
               }
            }
         }
      }
   }

   static List<String> forInKeys(JsObject o) {
      ArrayList<String> out = new ArrayList<>();
      HashSet<String> seen = new HashSet<>();

      for (JsObject x = o; x != null; x = x.proto) {
         for (Object k : x.ownKeys()) {
            if (k instanceof String s && seen.add(s)) {
               Prop p = x.getOwn(s);
               if (p != null && p.enumerable()) {
                  out.add(s);
               }
            }
         }
      }

      return out;
   }

   public static JsObject newObject() {
      return new JsObject(Realm.cur().objectProto);
   }

   public static JsArray newArray() {
      return new JsArray(Realm.cur().arrayProto);
   }

   public static JsArray newArray(List<?> items) {
      return new JsArray(Realm.cur().arrayProto, new ArrayList<>((Collection<? extends Object>)items));
   }

   public static JsObject iterResult(Object value, boolean done) {
      JsObject o = newObject();
      o.setData("value", value);
      o.setData("done", done);
      return o;
   }

   private static final class Null {
      @Override
      public String toString() {
         return "null";
      }
   }

   private static final class Undefined {
      @Override
      public String toString() {
         return "undefined";
      }
   }
}
