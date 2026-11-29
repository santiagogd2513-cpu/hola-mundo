package com.example.beautifuldecor.browser.js;

final class JsDate extends JsObject {
   double time;

   JsDate(JsObject proto, double time) {
      super(proto);
      this.time = time;
   }

   @Override
   public String className() {
      return "Date";
   }
}
