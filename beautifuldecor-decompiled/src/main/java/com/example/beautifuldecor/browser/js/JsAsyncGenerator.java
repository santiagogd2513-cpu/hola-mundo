package com.example.beautifuldecor.browser.js;

import java.util.ArrayDeque;

final class JsAsyncGenerator extends JsObject {
   private final Realm realm;
   private final Coroutine co;
   private final ArrayDeque<JsAsyncGenerator.Req> queue = new ArrayDeque<>();
   private boolean running;

   JsAsyncGenerator(JsObject proto, Realm realm, Coroutine co) {
      super(proto);
      this.realm = realm;
      this.co = co;
   }

   @Override
   public String className() {
      return "AsyncGenerator";
   }

   Object enqueue(int mode, Object value) {
      JsPromise p = new JsPromise(this.realm);
      this.queue.add(new JsAsyncGenerator.Req(mode, value, p));
      if (!this.running) {
         this.drain();
      }

      return p;
   }

   private void drain() {
      while (!this.running && !this.queue.isEmpty()) {
         JsAsyncGenerator.Req rq = this.queue.peek();
         if (this.co.finished || !this.co.started() && rq.mode != 0) {
            if (!this.co.started() && !this.co.finished) {
               this.co.abandon();
            }

            this.queue.poll();
            if (rq.mode == 0) {
               rq.promise.resolve(Js.iterResult(Js.UNDEFINED, true));
            } else if (rq.mode == 2) {
               JsPromise.from(this.realm, rq.value).thenJava(v -> rq.promise.resolve(Js.iterResult(v, true)), rq.promise::reject);
            } else {
               rq.promise.reject(rq.value);
            }
         } else {
            this.step(rq.mode, rq.value);
         }
      }
   }

   private void step(int mode, Object v) {
      this.running = true;

      Object y;
      try {
         y = this.co.resume(mode, v);
      } catch (JsException var8) {
         this.running = false;
         JsAsyncGenerator.Req rq = this.queue.poll();
         if (rq != null) {
            rq.promise.reject(var8.value);
         }

         return;
      }

      if (!this.co.finished && y instanceof AwaitMarker am) {
         JsPromise aw;
         try {
            aw = JsPromise.from(this.realm, am.value);
         } catch (JsException var7) {
            this.step(1, var7.value);
            return;
         }

         aw.thenJava(val -> {
            this.step(0, val);
            this.drain();
         }, err -> {
            this.step(1, err);
            this.drain();
         });
      } else {
         this.running = false;
         JsAsyncGenerator.Req rq = this.queue.poll();
         if (rq != null) {
            if (this.co.finished) {
               rq.promise.resolve(Js.iterResult(y, true));
            } else {
               rq.promise.resolve(Js.iterResult(y, false));
            }
         }
      }
   }

   private static final class Req {
      final int mode;
      final Object value;
      final JsPromise promise;

      Req(int mode, Object value, JsPromise promise) {
         this.mode = mode;
         this.value = value;
         this.promise = promise;
      }
   }
}
