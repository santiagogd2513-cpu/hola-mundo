package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.SecurityMonitorBlock;
import com.example.beautifuldecor.block.entity.SecurityMonitorBlockEntity;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.MonitorSelectPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public class CameraListScreen extends Screen {
   private static final int W = 280;
   private static final int ROW = 27;
   private static final int BAR_W = 6;
   private static final int DRAG_SLOP = 5;
   private final BlockPos monitor;
   private List<CameraClientRegistry.Entry> rows = List.of();
   private int left;
   private int top;
   private int height2;
   private int scroll;
   private boolean draggingBar;
   private double barGrab;
   private boolean pressing;
   private double pressX;
   private double pressY;
   private int pressScroll;
   private boolean dragged;

   public CameraListScreen(BlockPos monitor) {
      super(Component.m_237115_("gui.beautifuldecor.camera.list_title"));
      this.monitor = monitor.m_7949_();
   }

   protected void m_7856_() {
      super.m_7856_();
      this.height2 = Math.max(180, Math.min(270, this.f_96544_ - 8));
      this.left = (this.f_96543_ - 280) / 2;
      this.top = Math.max(2, (this.f_96544_ - this.height2) / 2);
      this.refresh();
   }

   private void refresh() {
      this.rows = CameraClientRegistry.sorted();
      this.clampScroll();
   }

   public boolean m_7043_() {
      return false;
   }

   public void m_86600_() {
      super.m_86600_();
      LocalPlayer player = this.f_96541_ == null ? null : this.f_96541_.f_91074_;
      if (player != null
         && player.m_9236_().m_8055_(this.monitor).m_60734_() instanceof SecurityMonitorBlock
         && !(player.m_20238_(Vec3.m_82512_(this.monitor)) > 100.0)) {
         if (this.rows.size() != CameraClientRegistry.count()) {
            this.refresh();
         }
      } else {
         this.m_7379_();
      }
   }

   private int listTop() {
      return this.top + 38;
   }

   private int listBottom() {
      return this.top + this.height2 - 34;
   }

   private int listHeight() {
      return this.listBottom() - this.listTop();
   }

   private int contentHeight() {
      return this.rows.size() * 27;
   }

   private int maxScroll() {
      return Math.max(0, this.contentHeight() - this.listHeight());
   }

   private void clampScroll() {
      this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll()));
   }

   private boolean scrollable() {
      return this.maxScroll() > 0;
   }

   private int barX() {
      return this.left + 280 - 6 - 3;
   }

   private int rowsRight() {
      return this.scrollable() ? this.barX() - 3 : this.left + 280 - 6;
   }

   private int barThumbH() {
      return Math.max(18, this.listHeight() * this.listHeight() / Math.max(1, this.contentHeight()));
   }

   private int barThumbY() {
      int free = this.listHeight() - this.barThumbH();
      return this.listTop() + (this.maxScroll() == 0 ? 0 : (int)((long)free * this.scroll / this.maxScroll()));
   }

   private int offY() {
      return this.top + this.height2 - 26;
   }

   private BlockPos currentCamera() {
      return this.f_96541_ != null && this.f_96541_.f_91073_ != null && this.f_96541_.f_91073_.m_7702_(this.monitor) instanceof SecurityMonitorBlockEntity m
         ? m.getCamera()
         : null;
   }

   public boolean m_6050_(double mx, double my, double delta) {
      if (DarkUi.inside(mx, my, this.left, this.listTop(), 280, this.listHeight())) {
         this.scroll -= (int)(delta * 27.0);
         this.clampScroll();
         return true;
      } else {
         return super.m_6050_(mx, my, delta);
      }
   }

   public boolean m_6375_(double mx, double my, int button) {
      if (button != 0) {
         return super.m_6375_(mx, my, button);
      } else if (DarkUi.inside(mx, my, this.left + 10, this.offY(), 120, 18)) {
         ModMessages.sendToServer(MonitorSelectPacket.off(this.monitor));
         this.m_7379_();
         return true;
      } else if (DarkUi.inside(mx, my, this.left + 280 - 90, this.offY(), 80, 18)) {
         this.m_7379_();
         return true;
      } else if (this.scrollable() && DarkUi.inside(mx, my, this.barX() - 4, this.listTop(), 14, this.listHeight())) {
         this.draggingBar = true;
         int ty = this.barThumbY();
         this.barGrab = my >= ty && my < ty + this.barThumbH() ? my - ty : this.barThumbH() / 2.0;
         this.dragBarTo(my);
         return true;
      } else if (DarkUi.inside(mx, my, this.left, this.listTop(), 280, this.listHeight())) {
         this.pressing = true;
         this.dragged = false;
         this.pressX = mx;
         this.pressY = my;
         this.pressScroll = this.scroll;
         return true;
      } else {
         return super.m_6375_(mx, my, button);
      }
   }

   private void dragBarTo(double my) {
      int free = this.listHeight() - this.barThumbH();
      if (free > 0) {
         double t = (my - this.barGrab - this.listTop()) / free;
         this.scroll = (int)Math.round(Math.max(0.0, Math.min(1.0, t)) * this.maxScroll());
         this.clampScroll();
      }
   }

   public boolean m_7979_(double mx, double my, int button, double dx, double dy) {
      if (this.draggingBar && button == 0) {
         this.dragBarTo(my);
         return true;
      } else if (this.pressing && button == 0) {
         if (Math.abs(my - this.pressY) > 5.0 || Math.abs(mx - this.pressX) > 5.0) {
            this.dragged = true;
         }

         if (this.dragged) {
            this.scroll = this.pressScroll + (int)(this.pressY - my);
            this.clampScroll();
         }

         return true;
      } else {
         return super.m_7979_(mx, my, button, dx, dy);
      }
   }

   public boolean m_6348_(double mx, double my, int button) {
      if (button == 0 && this.draggingBar) {
         this.draggingBar = false;
         return true;
      } else if (button == 0 && this.pressing) {
         this.pressing = false;
         if (!this.dragged && DarkUi.inside(mx, my, this.left, this.listTop(), this.rowsRight() - this.left, this.listHeight())) {
            int index = (int)((my - this.listTop() + this.scroll) / 27.0);
            if (index >= 0 && index < this.rows.size()) {
               ModMessages.sendToServer(MonitorSelectPacket.show(this.monitor, BlockPos.m_122022_(this.rows.get(index).pos())));
               this.m_7379_();
            }
         }

         return true;
      } else {
         return super.m_6348_(mx, my, button);
      }
   }

   private String fit(String text, int width) {
      return this.f_96547_.m_92895_(text) <= width ? text : this.f_96547_.m_92834_(text, width - this.f_96547_.m_92895_("…")) + "…";
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      gui.m_280509_(0, 0, this.f_96543_, this.f_96544_, -1275068416);
      DarkUi.panel(gui, this.left, this.top, 280, this.height2, 30);
      gui.m_280430_(this.f_96547_, this.f_96539_, this.left + 14, this.top + 8, -13058568);
      gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.camera.list_count", this.rows.size()), this.left + 14, this.top + 19, -7563867);
      gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.camera.list_hint"), this.left + 10, this.top + 33, -7563867);
      int lt = this.listTop();
      int lh = this.listHeight();
      gui.m_280588_(this.left + 1, lt, this.left + 280 - 1, lt + lh);
      BlockPos current = this.currentCamera();
      long currentKey = current == null ? -9223372036854775808L : current.m_121878_();
      if (this.rows.isEmpty()) {
         gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.camera.list_empty"), this.left + 14, lt + 10, -278748);
      }

      int y = lt - this.scroll;

      for (CameraClientRegistry.Entry e : this.rows) {
         if (y + 27 >= lt && y <= lt + lh) {
            boolean hover = !this.dragged
               && DarkUi.inside(mouseX, mouseY, this.left + 6, y, this.rowsRight() - this.left - 6, 25)
               && DarkUi.inside(mouseX, mouseY, this.left, lt, 280, lh);
            boolean selected = e.pos() == currentKey;
            gui.m_280509_(this.left + 6, y, this.rowsRight(), y + 27 - 2, selected ? -15840669 : (hover ? -13683134 : -14473168));
            gui.m_280509_(this.left + 6, y, this.left + 9, y + 27 - 2, selected ? -13315175 : -13880772);
            String num = "#" + e.id();
            gui.m_280488_(this.f_96547_, num, this.left + 14, y + 4, -13058568);
            int nameX = this.left + 14 + this.f_96547_.m_92895_(num) + 6;
            gui.m_280488_(this.f_96547_, this.fit(e.name(), this.rowsRight() - nameX - 6), nameX, y + 4, -1512720);
            BlockPos p = BlockPos.m_122022_(e.pos());
            PoseStack pose = gui.m_280168_();
            pose.m_85836_();
            pose.m_252880_(this.left + 14, y + 16, 0.0F);
            pose.m_85841_(0.75F, 0.75F, 1.0F);
            gui.m_280488_(this.f_96547_, p.m_123341_() + ", " + p.m_123342_() + ", " + p.m_123343_(), 0, 0, -7563867);
            pose.m_85849_();
         }

         y += 27;
      }

      gui.m_280618_();
      if (this.scrollable()) {
         gui.m_280509_(this.barX() + 2, lt, this.barX() + 4, lt + lh, -13880772);
         boolean grab = this.draggingBar
            || DarkUi.inside(mouseX, mouseY, this.barX() - 4, lt, 14, lh) && mouseY >= this.barThumbY() && mouseY < this.barThumbY() + this.barThumbH();
         gui.m_280509_(this.barX(), this.barThumbY(), this.barX() + 6, this.barThumbY() + this.barThumbH(), grab ? -13058568 : -7563867);
      }

      int oy = this.offY();
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 10,
         oy,
         120,
         18,
         DarkUi.tr("gui.beautifuldecor.camera.turn_off"),
         DarkUi.inside(mouseX, mouseY, this.left + 10, oy, 120, 18),
         false
      );
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 280 - 90,
         oy,
         80,
         18,
         DarkUi.tr("gui.beautifuldecor.camera.close"),
         DarkUi.inside(mouseX, mouseY, this.left + 280 - 90, oy, 80, 18),
         false
      );
      super.m_88315_(gui, mouseX, mouseY, partialTick);
   }
}
