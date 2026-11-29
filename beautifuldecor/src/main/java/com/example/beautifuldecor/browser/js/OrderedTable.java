package com.example.beautifuldecor.browser.js;

import java.util.HashMap;

final class OrderedTable {
   private final HashMap<Object, OrderedTable.Entry> index = new HashMap<>();
   private final OrderedTable.Entry head = new OrderedTable.Entry();
   private OrderedTable.Entry tail = this.head;

   static Object norm(Object k) {
      if (k instanceof Number n) {
         double d = n.doubleValue();
         return d == 0.0 ? Js.num(0.0) : Js.num(d);
      } else {
         return k;
      }
   }

   int size() {
      return this.index.size();
   }

   OrderedTable.Entry find(Object key) {
      return this.index.get(norm(key));
   }

   void put(Object key, Object value) {
      Object k = norm(key);
      OrderedTable.Entry e = this.index.get(k);
      if (e != null) {
         e.value = value;
      } else {
         e = new OrderedTable.Entry();
         e.key = k;
         e.value = value;
         e.prev = this.tail;
         this.tail.next = e;
         this.tail = e;
         this.index.put(k, e);
      }
   }

   boolean remove(Object key) {
      OrderedTable.Entry e = this.index.remove(norm(key));
      if (e == null) {
         return false;
      } else {
         e.removed = true;
         e.prev.next = e.next;
         if (e.next != null) {
            e.next.prev = e.prev;
         } else {
            this.tail = e.prev;
         }

         return true;
      }
   }

   void clear() {
      for (OrderedTable.Entry e : this.index.values()) {
         e.removed = true;
         e.prev = this.head;
      }

      this.index.clear();
      this.head.next = null;
      this.tail = this.head;
   }

   OrderedTable.Cursor cursor() {
      return new OrderedTable.Cursor();
   }

   final class Cursor {
      private OrderedTable.Entry cur = OrderedTable.this.head;

      OrderedTable.Cursor copy() {
         OrderedTable.Cursor n = OrderedTable.this.new Cursor();
         n.cur = this.cur;
         return n;
      }

      OrderedTable.Entry next() {
         OrderedTable.Entry c = this.cur;

         while (c.removed) {
            c = c.prev;
         }

         OrderedTable.Entry n = c.next;
         if (n == null) {
            this.cur = c;
            return null;
         } else {
            this.cur = n;
            return n;
         }
      }
   }

   static final class Entry {
      Object key;
      Object value;
      OrderedTable.Entry prev;
      OrderedTable.Entry next;
      boolean removed;
   }
}
