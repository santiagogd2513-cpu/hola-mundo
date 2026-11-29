package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

final class Lib {
   private Lib() {
   }

   static NativeFunction fn(Realm r, String name, int len, NativeFunction.Fn f) {
      return new NativeFunction(r, name, len, f);
   }

   static void method(Realm r, JsObject target, String name, int len, NativeFunction.Fn f) {
      target.setHidden(name, new NativeFunction(r, name, len, f));
   }

   static void method(Realm r, JsObject target, JsSymbol sym, String name, int len, NativeFunction.Fn f) {
      target.setHidden(sym, new NativeFunction(r, name, len, f));
   }

   static void getter(Realm r, JsObject target, Object key, NativeFunction.Fn f) {
      String n = key instanceof JsSymbol s ? "[" + s.description + "]" : String.valueOf(key);
      target.defineOwn(key, new Prop(new NativeFunction(r, "get " + n, 0, f), null, 4));
   }

   static void accessor(Realm r, JsObject target, Object key, NativeFunction.Fn get, NativeFunction.Fn set) {
      String n = String.valueOf(key);
      target.defineOwn(key, new Prop(new NativeFunction(r, "get " + n, 0, get), new NativeFunction(r, "set " + n, 1, set), 4));
   }

   static NativeFunction ctor(Realm r, String name, int len, JsObject proto, NativeFunction.Fn call, NativeFunction.Ctor construct) {
      NativeFunction c = new NativeFunction(r, name, len, call, construct);
      c.setConst("prototype", proto);
      proto.setHidden("constructor", c);
      r.global.setHidden(name, c);
      return c;
   }

   static JsObject protoFrom(JsObject newTarget, JsObject dflt) {
      return newTarget != null && newTarget.get("prototype") instanceof JsObject po ? po : dflt;
   }

   static void tag(JsObject o, String name) {
      o.defineOwn(JsSymbol.TO_STRING_TAG, new Prop(name, 4));
   }

   static List<Object> listFromArrayLike(Object o) {
      if (o == Js.UNDEFINED || o == Js.NULL) {
         return new ArrayList<>();
      } else if (o instanceof JsArray a) {
         ArrayList<Object> out = new ArrayList<>(a.list.size());

         for (int i = 0; i < a.list.size(); i++) {
            out.add(a.getIndex(i));
         }

         return out;
      } else if (!(o instanceof JsObject jo)) {
         throw Js.typeError("CreateListFromArrayLike called on non-object");
      } else {
         long n = toLength(jo.get("length"));
         ArrayList out = new ArrayList();

         for (long i = 0L; i < n; i++) {
            out.add(jo.get(Long.toString(i)));
         }

         return out;
      }
   }

   static long toLength(Object v) {
      double d = Js.toInteger(v);
      return d <= 0.0 ? 0L : (long)Math.min(d, 9.007199254740991E15);
   }

   static JsFunction callable(Object f, String what) {
      if (f instanceof JsFunction fn) {
         return fn;
      } else {
         throw Js.typeError(Js.display(f) + " is not a function" + (what == null ? "" : " (" + what + ")"));
      }
   }

   static JsArray array(Realm r, List<?> items) {
      return new JsArray(r.arrayProto, new ArrayList<>((Collection<? extends Object>)items));
   }
}
