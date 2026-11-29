package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.AirlinerEntity;
import com.example.beautifuldecor.entity.HelicopterEntity;
import com.example.beautifuldecor.entity.VehicleEntity;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.VehicleRadioPacket;
import com.example.beautifuldecor.radio.RadioStations;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class VehicleRadioScreen extends Screen {
   private static final int W = 264;
   private static final int ROW = 16;
   private static final int HEAD_ROW = 14;
   private static final int BAR_W = 6;
   private final RadioSource vehicle;
   private final List<VehicleRadioScreen.Row> rows = new ArrayList<>();
   private EditBox nameBox;
   private EditBox urlBox;
   private String nameText = "";
   private String urlText = "";
   private String feedback = "";
   private int feedbackColor = -7563867;
   private int left;
   private int top;
   private int height2;
   private int scroll;
   private boolean draggingBar;
   private double dragOffset;
   private int pendingVolume = -1;

   public VehicleRadioScreen(RadioSource source) {
      super(Component.translatable("gui.beautifuldecor.radio.title"));
      this.vehicle = source;
   }

   public static void tryOpen(Minecraft minecraft) {
      LocalPlayer player = minecraft.player;
      if (player != null && minecraft.level != null && minecraft.screen == null && minecraft.getCameraEntity() == player) {
         if (player.getVehicle() instanceof VehicleEntity vehicle) {
            minecraft.setScreen(new VehicleRadioScreen(new VehicleRadioScreen.VehicleSource(vehicle)));
         } else if (player.getVehicle() instanceof HelicopterEntity || player.getVehicle() instanceof AirlinerEntity) {
            player.displayClientMessage(Component.translatable("message.beautifuldecor.radio.land_only"), true);
         }
      }
   }

   private void rebuildRows() {
      this.rows.clear();
      this.rows.add(new VehicleRadioScreen.Row(true, DarkUi.tr("gui.beautifuldecor.radio.stations"), null, false));

      for (RadioStations.Station s : RadioStations.BUILT_IN) {
         this.rows.add(new VehicleRadioScreen.Row(false, s.name(), s, false));
      }

      this.rows.add(new VehicleRadioScreen.Row(true, DarkUi.tr("gui.beautifuldecor.radio.mine"), null, false));
      List<RadioStations.Station> mine = RadioFavorites.list();
      if (mine.isEmpty()) {
         this.rows.add(new VehicleRadioScreen.Row(true, DarkUi.tr("gui.beautifuldecor.radio.mine_empty"), null, false));
      }

      for (RadioStations.Station s : mine) {
         this.rows.add(new VehicleRadioScreen.Row(false, s.name(), s, true));
      }

      this.clampScroll();
   }

   protected void init() {
      super.init();
      if (this.nameBox != null) {
         this.nameText = this.nameBox.getValue();
         this.urlText = this.urlBox.getValue();
      }

      this.height2 = Math.max(200, Math.min(252, this.height - 8));
      this.left = (this.width - 264) / 2;
      this.top = Math.max(2, (this.height - this.height2) / 2);
      int y = this.top + this.height2 - 48;
      this.nameBox = new EditBox(this.font, this.left + 10, y, 72, 16, Component.translatable("gui.beautifuldecor.radio.name_hint"));
      this.nameBox.setMaxLength(32);
      this.nameBox.setValue(this.nameText);
      this.urlBox = new EditBox(this.font, this.left + 86, y, 122, 16, Component.translatable("gui.beautifuldecor.radio.url_hint"));
      this.urlBox.setMaxLength(400);
      this.urlBox.setValue(this.urlText);
      this.addRenderableWidget(this.nameBox);
      this.addRenderableWidget(this.urlBox);
      this.rebuildRows();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      super.tick();
      LocalPlayer player = this.minecraft == null ? null : this.minecraft.player;
      if (player != null && this.vehicle.valid(player)) {
         if (this.pendingVolume == this.vehicle.volume()) {
            this.pendingVolume = -1;
         }

         this.nameBox.tick();
         this.urlBox.tick();
      } else {
         this.onClose();
      }
   }

   private int listTop() {
      return this.top + 96;
   }

   private int listHeight() {
      return this.height2 - 96 - 56;
   }

   private int rowHeight(VehicleRadioScreen.Row row) {
      return row.header() ? 14 : 16;
   }

   private int contentHeight() {
      int h = 0;

      for (VehicleRadioScreen.Row r : this.rows) {
         h += this.rowHeight(r);
      }

      return h;
   }

   private void clampScroll() {
      int max = Math.max(0, this.contentHeight() - this.listHeight());
      this.scroll = Math.max(0, Math.min(this.scroll, max));
   }

   private boolean scrollable() {
      return this.contentHeight() > this.listHeight();
   }

   private int rowsRight() {
      return this.left + 264 - (this.scrollable() ? 16 : 6);
   }

   private int barX() {
      return this.left + 264 - 12;
   }

   private int barThumbH() {
      int lh = this.listHeight();
      return Math.max(18, lh * lh / Math.max(1, this.contentHeight()));
   }

   private int barThumbY() {
      int lh = this.listHeight();
      int max = Math.max(1, this.contentHeight() - lh);
      return this.listTop() + (lh - this.barThumbH()) * this.scroll / max;
   }

   private boolean overBar(double mx, double my) {
      return this.scrollable() && DarkUi.inside(mx, my, this.barX() - 4, this.listTop(), 14, this.listHeight());
   }

   private void scrollToPointer(double my) {
      int lh = this.listHeight();
      int span = Math.max(1, lh - this.barThumbH());
      double t = (my - this.dragOffset - this.listTop()) / span;
      this.scroll = (int)Math.round(t * (this.contentHeight() - lh));
      this.clampScroll();
   }

   private int powerX() {
      return this.left + 10;
   }

   private int controlsY() {
      return this.top + 72;
   }

   private int minusX() {
      return this.left + 264 - 96;
   }

   private int plusX() {
      return this.left + 264 - 30;
   }

   private int addX() {
      return this.left + 212;
   }

   private void tell(String key, int color, Object... args) {
      this.feedback = DarkUi.tr(key, args);
      this.feedbackColor = color;
   }

   private int shownVolume() {
      return this.pendingVolume >= 0 ? this.pendingVolume : this.vehicle.volume();
   }

   private void changeVolume(int delta) {
      this.pendingVolume = RadioStations.clampVolume(this.shownVolume() + delta);
      this.vehicle.setVolume(this.pendingVolume);
   }

   private void addStation() {
      String url = RadioStations.cleanUrl(this.urlBox.getValue());
      if (url == null) {
         this.tell("gui.beautifuldecor.radio.bad_url", -278748);
      } else if (!RadioStations.containsUrl(RadioFavorites.list(), url) && !RadioStations.containsUrl(RadioStations.BUILT_IN, url)) {
         if (!RadioFavorites.add(this.nameBox.getValue(), url)) {
            this.tell("gui.beautifuldecor.radio.full", -278748, 30);
         } else {
            String name = RadioStations.cleanName(this.nameBox.getValue());
            this.vehicle.select(url, name.isEmpty() ? RadioStations.nameFromUrl(url) : name);
            this.nameBox.setValue("");
            this.urlBox.setValue("");
            this.tell("gui.beautifuldecor.radio.added", -13315175);
            this.rebuildRows();
            this.scroll = 2147483647;
            this.clampScroll();
         }
      } else {
         this.tell("gui.beautifuldecor.radio.already", -278748);
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      boolean typing = this.nameBox.isFocused() || this.urlBox.isFocused();
      if (!typing && VehicleKeys.RADIO.matches(keyCode, scanCode)) {
         this.onClose();
         return true;
      } else if (!typing || keyCode != 257 && keyCode != 335) {
         return super.keyPressed(keyCode, scanCode, modifiers);
      } else {
         this.addStation();
         return true;
      }
   }

   public boolean mouseScrolled(double mx, double my, double delta) {
      if (DarkUi.inside(mx, my, this.left, this.listTop(), 264, this.listHeight())) {
         this.scroll -= (int)(delta * 16.0);
         this.clampScroll();
         return true;
      } else {
         return super.mouseScrolled(mx, my, delta);
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (button == 0 && this.overBar(mx, my)) {
         int thumbY = this.barThumbY();
         this.dragOffset = my >= thumbY && my < thumbY + this.barThumbH() ? my - thumbY : this.barThumbH() / 2.0;
         this.draggingBar = true;
         this.scrollToPointer(my);
         return true;
      } else {
         if (button == 0) {
            int cy = this.controlsY();
            if (DarkUi.inside(mx, my, this.powerX(), cy, 84, 18)) {
               if (this.vehicle.url().isEmpty()) {
                  this.tell("gui.beautifuldecor.radio.no_station", -278748);
               } else {
                  this.vehicle.power(!this.vehicle.isOn());
               }

               return true;
            }

            if (DarkUi.inside(mx, my, this.minusX(), cy, 20, 18)) {
               this.changeVolume(-10);
               return true;
            }

            if (DarkUi.inside(mx, my, this.plusX(), cy, 20, 18)) {
               this.changeVolume(10);
               return true;
            }

            if (DarkUi.inside(mx, my, this.addX(), this.top + this.height2 - 48, 44, 16)) {
               this.addStation();
               return true;
            }

            if (DarkUi.inside(mx, my, this.left + 6, this.listTop(), this.rowsRight() - this.left - 6, this.listHeight())) {
               int y = this.listTop() - this.scroll;

               for (VehicleRadioScreen.Row row : this.rows) {
                  int h = this.rowHeight(row);
                  if (my >= y && my < y + h && !row.header()) {
                     if (row.custom() && mx >= this.rowsRight() - 18) {
                        RadioFavorites.remove(row.station().url());
                        this.tell("gui.beautifuldecor.radio.removed", -7563867);
                        this.rebuildRows();
                     } else {
                        this.vehicle.select(row.station().url(), row.station().name());
                        this.feedback = "";
                     }

                     return true;
                  }

                  y += h;
               }

               return true;
            }
         }

         return super.mouseClicked(mx, my, button);
      }
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      if (this.draggingBar && button == 0) {
         this.scrollToPointer(my);
         return true;
      } else {
         return super.mouseDragged(mx, my, button, dx, dy);
      }
   }

   public boolean mouseReleased(double mx, double my, int button) {
      if (this.draggingBar && button == 0) {
         this.draggingBar = false;
         return true;
      } else {
         return super.mouseReleased(mx, my, button);
      }
   }

   private String[] status() {
      boolean on = this.vehicle.isOn();
      String url = this.vehicle.url();
      if (url.isEmpty()) {
         return new String[]{DarkUi.tr("gui.beautifuldecor.radio.no_station"), ""};
      } else {
         String name = this.vehicle.stationName().isEmpty() ? RadioStations.nameFromUrl(url) : this.vehicle.stationName();
         if (!on) {
            return new String[]{name, DarkUi.tr("gui.beautifuldecor.radio.off")};
         } else {
            HsAudioPlayer p = this.vehicle.player();
            if (p == null || p.state() == 1 || p.state() == 0) {
               return new String[]{name, DarkUi.tr("gui.beautifuldecor.radio.connecting")};
            } else if (p.state() == 4) {
               return new String[]{name, p.message()};
            } else {
               String song = p.nowPlaying();
               return new String[]{name, song.isEmpty() ? DarkUi.tr("gui.beautifuldecor.radio.playing") : "♪ " + song};
            }
         }
      }
   }

   private String fit(String text, int width) {
      return this.font.width(text) <= width ? text : this.font.plainSubstrByWidth(text, width - this.font.width("…")) + "…";
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      gui.fill(0, 0, this.width, this.height, -1275068416);
      DarkUi.panel(gui, this.left, this.top, 264, this.height2, 30);
      gui.drawString(this.font, this.title, this.left + 14, this.top + 8, -13058568);
      gui.drawString(this.font, this.fit(this.vehicle.label().getString(), 236), this.left + 14, this.top + 19, -7563867);
      String[] st = this.status();
      int sy = this.top + 36;
      gui.fill(this.left + 10, sy, this.left + 264 - 10, sy + 30, -14473168);
      gui.fill(this.left + 10, sy, this.left + 13, sy + 30, this.vehicle.shouldPlay() ? -13315175 : -13880772);
      gui.drawString(this.font, this.fit(st[0], 230), this.left + 18, sy + 5, -1512720);
      boolean error = this.vehicle.player() != null && this.vehicle.player().state() == 4 && this.vehicle.isOn();
      gui.drawString(this.font, this.fit(st[1], 230), this.left + 18, sy + 17, error ? -278748 : -13058568);
      int cy = this.controlsY();
      boolean on = this.vehicle.isOn();
      DarkUi.button(
         gui,
         this.font,
         this.powerX(),
         cy,
         84,
         18,
         DarkUi.tr(on ? "gui.beautifuldecor.radio.turn_off" : "gui.beautifuldecor.radio.turn_on"),
         DarkUi.inside(mouseX, mouseY, this.powerX(), cy, 84, 18),
         on
      );
      gui.drawString(this.font, DarkUi.tr("gui.beautifuldecor.radio.volume"), this.left + 104, cy + 5, -7563867);
      DarkUi.button(gui, this.font, this.minusX(), cy, 20, 18, "-", DarkUi.inside(mouseX, mouseY, this.minusX(), cy, 20, 18), false);
      DarkUi.button(gui, this.font, this.plusX(), cy, 20, 18, "+", DarkUi.inside(mouseX, mouseY, this.plusX(), cy, 20, 18), false);
      String vol = this.shownVolume() + "%";
      int mid = (this.minusX() + 20 + this.plusX()) / 2;
      gui.drawString(this.font, vol, mid - this.font.width(vol) / 2, cy + 5, -1512720);
      int lt = this.listTop();
      int lh = this.listHeight();
      gui.enableScissor(this.left + 1, lt, this.left + 264 - 1, lt + lh);
      int y = lt - this.scroll;
      String current = this.vehicle.url();

      for (VehicleRadioScreen.Row row : this.rows) {
         int h = this.rowHeight(row);
         if (y + h >= lt && y <= lt + lh) {
            if (row.header()) {
               gui.drawString(this.font, row.label(), this.left + 12, y + 4, -7563867);
            } else {
               boolean hover = DarkUi.inside(mouseX, mouseY, this.left + 6, y, this.rowsRight() - this.left - 6, h - 1)
                  && DarkUi.inside(mouseX, mouseY, this.left, lt, 264, lh);
               boolean selected = row.station().url().equalsIgnoreCase(current);
               gui.fill(this.left + 6, y, this.rowsRight(), y + h - 1, selected ? -15840669 : (hover ? -13683134 : -14473168));
               gui.fill(this.left + 6, y, this.left + 9, y + h - 1, selected ? (on ? -13315175 : -13058568) : -13880772);
               String right = row.custom() ? "✕" : row.station().genre();
               int rightW = this.font.width(right);
               gui.drawString(this.font, this.fit(row.label(), this.rowsRight() - this.left - 34 - rightW), this.left + 14, y + 4, -1512720);
               boolean overX = row.custom() && hover && mouseX >= this.rowsRight() - 18;
               gui.drawString(this.font, right, this.rowsRight() - 6 - rightW, y + 4, row.custom() ? (overX ? -278748 : -7563867) : -7563867);
            }
         }

         y += h;
      }

      gui.disableScissor();
      if (this.scrollable()) {
         gui.fill(this.barX() + 2, lt, this.barX() + 4, lt + lh, -13880772);
         boolean grab = this.draggingBar || this.overBar(mouseX, mouseY) && mouseY >= this.barThumbY() && mouseY < this.barThumbY() + this.barThumbH();
         gui.fill(this.barX(), this.barThumbY(), this.barX() + 6, this.barThumbY() + this.barThumbH(), grab ? -13058568 : -7563867);
      }

      int ay = this.top + this.height2 - 48;
      gui.drawString(this.font, DarkUi.tr("gui.beautifuldecor.radio.add_title"), this.left + 10, ay - 11, -7563867);
      DarkUi.button(
         gui, this.font, this.addX(), ay, 44, 16, DarkUi.tr("gui.beautifuldecor.radio.add"), DarkUi.inside(mouseX, mouseY, this.addX(), ay, 44, 16), false
      );
      super.render(gui, mouseX, mouseY, partialTick);
      if (this.nameBox.getValue().isEmpty() && !this.nameBox.isFocused()) {
         gui.drawString(this.font, DarkUi.tr("gui.beautifuldecor.radio.name_hint"), this.left + 14, ay + 4, -9735552);
      }

      if (this.urlBox.getValue().isEmpty() && !this.urlBox.isFocused()) {
         gui.drawString(this.font, DarkUi.tr("gui.beautifuldecor.radio.url_hint"), this.left + 90, ay + 4, -9735552);
      }

      if (!this.feedback.isEmpty()) {
         gui.drawString(this.font, this.fit(this.feedback, 244), this.left + 10, ay + 22, this.feedbackColor);
      } else {
         gui.drawString(this.font, this.fit(DarkUi.tr("gui.beautifuldecor.radio.hint"), 244), this.left + 10, ay + 22, -9735552);
      }
   }

   private record Row(boolean header, String label, RadioStations.Station station, boolean custom) {
   }

   private static final class VehicleSource implements RadioSource {
      private final VehicleEntity v;

      VehicleSource(VehicleEntity v) {
         this.v = v;
      }

      @Override
      public Component label() {
         return this.v.getName();
      }

      @Override
      public boolean valid(LocalPlayer player) {
         return !this.v.isRemoved() && player.getVehicle() == this.v;
      }

      @Override
      public boolean isOn() {
         return this.v.isRadioOn();
      }

      @Override
      public String url() {
         return this.v.getRadioUrl();
      }

      @Override
      public String stationName() {
         return this.v.getRadioName();
      }

      @Override
      public int volume() {
         return this.v.getRadioVolume();
      }

      @Override
      public boolean shouldPlay() {
         return this.v.radioShouldPlay();
      }

      @Override
      public HsAudioPlayer player() {
         return VehicleRadioClient.playerFor(this.v);
      }

      @Override
      public void select(String url, String name) {
         ModMessages.sendToServer(VehicleRadioPacket.select(this.v.getId(), url, name));
      }

      @Override
      public void power(boolean on) {
         ModMessages.sendToServer(VehicleRadioPacket.power(this.v.getId(), on));
      }

      @Override
      public void setVolume(int volume) {
         ModMessages.sendToServer(VehicleRadioPacket.volume(this.v.getId(), volume));
      }
   }
}
