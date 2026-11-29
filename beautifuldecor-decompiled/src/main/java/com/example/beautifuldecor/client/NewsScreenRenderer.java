package com.example.beautifuldecor.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

public final class NewsScreenRenderer {
   private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/block/white_concrete.png");
   private static final int FULL_BRIGHT = 15728880;
   private static final long HEADLINE_MS = 6500L;

   private NewsScreenRenderer() {
   }

   public static void draw(
      MultiBufferSource buffer, Matrix4f m, float xLeft, float xRight, float yTop, float yBottom, float frontZ, float layer, long elapsedMs
   ) {
      NewsScreenRenderer.Context c = new NewsScreenRenderer.Context(buffer, m, xLeft, xRight, yTop, yBottom, frontZ, layer);
      c.rect(-1000.0F, -1000.0F, 2000.0F, 2000.0F, 1, 12, 20, 52, true);
      float t = (float)elapsedMs / 1000.0F;
      Minecraft mc = Minecraft.m_91087_();
      Font font = mc.f_91062_;
      List<Component> news = NewsClient.headlines();
      int idx = (int)(elapsedMs / 6500L % news.size());
      Component headline = news.get(news.size() - 1 - idx);
      c.rect(0.0F, 0.0F, 128.0F, 14.0F, 2, 200, 30, 40, false);
      c.text(font, Component.m_237113_("HS NEWS").m_130940_(ChatFormatting.BOLD), 6.0F, 3.2F, 1.25F, 16777215, 3);
      boolean blink = (long)(t * 2.0F) % 2L == 0L;
      if (blink) {
         c.rect(88.0F, 5.0F, 94.0F, 11.0F, 3, 255, 255, 255, false);
      }

      c.text(font, Component.m_237115_("news.live"), 98.0F, 4.2F, 0.8F, 16777215, 3);
      c.rect(8.0F, 58.0F, 44.0F, 100.0F, 2, 24, 30, 60, false);
      c.rect(21.0F, 58.0F, 31.0F, 78.0F, 3, 245, 245, 250, false);
      c.rect(25.0F, 60.0F, 27.0F, 76.0F, 4, 200, 30, 40, false);
      c.rect(15.0F, 32.0F, 37.0F, 58.0F, 3, 240, 200, 160, false);
      c.rect(14.0F, 28.0F, 38.0F, 36.0F, 4, 70, 46, 34, false);
      c.rect(19.0F, 43.0F, 23.0F, 46.0F, 4, 20, 20, 24, false);
      c.rect(29.0F, 43.0F, 33.0F, 46.0F, 4, 20, 20, 24, false);
      int open = 1 + (int)(t * 9.0F % 2.0F) * 2;
      c.rect(22.0F, 51.0F, 30.0F, 51 + open, 4, 130, 40, 44, false);
      c.rect(0.0F, 94.0F, 62.0F, 112.0F, 5, 112, 82, 52, false);
      c.rect(0.0F, 94.0F, 62.0F, 96.0F, 6, 150, 112, 76, false);
      c.rect(22.0F, 99.0F, 40.0F, 108.0F, 6, 0, 110, 220, false);
      c.text(font, Component.m_237113_("HS").m_130940_(ChatFormatting.BOLD), 26.0F, 100.5F, 1.0F, 16777215, 7);
      c.rect(48.0F, 18.0F, 124.0F, 66.0F, 2, 240, 242, 248, false);
      c.rect(48.0F, 18.0F, 88.0F, 26.0F, 3, 200, 30, 40, false);
      c.text(font, Component.m_237115_("news.breaking"), 50.0F, 19.2F, 0.62F, 16777215, 4);
      List<FormattedCharSequence> lines = font.m_92923_(headline, 118);

      for (int i = 0; i < lines.size() && i < 5; i++) {
         c.text(font, lines.get(i), 51.0F, 29.0F + i * 7.4F, 0.62F, 1316924, 4);
      }

      c.rect(48.0F, 70.0F, 124.0F, 92.0F, 2, 30, 60, 130, false);
      weatherIcon(c, t);
      c.text(font, NewsClient.weather(), 68.0F, 73.0F, 0.58F, 16777215, 4);
      c.text(font, Component.m_237110_("news.time", new Object[]{NewsClient.clock()}), 68.0F, 83.0F, 0.62F, 16765500, 4);
      c.rect(0.0F, 114.0F, 128.0F, 128.0F, 2, 8, 12, 36, false);
      c.rect(0.0F, 114.0F, 18.0F, 128.0F, 3, 200, 30, 40, false);
      c.text(font, Component.m_237113_("HS").m_130940_(ChatFormatting.BOLD), 4.0F, 117.5F, 0.9F, 16777215, 4);
      StringBuilder all = new StringBuilder();

      for (int i = news.size() - 1; i >= 0; i--) {
         all.append(news.get(i).getString()).append("   •   ");
      }

      String ticker = all.toString();
      int visible = 34;
      int start = (int)(elapsedMs / 140L % ticker.length());
      StringBuilder window = new StringBuilder();

      for (int i = 0; i < visible; i++) {
         window.append(ticker.charAt((start + i) % ticker.length()));
      }

      c.text(font, Component.m_237113_(window.toString()), 21.0F, 118.5F, 0.55F, 16777215, 4);
   }

   private static void weatherIcon(NewsScreenRenderer.Context c, float t) {
      if (NewsClient.isThundering()) {
         c.rect(52.0F, 74.0F, 64.0F, 82.0F, 3, 90, 96, 110, false);
         c.rect(57.0F, 82.0F, 60.0F, 86.0F, 4, 255, 220, 40, false);
         c.rect(55.0F, 85.0F, 58.0F, 89.0F, 4, 255, 220, 40, false);
      } else if (NewsClient.isRaining()) {
         c.rect(52.0F, 74.0F, 64.0F, 82.0F, 3, 190, 198, 212, false);

         for (int i = 0; i < 3; i++) {
            float dy = (t * 12.0F + i * 3) % 6.0F;
            c.rect(54 + i * 4, 83.0F + dy, 55.2F + i * 4, 85.0F + dy, 4, 120, 190, 255, false);
         }
      } else {
         c.rect(54.0F, 74.0F, 62.0F, 82.0F, 3, 255, 205, 50, false);
         c.rect(57.0F, 71.0F, 59.0F, 73.0F, 3, 255, 205, 50, false);
         c.rect(57.0F, 83.0F, 59.0F, 85.0F, 3, 255, 205, 50, false);
         c.rect(51.0F, 77.0F, 53.0F, 79.0F, 3, 255, 205, 50, false);
         c.rect(63.0F, 77.0F, 65.0F, 79.0F, 3, 255, 205, 50, false);
      }
   }

   static final class Context {
      final MultiBufferSource buffer;
      final Matrix4f m;
      final float xSquareLeft;
      final float xRight;
      final float xLeft;
      final float yTop;
      final float yBottom;
      final float u;
      final float frontZ;
      final float layer;

      Context(MultiBufferSource buffer, Matrix4f m, float xLeft, float xRight, float yTop, float yBottom, float frontZ, float layer) {
         this.buffer = buffer;
         this.m = m;
         this.xLeft = xLeft;
         this.xRight = xRight;
         this.yTop = yTop;
         this.yBottom = yBottom;
         float side = yTop - yBottom;
         this.xSquareLeft = (xLeft + xRight) / 2.0F + side / 2.0F;
         this.u = side / 128.0F;
         this.frontZ = frontZ;
         this.layer = layer;
      }

      float z(int level) {
         return this.frontZ - (2 + level) * this.layer;
      }

      void rect(float vx0, float vy0, float vx1, float vy1, int level, int r, int g, int b, boolean full) {
         VertexConsumer vc = this.buffer.m_6299_(RenderType.m_110497_(NewsScreenRenderer.WHITE));
         float zz = this.z(level) / 16.0F;
         float xl;
         float xr;
         float yt;
         float yb;
         if (full) {
            xl = this.xLeft;
            xr = this.xRight;
            yt = this.yTop;
            yb = this.yBottom;
         } else {
            xl = this.xSquareLeft - vx0 * this.u;
            xr = this.xSquareLeft - vx1 * this.u;
            yt = this.yTop - vy0 * this.u;
            yb = this.yTop - vy1 * this.u;
         }

         vc.m_252986_(this.m, xl / 16.0F, yt / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(0.0F, 0.0F).m_85969_(15728880).m_5752_();
         vc.m_252986_(this.m, xl / 16.0F, yb / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(0.0F, 1.0F).m_85969_(15728880).m_5752_();
         vc.m_252986_(this.m, xr / 16.0F, yb / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(1.0F, 1.0F).m_85969_(15728880).m_5752_();
         vc.m_252986_(this.m, xr / 16.0F, yt / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(1.0F, 0.0F).m_85969_(15728880).m_5752_();
      }

      void text(Font font, Component text, float vx, float vy, float scale, int color, int level) {
         Matrix4f tm = this.textMatrix(vx, vy, scale, level);
         font.m_272077_(text, 0.0F, 0.0F, 0xFF000000 | color, false, tm, this.buffer, DisplayMode.NORMAL, 0, 15728880);
      }

      void text(Font font, FormattedCharSequence text, float vx, float vy, float scale, int color, int level) {
         Matrix4f tm = this.textMatrix(vx, vy, scale, level);
         font.m_272191_(text, 0.0F, 0.0F, 0xFF000000 | color, false, tm, this.buffer, DisplayMode.NORMAL, 0, 15728880);
      }

      private Matrix4f textMatrix(float vx, float vy, float scale, int level) {
         float s = this.u * scale / 16.0F;
         float x = (this.xSquareLeft - vx * this.u) / 16.0F;
         float y = (this.yTop - vy * this.u) / 16.0F;
         return new Matrix4f(this.m).translate(x, y, (this.z(level) - this.layer * 0.5F) / 16.0F).scale(-s, -s, 1.0F);
      }
   }
}
