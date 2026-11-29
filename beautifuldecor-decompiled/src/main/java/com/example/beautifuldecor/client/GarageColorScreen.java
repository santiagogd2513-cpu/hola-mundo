package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.GarageColors;
import com.example.beautifuldecor.network.GarageColorPacket;
import com.example.beautifuldecor.network.ModMessages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class GarageColorScreen extends Screen {
   private static final int W = 320;
   private static final int H = 240;
   private static final int MAIN_TABS = 3;
   private static final int LIST_ROW = 17;
   private static final String[] CHANNEL_KEYS = new String[]{
      "gui.beautifuldecor.garage.red", "gui.beautifuldecor.garage.green", "gui.beautifuldecor.garage.blue"
   };
   private static final int[] CHANNEL_COLORS = new int[]{-2075307, -11156374, -11171616};
   private static final int[] PRESETS = new int[]{
      16777215, 13158608, 7041146, 3027257, 1118481, 13507620, 15230234, 15909424, 4170573, 2074784, 3108830, 1781611, 8011729, 15231669, 9132587, 14207136
   };
   private static final int TRACK_X = 56;
   private static final int TRACK_W = 104;
   private final BlockPos origin;
   private final int[] colors;
   private int slot = 0;
   private boolean listOpen;
   private int dragging = -1;
   private boolean updatingBox;
   private EditBox hexBox;
   private int left;
   private int top;

   public GarageColorScreen(BlockPos origin, int[] colors) {
      super(Component.m_237115_("gui.beautifuldecor.garage.title"));
      this.origin = origin;
      this.colors = (int[])colors.clone();
   }

   protected void m_7856_() {
      super.m_7856_();
      this.left = (this.f_96543_ - 320) / 2;
      this.top = (this.f_96544_ - 240) / 2;
      this.hexBox = new EditBox(this.f_96547_, this.left + 44, this.top + 130, 64, 16, Component.m_237119_());
      this.hexBox.m_94199_(6);
      this.hexBox.m_94153_(s -> s.matches("[0-9a-fA-F]{0,6}"));
      this.hexBox.m_94151_(this::onHexChanged);
      this.hexBox.f_93624_ = !this.listOpen;
      this.m_142416_(this.hexBox);
      this.syncHex();
   }

   public boolean m_7043_() {
      return false;
   }

   private static String slotName(int slot) {
      return DarkUi.tr("gui.beautifuldecor.garage." + GarageColors.slotKey(slot));
   }

   private int tabWidth() {
      return 67;
   }

   private int tabX(int i) {
      return this.left + 16 + i * (this.tabWidth() + 6);
   }

   private void setListOpen(boolean open) {
      this.listOpen = open;
      this.dragging = -1;
      if (this.hexBox != null) {
         this.hexBox.f_93624_ = !open;
         if (open) {
            this.hexBox.m_93692_(false);
         }
      }
   }

   private int listX() {
      return this.left + 16;
   }

   private int listY(int i) {
      return this.top + 64 + 4 + i * 17;
   }

   private int listWidth() {
      return 174;
   }

   public boolean m_7933_(int keyCode, int scanCode, int modifiers) {
      if (this.listOpen && keyCode == 256) {
         this.setListOpen(false);
         return true;
      } else {
         return super.m_7933_(keyCode, scanCode, modifiers);
      }
   }

   private int channel(int c) {
      return this.colors[this.slot] >> 16 - 8 * c & 0xFF;
   }

   private void setChannel(int c, int value) {
      int shift = 16 - 8 * c;
      this.colors[this.slot] = this.colors[this.slot] & ~(255 << shift) | Mth.m_14045_(value, 0, 255) << shift;
      this.syncHex();
   }

   private void syncHex() {
      if (this.hexBox != null) {
         this.updatingBox = true;
         this.hexBox.m_94144_(String.format("%06X", this.colors[this.slot]));
         this.updatingBox = false;
      }
   }

   private void onHexChanged(String text) {
      if (!this.updatingBox && text.length() == 6) {
         this.colors[this.slot] = Integer.parseInt(text, 16);
      }
   }

   private int sliderY(int c) {
      return this.top + 68 + c * 20;
   }

   private void dragTo(double mouseX) {
      if (this.dragging >= 0) {
         this.setChannel(this.dragging, (int)Math.round((mouseX - (this.left + 56)) / 104.0 * 255.0));
      }
   }

   public boolean m_6375_(double mx, double my, int button) {
      if (button == 0) {
         for (int i = 0; i <= 3; i++) {
            if (DarkUi.inside(mx, my, this.tabX(i), this.top + 36, this.tabWidth(), 20)) {
               this.hexBox.m_93692_(false);
               if (i == 3) {
                  this.setListOpen(!this.listOpen);
               } else {
                  this.slot = i;
                  this.setListOpen(false);
                  this.syncHex();
               }

               return true;
            }
         }

         if (this.listOpen) {
            for (int ix = 0; ix < 8; ix++) {
               if (DarkUi.inside(mx, my, this.listX(), this.listY(ix), this.listWidth(), 16)) {
                  this.slot = ix;
                  this.setListOpen(false);
                  this.syncHex();
                  return true;
               }
            }

            if (!DarkUi.inside(mx, my, this.left + 16, this.top + 208, 288, 20) && !DarkUi.inside(mx, my, this.left + 200, this.top + 176, 100, 18)) {
               return true;
            }
         }

         for (int c = 0; c < 3; c++) {
            if (DarkUi.inside(mx, my, this.left + 56 - 3, this.sliderY(c), 110, 14)) {
               this.dragging = c;
               this.dragTo(mx);
               return true;
            }
         }

         for (int ixx = 0; ixx < PRESETS.length; ixx++) {
            if (DarkUi.inside(mx, my, this.presetX(ixx), this.presetY(ixx), 16, 16)) {
               this.colors[this.slot] = PRESETS[ixx];
               this.syncHex();
               return true;
            }
         }

         if (DarkUi.inside(mx, my, this.left + 200, this.top + 176, 100, 18)) {
            this.colors[this.slot] = GarageColors.defaults()[this.slot];
            this.syncHex();
            return true;
         }

         if (DarkUi.inside(mx, my, this.left + 16, this.top + 208, 96, 20)) {
            ModMessages.sendToServer(new GarageColorPacket(this.origin, this.colors));
            this.m_7379_();
            return true;
         }

         if (DarkUi.inside(mx, my, this.left + 120, this.top + 208, 96, 20)) {
            System.arraycopy(GarageColors.defaults(), 0, this.colors, 0, 8);
            this.syncHex();
            return true;
         }

         if (DarkUi.inside(mx, my, this.left + 224, this.top + 208, 80, 20)) {
            this.m_7379_();
            return true;
         }
      }

      return super.m_6375_(mx, my, button);
   }

   public boolean m_7979_(double mx, double my, int button, double dx, double dy) {
      if (this.dragging >= 0 && button == 0) {
         this.dragTo(mx);
         return true;
      } else {
         return super.m_7979_(mx, my, button, dx, dy);
      }
   }

   public boolean m_6348_(double mx, double my, int button) {
      this.dragging = -1;
      return super.m_6348_(mx, my, button);
   }

   private int presetX(int i) {
      return this.left + 16 + i % 8 * 20;
   }

   private int presetY(int i) {
      return this.top + 156 + i / 8 * 22;
   }

   private static int opaque(int rgb) {
      return 0xFF000000 | rgb;
   }

   private static int dim(int rgb, double f) {
      int r = (int)((rgb >> 16 & 0xFF) * f);
      int g = (int)((rgb >> 8 & 0xFF) * f);
      int b = (int)((rgb & 0xFF) * f);
      return opaque(r << 16 | g << 8 | b);
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      gui.m_280509_(0, 0, this.f_96543_, this.f_96544_, -1275068416);
      DarkUi.panel(gui, this.left, this.top, 320, 240, 30);
      gui.m_280430_(this.f_96547_, this.f_96539_, this.left + 16, this.top + 11, -13058568);

      for (int i = 0; i <= 3; i++) {
         int x = this.tabX(i);
         int y = this.top + 36;
         boolean hover = DarkUi.inside(mouseX, mouseY, x, y, this.tabWidth(), 20);
         if (i == 3) {
            DarkUi.button(gui, this.f_96547_, x, y, this.tabWidth(), 20, DarkUi.tr("gui.beautifuldecor.garage.others"), hover, this.listOpen || this.slot >= 3);
         } else {
            DarkUi.button(gui, this.f_96547_, x, y, this.tabWidth(), 20, slotName(i), hover, !this.listOpen && i == this.slot);
            gui.m_280509_(x + 3, y + 4, x + 15, y + 16, -16777216);
            gui.m_280509_(x + 4, y + 5, x + 14, y + 15, opaque(this.colors[i]));
         }
      }

      if (this.listOpen) {
         this.renderList(gui, mouseX, mouseY);
      } else {
         gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.garage.editing", slotName(this.slot)), this.left + 16, this.top + 58, -7563867);
         this.renderEditor(gui, mouseX, mouseY);
      }

      gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.garage.preview"), this.left + 200, this.top + 60, -7563867);
      this.drawPreview(gui, this.left + 200, this.top + 72, this.slot == 6);
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 200,
         this.top + 176,
         100,
         18,
         DarkUi.tr("gui.beautifuldecor.garage.original"),
         DarkUi.inside(mouseX, mouseY, this.left + 200, this.top + 176, 100, 18),
         false
      );
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 16,
         this.top + 208,
         96,
         20,
         DarkUi.tr("gui.beautifuldecor.garage.apply"),
         DarkUi.inside(mouseX, mouseY, this.left + 16, this.top + 208, 96, 20),
         true
      );
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 120,
         this.top + 208,
         96,
         20,
         DarkUi.tr("gui.beautifuldecor.garage.reset"),
         DarkUi.inside(mouseX, mouseY, this.left + 120, this.top + 208, 96, 20),
         false
      );
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 224,
         this.top + 208,
         80,
         20,
         DarkUi.tr("gui.beautifuldecor.garage.cancel"),
         DarkUi.inside(mouseX, mouseY, this.left + 224, this.top + 208, 80, 20),
         false
      );
      super.m_88315_(gui, mouseX, mouseY, partialTick);
   }

   private void renderEditor(GuiGraphics gui, int mouseX, int mouseY) {
      for (int c = 0; c < 3; c++) {
         int y = this.sliderY(c);
         int trackX = this.left + 56;
         gui.m_280488_(this.f_96547_, DarkUi.tr(CHANNEL_KEYS[c]), this.left + 16, y + 3, -1512720);
         gui.m_280509_(trackX - 1, y + 4, trackX + 104 + 1, y + 10, -13880772);
         gui.m_280509_(trackX, y + 5, trackX + 104, y + 9, -14473168);
         int filled = (int)Math.round(this.channel(c) / 255.0 * 104.0);
         gui.m_280509_(trackX, y + 5, trackX + filled, y + 9, CHANNEL_COLORS[c]);
         gui.m_280509_(trackX + filled - 2, y + 1, trackX + filled + 2, y + 13, -1512720);
         gui.m_280488_(this.f_96547_, String.valueOf(this.channel(c)), trackX + 104 + 8, y + 3, -7563867);
      }

      gui.m_280488_(this.f_96547_, "HEX #", this.left + 16, this.top + 134, -7563867);
      gui.m_280509_(this.left + 114, this.top + 129, this.left + 132, this.top + 147, -13880772);
      gui.m_280509_(this.left + 115, this.top + 130, this.left + 131, this.top + 146, opaque(this.colors[this.slot]));

      for (int i = 0; i < PRESETS.length; i++) {
         int x = this.presetX(i);
         int y = this.presetY(i);
         boolean selected = PRESETS[i] == this.colors[this.slot];
         gui.m_280509_(x - 1, y - 1, x + 17, y + 17, selected ? -13058568 : (DarkUi.inside(mouseX, mouseY, x, y, 16, 16) ? -1512720 : -13880772));
         gui.m_280509_(x, y, x + 16, y + 16, opaque(PRESETS[i]));
      }
   }

   private void renderList(GuiGraphics gui, int mouseX, int mouseY) {
      int count = 8;
      gui.m_280509_(this.left + 12, this.top + 64, this.left + 16 + this.listWidth() + 4, this.top + 64 + count * 17 + 8, -13880772);
      gui.m_280509_(this.left + 13, this.top + 65, this.left + 16 + this.listWidth() + 3, this.top + 64 + count * 17 + 7, -14999770);

      for (int i = 0; i < count; i++) {
         int x = this.listX();
         int y = this.listY(i);
         int w = this.listWidth();
         boolean hover = DarkUi.inside(mouseX, mouseY, x, y, w, 16);
         boolean selected = i == this.slot;
         gui.m_280509_(x, y, x + w, y + 17 - 1, selected ? -13058568 : -13880772);
         gui.m_280509_(x + 1, y + 1, x + w - 1, y + 17 - 2, selected ? -15840669 : (hover ? -13683134 : -14473168));
         gui.m_280509_(x + 3, y + 3, x + 14, y + 17 - 4, -16777216);
         gui.m_280509_(x + 4, y + 4, x + 13, y + 17 - 5, opaque(this.colors[i]));
         gui.m_280488_(this.f_96547_, slotName(i), x + 20, y + 4, !hover && !selected ? -3551270 : -1512720);
      }
   }

   private void drawPreview(GuiGraphics gui, int x, int y, boolean inside) {
      int body = GarageColors.visible(0, this.colors[0]);
      int accent = GarageColors.visible(1, this.colors[1]);
      int frame = GarageColors.visible(2, this.colors[2]);
      int window = this.colors[3] & 16777215;
      int handle = this.colors[4] & 16777215;
      int seal = this.colors[5] & 16777215;
      int hardware = this.colors[6] & 16777215;
      int vents = this.colors[7] & 16777215;
      gui.m_280509_(x - 1, y - 1, x + 101, y + 97, -13880772);
      gui.m_280509_(x, y, x + 100, y + 96, -16052976);
      gui.m_280509_(x, y, x + 8, y + 96, opaque(frame));
      gui.m_280509_(x + 92, y, x + 100, y + 96, opaque(frame));
      gui.m_280509_(x + 6, y, x + 8, y + 96, opaque(accent));
      gui.m_280509_(x + 92, y, x + 94, y + 96, opaque(accent));
      int leaf = inside ? GarageColors.inside(this.colors[0]) : body;
      gui.m_280509_(x + 8, y + 14, x + 92, y + 96, opaque(leaf));

      for (int k = 1; k < 4; k++) {
         gui.m_280509_(x + 8, y + 14 + 20 * k, x + 92, y + 15 + 20 * k, dim(leaf, 0.55));
      }

      int glass = inside ? dim(GarageColors.windowInside(window), 0.8) : dim(window, 0.38);

      for (int i = 0; i < 5; i++) {
         gui.m_280509_(x + 12 + i * 16, y + 19, x + 24 + i * 16, y + 27, glass);
      }

      if (inside) {
         for (int row = 0; row < 3; row++) {
            int hy = y + 30 + row * 22;

            for (int col = 0; col < 3; col++) {
               gui.m_280509_(x + 12 + col * 34, hy, x + 20 + col * 34, hy + 6, dim(hardware, 0.35));
            }

            gui.m_280509_(x + 9, hy + 1, x + 13, hy + 5, dim(hardware, 0.55));
            gui.m_280509_(x + 87, hy + 1, x + 91, hy + 5, dim(hardware, 0.55));
         }
      } else {
         gui.m_280509_(x + 8, y + 76, x + 92, y + 78, opaque(accent));
         gui.m_280509_(x + 40, y + 82, x + 60, y + 84, opaque(handle));
         gui.m_280509_(x + 47, y + 87, x + 51, y + 91, dim(handle, 0.3));
      }

      gui.m_280509_(x + 8, y + 92, x + 92, y + 96, dim(seal, 0.55));
      gui.m_280509_(x, y, x + 100, y + 14, opaque(body));
      gui.m_280509_(x, y + 10, x + 100, y + 12, opaque(accent));
      gui.m_280509_(x, y + 12, x + 100, y + 14, dim(vents, 0.9));

      for (int k = 0; k < 6; k++) {
         gui.m_280509_(x + 10 + k * 3, y + 2, x + 11 + k * 3, y + 6, opaque(vents));
      }
   }
}
