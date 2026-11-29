package com.example.beautifuldecor.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

final class ReflectFind {
   private ReflectFind() {
   }

   static Field staticField(Class<?> owner, Class<?> type, String preferred) {
      Field found = null;
      int count = 0;

      for (Field f : owner.getDeclaredFields()) {
         if (Modifier.isStatic(f.getModifiers()) && f.getType() == type) {
            if (f.getName().equals(preferred)) {
               found = f;
               count = 1;
               break;
            }

            found = f;
            count++;
         }
      }

      return count == 1 ? open(found) : null;
   }

   static Method voidMethod(Class<?> owner, Class<?> param, String preferred) {
      Method found = null;
      int count = 0;

      for (Method m : owner.getDeclaredMethods()) {
         Class<?>[] p = m.getParameterTypes();
         if (!Modifier.isStatic(m.getModifiers()) && m.getReturnType() == void.class && p.length == 1 && p[0] == param) {
            if (m.getName().equals(preferred)) {
               found = m;
               count = 1;
               break;
            }

            found = m;
            count++;
         }
      }

      return count == 1 ? open(found) : null;
   }

   private static Field open(Field f) {
      try {
         f.setAccessible(true);
         return f;
      } catch (RuntimeException ignored) {
         return null;
      }
   }

   private static Method open(Method m) {
      try {
         m.setAccessible(true);
         return m;
      } catch (RuntimeException ignored) {
         return null;
      }
   }
}
