package com.example.beautifuldecor.browser.js;

import java.util.HashMap;
import java.util.function.Supplier;

class DomObj extends JsObject {
   final Object nat;
   private HashMap<String, Object> cache;

   DomObj(JsObject proto, Object nat) {
      super(proto);
      this.nat = nat;
   }

   <T> T cached(String key, Supplier<T> make) {
      if (this.cache == null) {
         this.cache = new HashMap<>();
      }

      Object v = this.cache.get(key);
      if (v == null) {
         v = make.get();
         this.cache.put(key, v);
      }

      return (T)v;
   }
}
