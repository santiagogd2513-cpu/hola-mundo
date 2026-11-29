package com.example.beautifuldecor.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

public final class LotteryScreenRenderer {
   private LotteryScreenRenderer() {
   }

   public static void draw(
      MultiBufferSource buffer, Matrix4f m, float xLeft, float xRight, float yTop, float yBottom, float frontZ, float layer, long elapsedMs
   ) {
      NewsScreenRenderer.Context c = new NewsScreenRenderer.Context(buffer, m, xLeft, xRight, yTop, yBottom, frontZ, layer);
      Font font = Minecraft.getInstance().font;
      float t = (float)elapsedMs / 1000.0F;
      c.rect(-1000.0F, -1000.0F, 2000.0F, 2000.0F, 1, 8, 70, 40, true);
      c.rect(0.0F, 0.0F, 128.0F, 15.0F, 2, 250, 200, 30, false);
      c.text(font, Component.translatable("lottery.title").withStyle(ChatFormatting.BOLD), 6.0F, 3.6F, 1.15F, 3810816, 3);
      c.text(font, Component.translatable("lottery.draw", new Object[]{LotteryClient.draw() - 1}), 86.0F, 5.5F, 0.6F, 3810816, 3);
      c.text(font, Component.translatable("lottery.last"), 6.0F, 19.0F, 0.66F, 16777215, 3);
      String num = LotteryClient.numberText(LotteryClient.lastNumber());
      boolean spinning = LotteryClient.lastNumber() >= 0 && elapsedMs < 2500L;

      for (int i = 0; i < 3; i++) {
         float x = 6 + i * 25;
         c.rect(x, 28.0F, x + 22.0F, 54.0F, 3, 240, 240, 245, false);
         c.rect(x + 2.0F, 30.0F, x + 20.0F, 52.0F, 4, 225, 40, 50, false);
         String d = spinning && elapsedMs < 700 + i * 600 ? String.valueOf((int)((elapsedMs / 70L + i * 3) % 10L)) : String.valueOf(num.charAt(i));
         c.text(font, Component.literal(d).withStyle(ChatFormatting.BOLD), x + 7.0F, 36.0F, 1.3F, 16777215, 5);
      }

      c.rect(84.0F, 28.0F, 106.0F, 54.0F, 3, 240, 240, 245, false);
      c.rect(86.0F, 30.0F, 104.0F, 52.0F, 4, 30, 90, 220, false);
      c.text(font, Component.literal(LotteryClient.classLetter(LotteryClient.lastClass())).withStyle(ChatFormatting.BOLD), 91.0F, 36.0F, 1.3F, 16777215, 5);
      c.rect(4.0F, 60.0F, 124.0F, 104.0F, 2, 4, 40, 24, false);
      c.text(font, Component.translatable("lottery.prize.1"), 8.0F, 64.0F, 0.58F, 8188159, 4);
      c.text(font, Component.translatable("lottery.prize.2"), 8.0F, 76.0F, 0.58F, 16765500, 4);
      c.text(font, Component.translatable("lottery.prize.3"), 8.0F, 88.0F, 0.58F, 13685980, 4);
      int min = LotteryClient.minutesLeft();
      c.rect(0.0F, 108.0F, 128.0F, 128.0F, 2, 250, 200, 30, false);
      c.text(
         font,
         min < 0 ? Component.translatable("lottery.soon") : Component.translatable("lottery.next", new Object[]{Math.max(1, min)}),
         6.0F,
         111.0F,
         0.68F,
         3810816,
         4
      );
      c.text(font, Component.translatable("lottery.buy"), 6.0F, 119.0F, 0.55F, 3810816, 4);

      for (int i = 0; i < 10; i++) {
         float fx = (i * 37 + t * 20.0F) % 128.0F;
         float fy = 16.0F + (i * 53 + t * 30.0F) % 90.0F;
         if (fy < 58.0F || fx > 110.0F) {
            c.rect(fx, fy, fx + 2.0F, fy + 2.0F, 6, i % 2 == 0 ? 255 : 80, i % 3 == 0 ? 220 : 80, i % 2 == 0 ? 60 : 255, false);
         }
      }
   }
}
