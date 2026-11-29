package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.function.Consumer;

public final class JsPromise extends JsObject {
   static final int PENDING = 0;
   static final int FULFILLED = 1;
   static final int REJECTED = 2;
   private final Realm realm;
   int state;
   Object value = Js.UNDEFINED;
   boolean handled;
   private boolean locked;
   private ArrayList<Consumer<JsPromise>> reactions;

   JsPromise(Realm realm) {
      super(realm.promiseProto);
      this.realm = realm;
   }

   JsPromise(Realm realm, JsObject proto) {
      super(proto);
      this.realm = realm;
   }

   @Override
   public String className() {
      return "Promise";
   }

   public int state() {
      return this.state;
   }

   public Object result() {
      return this.value;
   }

   public void resolve(Object v) {
      if (!this.locked) {
         this.locked = true;
         this.adopt(v);
      }
   }

   public void reject(Object reason) {
      if (!this.locked) {
         this.locked = true;
         this.settle(2, reason);
      }
   }

   private void adopt(Object v) {
      if (v == this) {
         this.settle(2, this.realm.error("TypeError", "Chaining cycle detected for promise #<Promise>").value);
      } else {
         if (v instanceof JsObject o) {
            Object then;
            try {
               then = o.get("then");
            } catch (JsException var5) {
               this.settle(2, var5.value);
               return;
            }

            if (then instanceof JsFunction tf) {
               this.realm.enqueue(() -> {
                  boolean[] done = new boolean[]{false};
                  NativeFunction res = new NativeFunction(this.realm, "", 1, (t, a) -> {
                     if (!done[0]) {
                        done[0] = true;
                        this.adopt(Js.arg(a, 0));
                     }

                     return Js.UNDEFINED;
                  });
                  NativeFunction rej = new NativeFunction(this.realm, "", 1, (t, a) -> {
                     if (!done[0]) {
                        done[0] = true;
                        this.settle(2, Js.arg(a, 0));
                     }

                     return Js.UNDEFINED;
                  });

                  try {
                     tf.call(o, new Object[]{res, rej});
                  } catch (JsException var7) {
                     if (!done[0]) {
                        done[0] = true;
                        this.settle(2, var7.value);
                     }
                  }
               });
               return;
            }
         }

         this.settle(1, v);
      }
   }

   private void settle(int st, Object v) {
      if (this.state == 0) {
         this.state = st;
         this.value = v;
         if (st == 2 && !this.handled) {
            this.realm.noteRejection(this);
         }

         ArrayList<Consumer<JsPromise>> rs = this.reactions;
         this.reactions = null;
         if (rs != null) {
            for (Consumer<JsPromise> r : rs) {
               this.realm.enqueue(() -> r.accept(this));
            }
         }
      }
   }

   void whenSettled(Consumer<JsPromise> reaction) {
      this.handled = true;
      if (this.state != 0) {
         this.realm.enqueue(() -> reaction.accept(this));
      } else {
         if (this.reactions == null) {
            this.reactions = new ArrayList<>();
         }

         this.reactions.add(reaction);
      }
   }

   void thenJava(Consumer<Object> onFulfilled, Consumer<Object> onRejected) {
      this.whenSettled(p -> {
         if (p.state == 1) {
            onFulfilled.accept(p.value);
         } else {
            onRejected.accept(p.value);
         }
      });
   }

   JsPromise then(Object onFulfilled, Object onRejected) {
      JsPromise next = new JsPromise(this.realm);
      this.whenSettled(p -> {
         if ((p.state == 1 ? onFulfilled : onRejected) instanceof JsFunction hf) {
            try {
               next.resolve(hf.call(Js.UNDEFINED, new Object[]{p.value}));
            } catch (JsException var7) {
               next.reject(var7.value);
            }
         } else if (p.state == 1) {
            next.resolve(p.value);
         } else {
            next.reject(p.value);
         }
      });
      return next;
   }

   static JsPromise from(Realm r, Object v) {
      if (v instanceof JsPromise p) {
         return p;
      } else {
         JsPromise p = new JsPromise(r);
         p.resolve(v);
         return p;
      }
   }

   static void drive(Realm r, Coroutine co, JsPromise result, int mode, Object val) {
      Object y;
      try {
         y = co.resume(mode, val);
      } catch (JsException var9) {
         result.reject(var9.value);
         return;
      }

      if (co.finished) {
         result.resolve(y);
      } else {
         JsPromise awaited;
         try {
            awaited = from(r, y);
         } catch (JsException var8) {
            drive(r, co, result, 1, var8.value);
            return;
         }

         awaited.thenJava(v -> drive(r, co, result, 0, v), e -> drive(r, co, result, 1, e));
      }
   }
}
