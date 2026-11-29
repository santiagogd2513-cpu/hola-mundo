package com.example.beautifuldecor.browser.js;

public final class JsEngine {
   private final Realm realm = new Realm();

   public Realm realm() {
      return this.realm;
   }

   public Object eval(String source) {
      Realm prev = Realm.CUR.get();
      Realm.CUR.set(this.realm);

      Object var3;
      try {
         var3 = this.realm.runProgram(this.realm.parse(source, false));
      } finally {
         Realm.CUR.set(prev);
      }

      return var3;
   }

   public void defineFunction(String name, int length, NativeFunction.Fn fn) {
      this.realm.global.setHidden(name, new NativeFunction(this.realm, name, length, fn));
   }

   public void setConsole(Realm.Console console) {
      this.realm.console = console;
   }

   public JsObject global() {
      return this.realm.global;
   }

   public void runJobs() {
      Realm prev = Realm.CUR.get();
      Realm.CUR.set(this.realm);

      try {
         this.realm.runJobs();
      } finally {
         Realm.CUR.set(prev);
      }
   }

   public void close() {
      this.realm.close();
   }
}
