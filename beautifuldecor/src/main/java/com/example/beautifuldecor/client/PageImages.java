package com.example.beautifuldecor.client;

import com.example.beautifuldecor.browser.Http;
import com.example.beautifuldecor.browser.Layout;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.io.ByteArrayInputStream;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

final class PageImages implements Layout.Images {
   private static final int MAX_IMAGES = 60;
   private static final int MAX_BYTES = 8388608;
   private static final long MAX_PIXELS = 12000000L;
   private static final AtomicInteger IDS = new AtomicInteger();
   private static final ExecutorService POOL = Executors.newFixedThreadPool(3, r -> {
      Thread t = new Thread(r, "HS Images");
      t.setDaemon(true);
      return t;
   });
   private static final int LOADING = 0;
   private static final int DECODED = 1;
   private static final int READY = 2;
   private static final int FAILED = 3;
   private final Map<String, PageImages.Entry> map = new ConcurrentHashMap<>();
   private volatile int version;
   private volatile boolean closed;
   private volatile int generation;

   int version() {
      return this.version;
   }

   @Override
   public int[] size(String src) {
      PageImages.Entry e = this.map.get(src);
      if (e == null || e.state == 0) {
         return null;
      } else {
         return e.state == 3 ? new int[]{0, 0} : new int[]{e.w, e.h};
      }
   }

   void request(Collection<String> sources, String referer) {
      int gen = this.generation;

      for (String src : sources) {
         if (this.map.size() >= 60) {
            return;
         }

         PageImages.Entry fresh = new PageImages.Entry();
         if (this.map.putIfAbsent(src, fresh) == null) {
            POOL.execute(() -> this.load(gen, src, fresh, referer));
         }
      }
   }

   private void load(int gen, String src, PageImages.Entry e, String referer) {
      NativeImage img = null;

      try {
         try (Http.Response r = Http.get(src, referer)) {
            if (r.status >= 400) {
               throw new IllegalStateException("HTTP " + r.status);
            }

            boolean[] cut = new boolean[1];
            byte[] data = Http.readLimited(r.body, 8388608, cut);
            if (cut[0]) {
               throw new IllegalStateException("too big");
            }

            img = NativeImage.read(Format.RGBA, new ByteArrayInputStream(data));
            if ((long)img.getWidth() * img.getHeight() > 12000000L) {
               throw new IllegalStateException("too many pixels");
            }

            if (!this.closed && gen == this.generation) {
               e.w = img.getWidth();
               e.h = img.getHeight();
               e.image = img;
               e.state = 1;
               this.version++;
               return;
            }

            img.close();
         }
      } catch (Throwable ignored) {
         if (img != null) {
            try {
               img.close();
            } catch (Throwable ignored2) {
            }
         }

         e.state = 3;
         this.version++;
      }
   }

   void pump() {
      int budget = 2;

      for (Map.Entry<String, PageImages.Entry> me : this.map.entrySet()) {
         PageImages.Entry e = me.getValue();
         if (e.state == 1 && budget > 0) {
            NativeImage img = e.image;
            e.image = null;
            if (img != null) {
               try {
                  DynamicTexture tex = new DynamicTexture(img);
                  tex.setFilter(true, false);
                  e.id = new ResourceLocation("beautifuldecor", "hs_browser/img_" + IDS.incrementAndGet());
                  Minecraft.getInstance().getTextureManager().register(e.id, tex);
                  e.state = 2;
               } catch (Throwable ignored) {
                  img.close();
                  e.state = 3;
                  this.version++;
               }

               budget--;
            }
         }
      }
   }

   boolean draw(GuiGraphics gui, String src, int x, int y, int w, int h) {
      PageImages.Entry e = this.map.get(src);
      if (e != null && e.state == 2 && e.id != null) {
         gui.setColor(0.82F, 0.82F, 0.82F, 1.0F);
         gui.blit(e.id, x, y, w, h, 0.0F, 0.0F, e.w, e.h, e.w, e.h);
         gui.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         return true;
      } else {
         return false;
      }
   }

   void clear() {
      this.generation++;

      for (PageImages.Entry e : this.map.values()) {
         release(e);
      }

      this.map.clear();
      this.version++;
   }

   void close() {
      this.closed = true;
      this.clear();
   }

   private static void release(PageImages.Entry e) {
      NativeImage img = e.image;
      e.image = null;
      if (img != null) {
         try {
            img.close();
         } catch (Throwable ignored) {
         }
      }

      if (e.state == 2 && e.id != null) {
         Minecraft.getInstance().getTextureManager().release(e.id);
         e.state = 3;
      }
   }

   private static final class Entry {
      volatile int state = 0;
      volatile int w;
      volatile int h;
      volatile NativeImage image;
      ResourceLocation id;
   }
}
