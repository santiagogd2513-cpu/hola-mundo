package com.example.beautifuldecor;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class TabReorder {
   private TabReorder() {
   }

   public static <T> TabReorder.Result moveToEnd(Class<?> holder, List<T> last) {
      T anchor = last.get(0);

      for (Field field : holder.getDeclaredFields()) {
         List<T> list = listOf(field, anchor);
         if (list != null && !endsWith(list, last)) {
            try {
               if (!Modifier.isFinal(field.getModifiers())) {
                  List<T> reordered = new ArrayList<>(list);
                  reordered.removeAll(last);
                  reordered.addAll(last);
                  field.set(null, Collections.unmodifiableList(reordered));
               } else {
                  list.removeAll(last);
                  list.addAll(last);
               }
            } catch (IllegalAccessException | ClassCastException | UnsupportedOperationException ignored) {
            }
         }
      }

      int found = 0;
      List<String> failed = new ArrayList<>();

      for (Field fieldx : holder.getDeclaredFields()) {
         List<T> list = listOf(fieldx, anchor);
         if (list != null) {
            found++;
            if (!endsWith(list, last)) {
               failed.add(fieldx.getName());
            }
         }
      }

      return new TabReorder.Result(found, failed);
   }

   private static <T> List<T> listOf(Field field, T anchor) {
      if (Modifier.isStatic(field.getModifiers()) && List.class.isAssignableFrom(field.getType())) {
         try {
            field.setAccessible(true);
            return (List<T>)(field.get(null) instanceof List<?> list && list.contains(anchor) ? list : null);
         } catch (IllegalAccessException | RuntimeException ignored) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static <T> boolean endsWith(List<T> list, List<T> tail) {
      int from = list.size() - tail.size();
      return from >= 0 && list.subList(from, list.size()).equals(tail);
   }

   public record Result(int found, List<String> failed) {
   }
}
