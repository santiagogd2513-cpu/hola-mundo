package com.example.beautifuldecor.browser.js;

public final class Prop {
   public static final int W = 1;
   public static final int E = 2;
   public static final int C = 4;
   public static final int ALL = 7;
   public Object value;
   public JsFunction getter;
   public JsFunction setter;
   public int flags;
   public boolean accessor;

   public Prop(Object value, int flags) {
      this.value = value;
      this.flags = flags;
   }

   public Prop(JsFunction getter, JsFunction setter, int flags) {
      this.getter = getter;
      this.setter = setter;
      this.flags = flags & -2;
      this.accessor = true;
   }

   public boolean enumerable() {
      return (this.flags & 2) != 0;
   }

   public boolean writable() {
      return (this.flags & 1) != 0;
   }

   public boolean configurable() {
      return (this.flags & 4) != 0;
   }
}
