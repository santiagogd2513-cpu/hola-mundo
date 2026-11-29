package com.example.beautifuldecor.browser.js;

import java.util.List;
import java.util.function.Supplier;

final class JsIterObject extends JsObject {
   final IterRec src;
   private final String tag;
   Supplier<List<Object>> preview;
   boolean pairs;

   JsIterObject(JsObject proto, IterRec src, String tag) {
      super(proto);
      this.src = src;
      this.tag = tag;
   }

   @Override
   public String className() {
      return this.tag;
   }
}
