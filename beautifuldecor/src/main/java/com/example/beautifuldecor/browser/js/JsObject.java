package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public class JsObject {
   public JsObject proto;
   LinkedHashMap<Object, Prop> props;
   boolean extensible = true;
   private boolean indexKeys;

   public JsObject(JsObject proto) {
      this.proto = proto;
   }

   public String className() {
      return "Object";
   }

   public boolean isExtensible() {
      return this.extensible;
   }

   public void preventExtensions() {
      this.extensible = false;
   }

   public Prop getOwn(Object key) {
      return this.props == null ? null : this.props.get(key);
   }

   public boolean defineOwn(Object key, Prop p) {
      if (this.props == null) {
         this.props = new LinkedHashMap<>();
      }

      if (!this.extensible && !this.props.containsKey(key)) {
         return false;
      } else {
         if (!this.indexKeys && key instanceof String s && Js.arrayIndex(s) >= 0) {
            this.indexKeys = true;
         }

         this.props.put(key, p);
         return true;
      }
   }

   public boolean deleteOwn(Object key) {
      if (this.props == null) {
         return true;
      } else {
         Prop p = this.props.get(key);
         if (p == null) {
            return true;
         } else if ((p.flags & 4) == 0) {
            return false;
         } else {
            this.props.remove(key);
            return true;
         }
      }
   }

   public List<Object> ownKeys() {
      ArrayList<Object> out = new ArrayList<>();
      if (this.props == null) {
         return out;
      } else {
         ArrayList<String> idx = null;
         ArrayList<Object> syms = null;

         for (Object k : this.props.keySet()) {
            if (k instanceof String s) {
               if (this.indexKeys && Js.arrayIndex(s) >= 0) {
                  if (idx == null) {
                     idx = new ArrayList<>();
                  }

                  idx.add(s);
               } else {
                  out.add(s);
               }
            } else if (k instanceof JsSymbol) {
               if (syms == null) {
                  syms = new ArrayList<>();
               }

               syms.add(k);
            }
         }

         if (idx != null) {
            idx.sort((a, b) -> Integer.compare(Js.arrayIndex(a), Js.arrayIndex(b)));
            out.addAll(0, idx);
         }

         if (syms != null) {
            out.addAll(syms);
         }

         return out;
      }
   }

   public final Object get(Object key) {
      return this.get(key, this);
   }

   public Object get(Object key, Object receiver) {
      for (JsObject o = this; o != null; o = o.proto) {
         Prop p = o.getOwn(key);
         if (p != null) {
            if (!p.accessor) {
               return p.value;
            }

            return p.getter == null ? Js.UNDEFINED : p.getter.call(receiver, Js.EMPTY);
         }
      }

      return Js.UNDEFINED;
   }

   public final Prop findProp(Object key) {
      for (JsObject o = this; o != null; o = o.proto) {
         Prop p = o.getOwn(key);
         if (p != null) {
            return p;
         }
      }

      return null;
   }

   public boolean hasProperty(Object key) {
      for (JsObject o = this; o != null; o = o.proto) {
         if (o.getOwn(key) != null) {
            return true;
         }
      }

      return false;
   }

   public final boolean hasOwn(Object key) {
      return this.getOwn(key) != null;
   }

   public boolean set(Object key, Object value, Object receiver) {
      for (JsObject o = this; o != null; o = o.proto) {
         Prop p = o.getOwn(key);
         if (p != null) {
            if (p.accessor) {
               if (p.setter == null) {
                  return false;
               }

               p.setter.call(receiver, new Object[]{value});
               return true;
            }

            if ((p.flags & 1) == 0) {
               return false;
            }

            if (o == receiver) {
               return o.writeOwn(key, p, value);
            }
            break;
         }
      }

      if (receiver instanceof JsObject r) {
         Prop mine = r == this ? null : r.getOwn(key);
         return mine == null ? r.defineOwn(key, new Prop(value, 7)) : !mine.accessor && (mine.flags & 1) != 0 && r.writeOwn(key, mine, value);
      } else {
         return false;
      }
   }

   protected boolean writeOwn(Object key, Prop p, Object value) {
      p.value = value;
      return true;
   }

   public final void put(Object key, Object value) {
      this.set(key, value, this);
   }

   public boolean delete(Object key) {
      return this.deleteOwn(key);
   }

   public final void setData(Object key, Object value) {
      this.defineOwn(key, new Prop(value, 7));
   }

   public final void setHidden(Object key, Object value) {
      this.defineOwn(key, new Prop(value, 5));
   }

   public final void setConst(Object key, Object value) {
      this.defineOwn(key, new Prop(value, 0));
   }
}
