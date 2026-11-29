package com.example.beautifuldecor.browser;

import java.util.IdentityHashMap;

public final class Geometry {
   private final Page page;
   private IdentityHashMap<Node, int[]> bounds;

   public Geometry(Page page) {
      this.page = page;
   }

   public Page page() {
      return this.page;
   }

   public int width() {
      return this.page.width;
   }

   public int height() {
      return this.page.height;
   }

   public boolean fresh() {
      return this.page.domVersion == Node.mutations();
   }

   public synchronized int[] rect(Node n) {
      if (n == null) {
         return null;
      } else {
         if (this.bounds == null) {
            this.bounds = this.index();
         }

         int[] b = this.bounds.get(n);
         return b == null ? null : new int[]{b[0], b[1], b[2] - b[0], b[3] - b[1]};
      }
   }

   public Node nodeAt(int x, int y) {
      return this.page.nodeAt(x, y);
   }

   private IdentityHashMap<Node, int[]> index() {
      IdentityHashMap<Node, int[]> map = new IdentityHashMap<>();

      for (Page.Box b : this.page.boxes) {
         add(map, b.node, b.x, b.y, b.x + b.w, b.y + b.h);
      }

      for (Page.Item it : this.page.items) {
         if (it.node != null && it.w >= 0 && it.h >= 0) {
            add(map, it.node, it.x, it.y, it.x + it.w, it.y + it.h);
         }
      }

      return map;
   }

   private static void add(IdentityHashMap<Node, int[]> map, Node node, int x0, int y0, int x1, int y1) {
      int guard = 0;

      for (Node n = node; n != null && guard++ < 4000; n = n.parent) {
         int[] b = map.get(n);
         if (b == null) {
            map.put(n, new int[]{x0, y0, x1, y1});
         } else {
            if (x0 < b[0]) {
               b[0] = x0;
            }

            if (y0 < b[1]) {
               b[1] = y0;
            }

            if (x1 > b[2]) {
               b[2] = x1;
            }

            if (y1 > b[3]) {
               b[3] = y1;
            }
         }
      }
   }
}
