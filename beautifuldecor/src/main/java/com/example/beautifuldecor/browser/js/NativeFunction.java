package com.example.beautifuldecor.browser.js;

public final class NativeFunction extends JsFunction {
   private final NativeFunction.Fn fn;
   private final NativeFunction.Ctor ctor;

   public NativeFunction(Realm realm, String name, int length, NativeFunction.Fn fn) {
      this(realm, name, length, fn, null);
   }

   public NativeFunction(Realm realm, String name, int length, NativeFunction.Fn fn, NativeFunction.Ctor ctor) {
      super(realm.functionProto);
      this.fname = name;
      this.flen = length;
      this.fn = fn;
      this.ctor = ctor;
   }

   @Override
   public Object call(Object thiz, Object[] args) {
      Object r = this.fn.call(thiz, args);
      return r instanceof Number n && !(r instanceof Double) ? n.doubleValue() : r;
   }

   @Override
   public Object construct(Object[] args, JsObject newTarget) {
      return this.ctor == null ? super.construct(args, newTarget) : this.ctor.construct(args, newTarget);
   }

   @Override
   public boolean isConstructor() {
      return this.ctor != null;
   }

   @FunctionalInterface
   public interface Ctor {
      Object construct(Object[] var1, JsObject var2);
   }

   @FunctionalInterface
   public interface Fn {
      Object call(Object var1, Object[] var2);
   }
}
