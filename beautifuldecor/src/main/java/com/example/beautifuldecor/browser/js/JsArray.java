package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.List;

public class JsArray extends JsObject {
   private static final int MAX_GAP = 50000000;
   public final ArrayList<Object> list;
   boolean frozen;

   public JsArray(JsObject proto) {
      super(proto);
      this.list = new ArrayList<>();
   }

   public JsArray(JsObject proto, ArrayList<Object> list) {
      super(proto);
      this.list = list;
   }

   @Override
   public String className() {
      return "Array";
   }

   public final int length() {
      return this.list.size();
   }

   public final Object getIndex(int i) {
      if (i >= 0 && i < this.list.size()) {
         Object v = this.list.get(i);
         if (v != null) {
            return v;
         }
      }

      return Js.UNDEFINED;
   }

   public final boolean setIndex(int i, Object v) {
      if (this.frozen) {
         return false;
      } else {
         int n = this.list.size();
         if (i < n) {
            if (this.list.get(i) == null && !this.extensible) {
               return false;
            } else {
               this.list.set(i, v);
               return true;
            }
         } else if (!this.extensible) {
            return false;
         } else if (i - n > 50000000) {
            throw Js.rangeError("Invalid array length");
         } else {
            this.list.ensureCapacity(i + 1);

            while (this.list.size() < i) {
               this.list.add(null);
            }

            this.list.add(v);
            return true;
         }
      }
   }

   public final void add(Object v) {
      this.list.add(v);
   }

   public final boolean setLength(Object value) {
      double d = Js.toNumber(value);
      if (d < 0.0 || d != Math.floor(d) || d > 4.294967295E9) {
         throw Js.rangeError("Invalid array length");
      } else if (this.frozen) {
         return false;
      } else {
         int len = (int)Math.min(d, 2.147483647E9);
         int n = this.list.size();
         if (len < n) {
            this.list.subList(len, n).clear();
         } else if (len > n) {
            if (len - n > 50000000) {
               throw Js.rangeError("Invalid array length");
            }

            this.list.ensureCapacity(len);

            while (this.list.size() < len) {
               this.list.add(null);
            }
         }

         return true;
      }
   }

   @Override
   public Prop getOwn(Object key) {
      if (key instanceof String s) {
         int i = Js.arrayIndex(s);
         if (i >= 0) {
            if (i < this.list.size()) {
               Object v = this.list.get(i);
               if (v != null) {
                  return new Prop(v, this.frozen ? 2 : 7);
               }
            }

            return null;
         }

         if (s.equals("length")) {
            return new Prop(Js.num(this.list.size()), this.frozen ? 0 : 1);
         }
      }

      return super.getOwn(key);
   }

   @Override
   public boolean defineOwn(Object key, Prop p) {
      if (key instanceof String s) {
         int i = Js.arrayIndex(s);
         if (i >= 0) {
            if (p.accessor) {
               throw Js.typeError("Los accesores en índices de arreglo no están soportados");
            }

            return this.setIndex(i, p.value);
         }

         if (s.equals("length")) {
            return p.accessor || this.setLength(p.value);
         }
      }

      return super.defineOwn(key, p);
   }

   @Override
   protected boolean writeOwn(Object key, Prop p, Object value) {
      if (key instanceof String s) {
         int i = Js.arrayIndex(s);
         if (i >= 0) {
            return this.setIndex(i, value);
         }

         if (s.equals("length")) {
            return this.setLength(value);
         }
      }

      return super.writeOwn(key, p, value);
   }

   @Override
   public boolean deleteOwn(Object key) {
      if (key instanceof String s) {
         int i = Js.arrayIndex(s);
         if (i >= 0) {
            if (this.frozen) {
               return false;
            }

            if (i < this.list.size()) {
               this.list.set(i, null);
            }

            return true;
         }

         if (s.equals("length")) {
            return false;
         }
      }

      return super.deleteOwn(key);
   }

   @Override
   public List<Object> ownKeys() {
      ArrayList<Object> out = new ArrayList<>(this.list.size() + 1);

      for (int i = 0; i < this.list.size(); i++) {
         if (this.list.get(i) != null) {
            out.add(Integer.toString(i));
         }
      }

      out.add("length");
      out.addAll(super.ownKeys());
      return out;
   }
}
