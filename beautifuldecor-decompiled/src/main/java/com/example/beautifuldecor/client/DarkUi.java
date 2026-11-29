package com.example.beautifuldecor.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class DarkUi {
   static final int DIM = -1275068416;
   static final int PANEL = -15460580;
   static final int HEADER = -14999770;
   static final int BORDER = -13880772;
   static final int BUTTON = -14473168;
   static final int BUTTON_HOVER = -13683134;
   static final int BUTTON_ACTIVE = -15840669;
   static final int TEXT = -1512720;
   static final int MUTED = -7563867;
   static final int ACCENT = -13058568;
   static final int OK = -13315175;
   static final int WARN = -278748;

   private DarkUi() {
   }

   static void backdrop(GuiGraphics gui, int sw, int sh, int x, int y, int w, int h) {
      gui.m_280509_(0, 0, sw, sh, -1275068416);
      panel(gui, x, y, w, h, 0);
   }

   static String tr(String key, Object... args) {
      return Component.m_237110_(key, args).getString();
   }

   static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   static void panel(GuiGraphics gui, int x, int y, int w, int h, int headerHeight) {
      gui.m_280509_(x - 1, y - 1, x + w + 1, y + h + 1, -13880772);
      gui.m_280509_(x, y, x + w, y + h, -15460580);
      if (headerHeight > 0) {
         gui.m_280509_(x, y, x + w, y + headerHeight, -14999770);
         gui.m_280509_(x, y + headerHeight, x + w, y + headerHeight + 1, -13880772);
      }
   }

   static void button(GuiGraphics gui, Font font, int x, int y, int w, int h, String label, boolean hover, boolean active) {
      int fill = active ? -15840669 : (hover ? -13683134 : -14473168);
      gui.m_280509_(x, y, x + w, y + h, active ? -13058568 : -13880772);
      gui.m_280509_(x + 1, y + 1, x + w - 1, y + h - 1, fill);
      int color = active ? -1512720 : (hover ? -1512720 : -3551270);
      gui.m_280488_(font, label, x + (w - font.m_92895_(label)) / 2, y + (h - 8) / 2 + 1, color);
   }
}
