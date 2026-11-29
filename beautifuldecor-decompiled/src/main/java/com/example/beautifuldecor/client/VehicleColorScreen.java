package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.PaintableVehicle;
import com.example.beautifuldecor.entity.SkinnableVehicle;
import com.example.beautifuldecor.entity.VehiclePaint;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.VehiclePaintPacket;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class VehicleColorScreen extends Screen {
   private static final double PICK_RANGE = 8.0;
   private static final int W = 272;
   private static final int H = 242;
   private static final String[] TAB_KEYS = new String[]{
      "gui.beautifuldecor.vehicle.body", "gui.beautifuldecor.vehicle.handle", "gui.beautifuldecor.vehicle.rim"
   };
   private static final String[] CHANNEL_KEYS = new String[]{
      "gui.beautifuldecor.garage.red", "gui.beautifuldecor.garage.green", "gui.beautifuldecor.garage.blue"
   };
   private static final int[] CHANNEL_COLORS = new int[]{-2075307, -11156374, -11171616};
   private static final int[] PRESETS = new int[]{
      16777215, 13158608, 7041146, 3027257, 1118481, 13507620, 15230234, 15909424, 4170573, 2074784, 3108830, 1781611, 8011729, 15231669, 9132587, 14207136
   };
   private static final int TRACK_X = 56;
   private static final int TRACK_W = 136;
   private static final int LIST_ROW = 17;
   private static final int LIST_TOP = 64;
   private final Entity entity;
   private final PaintableVehicle vehicle;
   private final int[] colors = new int[17];
   private final int[] channels;
   private int channel;
   private boolean listOpen;
   private int dragging = -1;
   private boolean updatingBox;
   private EditBox hexBox;
   private int left;
   private int top;

   public VehicleColorScreen(Entity entity, PaintableVehicle vehicle) {
      super(Component.m_237115_("gui.beautifuldecor.vehicle.title"));
      this.entity = entity;
      this.vehicle = vehicle;
      int[] now = VehiclePaint.colors(vehicle);
      int count = 0;

      for (int ch = 0; ch < 17; ch++) {
         this.colors[ch] = now[ch];
         if (ch < 3 && vehicle.paintKind().has(ch)) {
            count++;
         }
      }

      this.channels = new int[count];
      int i = 0;

      for (int chx = 0; chx < 3; chx++) {
         if (vehicle.paintKind().has(chx)) {
            this.channels[i++] = chx;
         }
      }

      this.channel = this.channels.length == 0 ? 0 : this.channels[0];
   }

   public static boolean tryOpen(Minecraft minecraft, double blockDistance) {
      LocalPlayer player = minecraft.f_91074_;
      ClientLevel level = minecraft.f_91073_;
      if (player != null && level != null && minecraft.m_91288_() == player) {
         Entity ridden = player.m_20202_();
         Vec3 eye = player.m_20299_(1.0F);
         Vec3 look = player.m_20252_(1.0F);
         double range = Math.min(8.0, blockDistance);
         Vec3 end = eye.m_82520_(look.f_82479_ * range, look.f_82480_ * range, look.f_82481_ * range);
         Entity best = null;
         double bestSqr = range * range;

         for (Entity e : level.m_6249_(player, new AABB(eye, end).m_82400_(3.0), x -> x instanceof PaintableVehicle && !x.m_213877_() && x != ridden)) {
            Optional<Vec3> hit = e.m_20191_().m_82377_(1.0, 0.3, 1.0).m_82371_(eye, end);
            if (hit.isPresent()) {
               double d = eye.m_82557_(hit.get());
               if (d < bestSqr) {
                  best = e;
                  bestSqr = d;
               }
            }
         }

         if (best != null) {
            BlockHitResult wall = level.m_45547_(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, player));
            if (wall.m_6662_() == Type.BLOCK && eye.m_82557_(wall.m_82450_()) < bestSqr - 0.01) {
               best = null;
            }
         }

         if (best == null && blockDistance == 1.0 / 0.0 && ridden instanceof PaintableVehicle) {
            best = ridden;
         }

         if (best instanceof PaintableVehicle paintable) {
            minecraft.m_91152_(new VehicleColorScreen(best, paintable));
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   protected void m_7856_() {
      super.m_7856_();
      this.left = this.f_96543_ >= 422 ? this.f_96543_ - 272 - 10 : (this.f_96543_ - 272) / 2;
      this.top = Math.max(2, (this.f_96544_ - 242) / 2);
      this.hexBox = new EditBox(this.f_96547_, this.left + 44, this.top + 134, 64, 16, Component.m_237119_());
      this.hexBox.m_94199_(6);
      this.hexBox.m_94153_(s -> s.matches("[0-9a-fA-F]{0,6}"));
      this.hexBox.m_94151_(this::onHexChanged);
      this.hexBox.f_93624_ = !this.listOpen;
      this.m_142416_(this.hexBox);
      if (this.entity instanceof SkinnableVehicle skinnable && skinnable.skinCount() > 1) {
         this.m_142416_(
            Button.m_253074_(
                  Component.m_237115_("gui.beautifuldecor.skins.button"), b -> this.f_96541_.m_91152_(new VehicleSkinScreen(this.entity, skinnable, this))
               )
               .m_252987_(this.left + 272 - 96, this.top + 6, 80, 20)
               .m_253136_()
         );
      }

      this.syncHex();
      this.preview();
   }

   public boolean m_7043_() {
      return false;
   }

   public void m_86600_() {
      super.m_86600_();
      if (this.entity.m_213877_() || this.f_96541_ != null && this.f_96541_.f_91074_ != null && this.f_96541_.f_91074_.m_20280_(this.entity) > 900.0) {
         this.m_7379_();
      }
   }

   public void m_7861_() {
      this.vehicle.setPaintPreview(null);
      super.m_7861_();
   }

   private int current() {
      return this.channel;
   }

   private boolean hasOthers() {
      return this.vehicle.paintKind().extraCount() > 0;
   }

   private int tabCount() {
      return this.channels.length + (this.hasOthers() ? 1 : 0);
   }

   private boolean isOthersTab(int i) {
      return i >= this.channels.length;
   }

   private String channelName(int ch) {
      return ch < 3 ? DarkUi.tr(TAB_KEYS[ch]) : DarkUi.tr("gui.beautifuldecor.paint." + this.vehicle.paintKind().extraKey(ch - 3));
   }

   private int[] listChannels() {
      VehiclePaint.Kind kind = this.vehicle.paintKind();
      int[] out = new int[17];
      int n = 0;

      for (int ch = 0; ch < 17; ch++) {
         if (kind.has(ch)) {
            out[n++] = ch;
         }
      }

      return Arrays.copyOf(out, n);
   }

   private int listColumnWidth() {
      return 117;
   }

   private int listX(int i) {
      return this.left + 16 + i % 2 * (this.listColumnWidth() + 6);
   }

   private int listY(int i) {
      return this.top + 64 + 4 + i / 2 * 17;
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

   private int channel(int c) {
      return this.colors[this.current()] >> 16 - 8 * c & 0xFF;
   }

   private void setColor(int rgb) {
      this.colors[this.current()] = rgb & 16777215;
      this.syncHex();
      this.preview();
   }

   private void setChannel(int c, int value) {
      int shift = 16 - 8 * c;
      this.setColor(this.colors[this.current()] & ~(255 << shift) | Mth.m_14045_(value, 0, 255) << shift);
   }

   private void preview() {
      this.vehicle.setPaintPreview(this.colors);
   }

   private void syncHex() {
      if (this.hexBox != null) {
         this.updatingBox = true;
         this.hexBox.m_94144_(String.format("%06X", this.colors[this.current()] & 16777215));
         this.updatingBox = false;
      }
   }

   private void onHexChanged(String text) {
      if (!this.updatingBox && text.length() == 6) {
         this.colors[this.current()] = Integer.parseInt(text, 16);
         this.preview();
      }
   }

   private int sliderY(int c) {
      return this.top + 74 + c * 20;
   }

   private void dragTo(double mouseX) {
      if (this.dragging >= 0) {
         this.setChannel(this.dragging, (int)Math.round((mouseX - (this.left + 56)) / 136.0 * 255.0));
      }
   }

   private int tabWidth() {
      return (240 - 6 * (this.tabCount() - 1)) / Math.max(1, this.tabCount());
   }

   private int tabX(int i) {
      return this.left + 16 + i * (this.tabWidth() + 6);
   }

   private int presetX(int i) {
      return this.left + 16 + i % 8 * 26;
   }

   private int presetY(int i) {
      return this.top + 160 + i / 8 * 22;
   }

   private void applyAndClose() {
      int[] send = new int[17];

      for (int ch = 0; ch < 17; ch++) {
         send[ch] = VehiclePaint.clean(this.vehicle.paintKind(), ch, this.colors[ch]);
         this.vehicle.setPaintRaw(ch, send[ch]);
      }

      ModMessages.sendToServer(new VehiclePaintPacket(this.entity.m_19879_(), send));
      this.m_7379_();
   }

   private void restoreOriginals() {
      for (int ch = 0; ch < 17; ch++) {
         if (this.vehicle.paintKind().has(ch)) {
            this.colors[ch] = this.vehicle.paintKind().reference(ch);
         }
      }

      this.syncHex();
      this.preview();
   }

   public boolean m_7933_(int keyCode, int scanCode, int modifiers) {
      if (this.listOpen && keyCode == 256) {
         this.setListOpen(false);
         return true;
      } else if (!this.hexBox.m_93696_() && GarageKeys.COLORS.m_90832_(keyCode, scanCode)) {
         this.m_7379_();
         return true;
      } else {
         return super.m_7933_(keyCode, scanCode, modifiers);
      }
   }

   public boolean m_6375_(double mx, double my, int button) {
      if (button == 0) {
         for (int i = 0; i < this.tabCount(); i++) {
            if (DarkUi.inside(mx, my, this.tabX(i), this.top + 36, this.tabWidth(), 22)) {
               this.hexBox.m_93692_(false);
               if (this.isOthersTab(i)) {
                  if (this.listOpen) {
                     this.setListOpen(false);
                  } else {
                     this.setListOpen(true);
                  }
               } else {
                  this.channel = this.channels[i];
                  this.setListOpen(false);
                  this.syncHex();
               }

               return true;
            }
         }

         if (this.listOpen) {
            int[] all = this.listChannels();

            for (int ix = 0; ix < all.length; ix++) {
               if (DarkUi.inside(mx, my, this.listX(ix), this.listY(ix), this.listColumnWidth(), 16)) {
                  this.channel = all[ix];
                  this.setListOpen(false);
                  this.syncHex();
                  return true;
               }
            }

            if (!DarkUi.inside(mx, my, this.left + 16, this.top + 210, 240, 20)) {
               return true;
            }
         }

         for (int c = 0; c < 3; c++) {
            if (DarkUi.inside(mx, my, this.left + 56 - 3, this.sliderY(c), 142, 14)) {
               this.dragging = c;
               this.dragTo(mx);
               return true;
            }
         }

         for (int ixx = 0; ixx < PRESETS.length; ixx++) {
            if (DarkUi.inside(mx, my, this.presetX(ixx), this.presetY(ixx), 18, 18)) {
               this.setColor(PRESETS[ixx]);
               return true;
            }
         }

         int bw = 76;
         if (DarkUi.inside(mx, my, this.left + 16, this.top + 210, bw, 20)) {
            this.applyAndClose();
            return true;
         }

         if (DarkUi.inside(mx, my, this.left + 16 + bw + 6, this.top + 210, bw, 20)) {
            this.restoreOriginals();
            return true;
         }

         if (DarkUi.inside(mx, my, this.left + 16 + 2 * (bw + 6), this.top + 210, bw, 20)) {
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

   private static int opaque(int rgb) {
      return 0xFF000000 | rgb & 16777215;
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      DarkUi.panel(gui, this.left, this.top, 272, 242, 30);
      gui.m_280430_(this.f_96547_, this.f_96539_, this.left + 16, this.top + 11, -13058568);

      for (int i = 0; i < this.tabCount(); i++) {
         int x = this.tabX(i);
         int y = this.top + 36;
         boolean hover = DarkUi.inside(mouseX, mouseY, x, y, this.tabWidth(), 22);
         if (this.isOthersTab(i)) {
            DarkUi.button(
               gui, this.f_96547_, x + 8, y, this.tabWidth() - 8, 22, DarkUi.tr("gui.beautifuldecor.vehicle.others"), hover, this.listOpen || this.channel >= 3
            );
            this.drawOthersSwatch(gui, x, y);
         } else {
            int ch = this.channels[i];
            DarkUi.button(gui, this.f_96547_, x + 8, y, this.tabWidth() - 8, 22, DarkUi.tr(TAB_KEYS[ch]), hover, !this.listOpen && ch == this.channel);
            gui.m_280509_(x, y + 3, x + 14, y + 19, -16777216);
            gui.m_280509_(x + 1, y + 4, x + 13, y + 18, opaque(this.colors[ch]));
         }
      }

      if (this.listOpen) {
         this.renderList(gui, mouseX, mouseY);
      } else {
         gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.vehicle.editing", this.channelName(this.channel)), this.left + 16, this.top + 63, -7563867);
         this.renderEditor(gui, mouseX, mouseY);
      }

      int bw = 76;
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 16,
         this.top + 210,
         bw,
         20,
         DarkUi.tr("gui.beautifuldecor.vehicle.apply"),
         DarkUi.inside(mouseX, mouseY, this.left + 16, this.top + 210, bw, 20),
         true
      );
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 16 + bw + 6,
         this.top + 210,
         bw,
         20,
         DarkUi.tr("gui.beautifuldecor.vehicle.original"),
         DarkUi.inside(mouseX, mouseY, this.left + 16 + bw + 6, this.top + 210, bw, 20),
         false
      );
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 16 + 2 * (bw + 6),
         this.top + 210,
         bw,
         20,
         DarkUi.tr("gui.beautifuldecor.vehicle.cancel"),
         DarkUi.inside(mouseX, mouseY, this.left + 16 + 2 * (bw + 6), this.top + 210, bw, 20),
         false
      );
      super.m_88315_(gui, mouseX, mouseY, partialTick);
   }

   private void renderEditor(GuiGraphics gui, int mouseX, int mouseY) {
      for (int c = 0; c < 3; c++) {
         int y = this.sliderY(c);
         int trackX = this.left + 56;
         gui.m_280488_(this.f_96547_, DarkUi.tr(CHANNEL_KEYS[c]), this.left + 16, y + 3, -1512720);
         gui.m_280509_(trackX - 1, y + 4, trackX + 136 + 1, y + 10, -13880772);
         gui.m_280509_(trackX, y + 5, trackX + 136, y + 9, -14473168);
         int filled = (int)Math.round(this.channel(c) / 255.0 * 136.0);
         gui.m_280509_(trackX, y + 5, trackX + filled, y + 9, CHANNEL_COLORS[c]);
         gui.m_280509_(trackX + filled - 2, y + 1, trackX + filled + 2, y + 13, -1512720);
         gui.m_280488_(this.f_96547_, String.valueOf(this.channel(c)), trackX + 136 + 8, y + 3, -7563867);
      }

      gui.m_280488_(this.f_96547_, "HEX #", this.left + 16, this.top + 138, -7563867);
      gui.m_280509_(this.left + 114, this.top + 133, this.left + 132, this.top + 151, -13880772);
      gui.m_280509_(this.left + 115, this.top + 134, this.left + 131, this.top + 150, opaque(this.colors[this.current()]));

      for (int i = 0; i < PRESETS.length; i++) {
         int x = this.presetX(i);
         int y = this.presetY(i);
         boolean selected = PRESETS[i] == (this.colors[this.current()] & 16777215);
         gui.m_280509_(x - 1, y - 1, x + 19, y + 19, selected ? -13058568 : (DarkUi.inside(mouseX, mouseY, x, y, 18, 18) ? -1512720 : -13880772));
         gui.m_280509_(x, y, x + 18, y + 18, opaque(PRESETS[i]));
      }
   }

   private void renderList(GuiGraphics gui, int mouseX, int mouseY) {
      int[] all = this.listChannels();
      int rows = (all.length + 1) / 2;
      gui.m_280509_(this.left + 12, this.top + 64, this.left + 272 - 12, this.top + 64 + rows * 17 + 8, -13880772);
      gui.m_280509_(this.left + 13, this.top + 64 + 1, this.left + 272 - 13, this.top + 64 + rows * 17 + 7, -14999770);

      for (int i = 0; i < all.length; i++) {
         int ch = all[i];
         int x = this.listX(i);
         int y = this.listY(i);
         int w = this.listColumnWidth();
         boolean hover = DarkUi.inside(mouseX, mouseY, x, y, w, 16);
         gui.m_280509_(x, y, x + w, y + 17 - 1, ch == this.channel ? -13058568 : -13880772);
         gui.m_280509_(x + 1, y + 1, x + w - 1, y + 17 - 2, ch == this.channel ? -15840669 : (hover ? -13683134 : -14473168));
         gui.m_280509_(x + 3, y + 3, x + 14, y + 17 - 4, -16777216);
         gui.m_280509_(x + 4, y + 4, x + 13, y + 17 - 5, opaque(this.colors[ch]));
         String name = this.f_96547_.m_92834_(this.channelName(ch), w - 22);
         gui.m_280488_(this.f_96547_, name, x + 18, y + 4, !hover && ch != this.channel ? -3551270 : -1512720);
      }
   }

   private void drawOthersSwatch(GuiGraphics gui, int x, int y) {
      gui.m_280509_(x, y + 3, x + 14, y + 19, -16777216);
      if (this.channel >= 3) {
         gui.m_280509_(x + 1, y + 4, x + 13, y + 18, opaque(this.colors[this.channel]));
      } else {
         int first = 3;
         int count = this.vehicle.paintKind().extraCount();

         for (int i = 0; i < 4; i++) {
            int ch = first + Math.min(i, count - 1);
            int qx = x + 1 + i % 2 * 6;
            int qy = y + 4 + i / 2 * 7;
            gui.m_280509_(qx, qy, qx + 6, qy + 7, opaque(this.colors[ch]));
         }
      }
   }
}
