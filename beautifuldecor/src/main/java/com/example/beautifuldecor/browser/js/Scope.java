package com.example.beautifuldecor.browser.js;

import java.util.HashMap;

final class Scope {
   final Scope parent;
   final Frame frame;
   final Realm realm;
   HashMap<String, Scope.Binding> vars;

   Scope(Scope parent, Frame frame, Realm realm) {
      this.parent = parent;
      this.frame = frame;
      this.realm = realm;
   }

   Scope.Binding find(String name) {
      for (Scope s = this; s != null; s = s.parent) {
         if (s.vars != null) {
            Scope.Binding b = s.vars.get(name);
            if (b != null) {
               return b;
            }
         }
      }

      return null;
   }

   Scope findScope(String name) {
      for (Scope s = this; s != null; s = s.parent) {
         if (s.vars != null && s.vars.containsKey(name)) {
            return s;
         }
      }

      return null;
   }

   Scope.Binding declare(String name, Object value) {
      if (this.vars == null) {
         this.vars = new HashMap<>();
      }

      Scope.Binding b = this.vars.get(name);
      if (b == null) {
         b = new Scope.Binding();
         this.vars.put(name, b);
      }

      b.value = value;
      b.init = true;
      return b;
   }

   void declareVar(String name) {
      if (this.vars == null) {
         this.vars = new HashMap<>();
      }

      if (!this.vars.containsKey(name)) {
         Scope.Binding b = new Scope.Binding();
         b.value = Js.UNDEFINED;
         this.vars.put(name, b);
      }
   }

   void declareLex(String name, boolean isConst) {
      if (this.vars == null) {
         this.vars = new HashMap<>();
      }

      Scope.Binding b = new Scope.Binding();
      b.value = Js.UNDEFINED;
      b.init = false;
      b.mutable = !isConst;
      this.vars.put(name, b);
   }

   static final class Binding {
      Object value;
      boolean mutable = true;
      boolean init = true;
   }
}
