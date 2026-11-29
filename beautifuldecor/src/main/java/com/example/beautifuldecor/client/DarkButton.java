package com.example.beautifuldecor.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;

final class DarkButton extends Button {
   private DarkButton(int x, int y, int w, int h, Component msg, OnPress press) {
      super(x, y, w, h, msg, press, Button.DEFAULT_NARRATION);
   }

   static DarkButton.Builder of(Component msg, OnPress press) {
      return new DarkButton.Builder(msg, press);
   }

   protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      Font font = Minecraft.getInstance().font;
      boolean hover = this.isHoveredOrFocused();
      int x = this.getX();
      int y = this.getY();
      int fill = !this.active ? -14473168 : (hover ? -15439734 : -15840669);
      gui.fill(x, y, x + this.width, y + this.height, !this.active ? -13880772 : -13058568);
      gui.fill(x + 1, y + 1, x + this.width - 1, y + this.height - 1, fill);
      String label = font.plainSubstrByWidth(this.getMessage().getString(), this.width - 6);
      gui.drawString(font, label, x + (this.width - font.width(label)) / 2, y + (this.height - 8) / 2 + 1, !this.active ? -10590603 : -1512720, false);
   }

   static final class Builder {
      private final Component msg;
      private final OnPress press;
      private int x;
      private int y;
      private int w = 150;
      private int h = 20;

      private Builder(Component msg, OnPress press) {
         this.msg = msg;
         this.press = press;
      }

      DarkButton.Builder bounds(int x, int y, int w, int h) {
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
         return this;
      }

      Button build() {
         return new DarkButton(this.x, this.y, this.w, this.h, this.msg, this.press);
      }
   }
}
