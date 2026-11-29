package com.example.beautifuldecor.browser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Page {
   public static final int TEXT = 0;
   public static final int RECT = 1;
   public static final int IMAGE = 2;
   public static final int CONTROL = 3;
   public static final int BOLD = 1;
   public static final int ITALIC = 2;
   public static final int UNDERLINE = 4;
   public static final int STRIKE = 8;
   public static final int OUTLINE = 16;
   public static final int ROLE_TEXT = 0;
   public static final int ROLE_HEADING = 1;
   public static final int ROLE_LINK = 2;
   public static final int ROLE_MUTED = 3;
   public static final int ROLE_CODE = 4;
   public static final int ROLE_MARK = 5;
   public static final int FILL_CODE = 0;
   public static final int FILL_QUOTE = 1;
   public static final int FILL_BORDER = 2;
   public static final int FILL_RULE = 3;
   public static final int FILL_BUTTON = 4;
   public static final int FILL_FIELD = 5;
   public final List<Page.Item> items = new ArrayList<>();
   public final List<Page.Box> boxes = new ArrayList<>();
   public int height;
   public int width;
   public int domVersion;
   public String title = "";
   public final Map<String, Integer> anchors = new HashMap<>();
   public final Set<String> imageSrcs = new LinkedHashSet<>();

   public Node nodeAt(int px, int py) {
      for (int i = this.items.size() - 1; i >= 0; i--) {
         Page.Item it = this.items.get(i);
         if (it.kind != 1 && it.node != null && it.contains(px, py)) {
            return it.node;
         }
      }

      Page.Box best = null;
      long bestArea = 9223372036854775807L;

      for (Page.Box b : this.boxes) {
         if (b.contains(px, py)) {
            long area = (long)b.w * b.h;
            if (area <= bestArea) {
               best = b;
               bestArea = area;
            }
         }
      }

      return best == null ? null : best.node;
   }

   public static final class Box {
      public final Node node;
      public final int x;
      public final int y;
      public final int w;
      public final int h;

      public Box(Node node, int x, int y, int w, int h) {
         this.node = node;
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
      }

      public boolean contains(int px, int py) {
         return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
      }
   }

   public static final class Item {
      public int kind;
      public int x;
      public int y;
      public int w;
      public int h;
      public String text;
      public int flags;
      public int scale = 100;
      public int role;
      public int fill;
      public String href;
      public String src;
      public String alt;
      public Object cache;
      public Node node;

      public boolean contains(int px, int py) {
         return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
      }
   }
}
