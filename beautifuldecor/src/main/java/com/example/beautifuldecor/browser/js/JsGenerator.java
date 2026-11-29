package com.example.beautifuldecor.browser.js;

final class JsGenerator extends JsObject {
   private final Coroutine co;
   private boolean running;

   JsGenerator(JsObject proto, Coroutine co) {
      super(proto);
      this.co = co;
   }

   @Override
   public String className() {
      return "Generator";
   }

   Object resume(int mode, Object v) {
      if (this.running) {
         throw Js.typeError("Generator is already running");
      } else if (this.co.finished) {
         if (mode == 1) {
            throw new JsException(v);
         } else {
            return Js.iterResult(mode == 2 ? v : Js.UNDEFINED, true);
         }
      } else {
         if (!this.co.started()) {
            if (mode == 1) {
               this.co.abandon();
               throw new JsException(v);
            }

            if (mode == 2) {
               this.co.abandon();
               return Js.iterResult(v, true);
            }
         }

         this.running = true;

         JsObject var4;
         try {
            Object r = this.co.resume(mode, v);
            var4 = Js.iterResult(r, this.co.finished);
         } finally {
            this.running = false;
         }

         return var4;
      }
   }
}
