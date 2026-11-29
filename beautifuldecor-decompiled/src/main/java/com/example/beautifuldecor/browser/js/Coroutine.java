package com.example.beautifuldecor.browser.js;

import java.util.concurrent.Semaphore;

final class Coroutine {
   static final int NEXT = 0;
   static final int THROW = 1;
   static final int RETURN = 2;
   private static final long STACK_BYTES = 25165824L;
   private final Realm realm;
   private final Coroutine.Body body;
   private final Semaphore resumeSem = new Semaphore(0);
   private final Semaphore yieldSem = new Semaphore(0);
   private boolean started;
   boolean finished;
   private int mode;
   private Object in = Js.UNDEFINED;
   private Object out = Js.UNDEFINED;
   private Throwable error;

   Coroutine(Realm realm, Coroutine.Body body) {
      this.realm = realm;
      this.body = body;
   }

   boolean started() {
      return this.started;
   }

   void abandon() {
      this.finished = true;
   }

   Object resume(int m, Object value) {
      this.mode = m;
      this.in = value;
      Realm r = this.realm;
      int savedDepth = r.depth;
      if (!this.started) {
         this.started = true;
         Thread t = new Thread(null, this::threadMain, "bd-js-coroutine", 25165824L);
         t.setDaemon(true);
         synchronized (r.coroutines) {
            r.coroutines.add(this);
         }

         t.start();
      } else {
         this.resumeSem.release();
      }

      this.yieldSem.acquireUninterruptibly();
      r.depth = savedDepth;
      if (this.finished) {
         synchronized (r.coroutines) {
            r.coroutines.remove(this);
         }
      }

      Throwable e = this.error;
      if (e != null) {
         this.error = null;
         if (e instanceof RuntimeException re) {
            throw re;
         } else {
            throw (Error)e;
         }
      } else {
         return this.out;
      }
   }

   private void threadMain() {
      Realm.CUR.set(this.realm);
      this.realm.depth = 0;

      try {
         if (this.realm.dead) {
            throw new Coroutine.Killed();
         }

         this.out = this.body.run(this);
      } catch (Coroutine.Return var2) {
         this.out = var2.value;
      } catch (Coroutine.Killed var3) {
         this.out = Js.UNDEFINED;
      } catch (Error | RuntimeException var4) {
         this.error = var4;
      }

      this.finished = true;
      this.yieldSem.release();
   }

   Object yield(Object v) {
      this.out = v;
      int myDepth = this.realm.depth;
      this.yieldSem.release();
      this.resumeSem.acquireUninterruptibly();
      this.realm.depth = myDepth;
      if (this.realm.dead) {
         throw new Coroutine.Killed();
      } else {
         switch (this.mode) {
            case 1:
               throw new JsException(this.in);
            case 2:
               throw new Coroutine.Return(this.in);
            default:
               return this.in;
         }
      }
   }

   void kill() {
      if (this.started && !this.finished) {
         this.resumeSem.release();
      }
   }

   interface Body {
      Object run(Coroutine var1);
   }

   static final class Killed extends Error {
      private static final long serialVersionUID = 1L;

      Killed() {
         super(null, null, false, false);
      }
   }

   static final class Return extends Error {
      private static final long serialVersionUID = 1L;
      final transient Object value;

      Return(Object value) {
         super(null, null, false, false);
         this.value = value;
      }
   }
}
