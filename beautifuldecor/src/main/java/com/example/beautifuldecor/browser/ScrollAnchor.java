package com.example.beautifuldecor.browser;

import java.util.List;

public final class ScrollAnchor {
   public final Node node;
   public final int ordinal;
   public final int offset;

   private ScrollAnchor(Node node, int ordinal, int offset) {
      this.node = node;
      this.ordinal = ordinal;
      this.offset = offset;
   }

   public static ScrollAnchor capture(Page page, float scroll) {
      if (page != null && !(scroll < 1.0F)) {
         List<Page.Item> items = page.items;
         Page.Item best = null;

         for (Page.Item it : items) {
            if (it.kind != 1 && it.node != null && !(it.y + it.h <= scroll) && (best == null || it.y < best.y)) {
               best = it;
            }
         }

         if (best == null) {
            return null;
         } else {
            int ordinal = 0;

            for (Page.Item itx : items) {
               if (itx == best) {
                  break;
               }

               if (itx.kind != 1 && itx.node == best.node) {
                  ordinal++;
               }
            }

            return new ScrollAnchor(best.node, ordinal, Math.round(best.y - scroll));
         }
      } else {
         return null;
      }
   }

   public float restore(Page page) {
      if (page == null) {
         return -1.0F;
      } else {
         Page.Item found = null;
         int seen = 0;

         for (Page.Item it : page.items) {
            if (it.kind != 1 && it.node == this.node) {
               found = it;
               if (seen == this.ordinal) {
                  break;
               }

               seen++;
            }
         }

         return found == null ? -1.0F : found.y - this.offset;
      }
   }
}
