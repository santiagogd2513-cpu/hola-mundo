package com.example.beautifuldecor.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;

final class DarkButton extends Button {
   private DarkButton(int x, int y, int w, int h, Component msg, OnPress press) {
      super(x, y, w, h, msg, press, Button.f_252438_);
   }

   static DarkButton.Builder of(Component msg, OnPress press) {
      return new DarkButton.Builder(msg, press);
   }

   protected void m_87963_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      Font font = Minecraft.m_91087_().f_91062_;
      boolean hover = this.m_198029_();
      int x = this.m_252754_();
      int y = this.m_252907_();
      int fill = !this.f_93623_ ? -14473168 : (hover ? -15439734 : -15840669);
      gui.m_280509_(x, y, x + this.f_93618_, y + this.f_93619_, !this.f_93623_ ? -13880772 : -13058568);
      gui.m_280509_(x + 1, y + 1, x + this.f_93618_ - 1, y + this.f_93619_ - 1, fill);
      String label = font.m_92834_(this.m_6035_().getString(), this.f_93618_ - 6);
      gui.m_280056_(font, label, x + (this.f_93618_ - font.m_92895_(label)) / 2, y + (this.f_93619_ - 8) / 2 + 1, !this.f_93623_ ? -10590603 : -1512720, false);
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
