package com.example.beautifuldecor.client;

import com.example.beautifuldecor.elevator.ElevatorLines;
import com.example.beautifuldecor.network.ElevatorCallPacket;
import com.example.beautifuldecor.network.ElevatorDisplayPacket;
import com.example.beautifuldecor.network.ModMessages;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class ElevatorDisplayScreen extends Screen {
   private static final int W = 250;
   private static final int ROW = 26;
   private static final int HEADER = 40;
   private final ElevatorDisplayPacket data;
   private int left;
   private int top;
   private int panelHeight;
   private int scroll;

   public ElevatorDisplayScreen(ElevatorDisplayPacket data) {
      super(Component.m_237115_("block.beautifuldecor.elevator_display"));
      this.data = data;
   }

   protected void m_7856_() {
      super.m_7856_();
      int content = this.data.floors.size() * 26;
      this.panelHeight = Mth.m_14045_(40 + content + 10, 128, this.f_96544_ - 24);
      this.left = (this.f_96543_ - 250) / 2;
      this.top = (this.f_96544_ - this.panelHeight) / 2;
      int focus = this.data.ownFloor;

      for (int i = 0; i < this.data.floors.size(); i++) {
         if (this.data.floors.get(i).cabinHere()) {
            focus = i;
         }
      }

      if (focus >= 0) {
         this.scroll = focus * 26 - (this.viewHeight() - 26) / 2;
      }

      this.clampScroll();
   }

   public boolean m_7043_() {
      return false;
   }

   private int viewTop() {
      return this.top + 40 + 4;
   }

   private int viewHeight() {
      return this.panelHeight - 40 - 8;
   }

   private void clampScroll() {
      int max = Math.max(0, this.data.floors.size() * 26 - this.viewHeight());
      this.scroll = Mth.m_14045_(this.scroll, 0, max);
   }

   public boolean m_6050_(double mx, double my, double delta) {
      this.scroll -= (int)(delta * 18.0);
      this.clampScroll();
      return true;
   }

   private int floorAt(int row) {
      return row;
   }

   private boolean hasSideStops() {
      for (ElevatorDisplayPacket.FloorEntry floor : this.data.floors) {
         if (floor.axis() != 1) {
            return true;
         }
      }

      return false;
   }

   private String where(ElevatorDisplayPacket.FloorEntry floor) {
      if (floor.axis() == 1) {
         return "Y " + floor.pos().m_123342_();
      } else if (this.data.ownFloor >= 0 && this.data.ownFloor < this.data.floors.size()) {
         BlockPos own = this.data.floors.get(this.data.ownFloor).pos();
         int from = ElevatorLines.along(floor.axis(), own.m_123341_(), own.m_123342_(), own.m_123343_());
         int to = ElevatorLines.along(floor.axis(), floor.pos().m_123341_(), floor.pos().m_123342_(), floor.pos().m_123343_());
         return DarkUi.tr("gui.beautifuldecor.elevator.dir." + ElevatorLines.directionKey(floor.axis(), from, to), Math.abs(to - from));
      } else {
         return (floor.axis() == 0 ? "X " : "Z ")
            + ElevatorLines.along(floor.axis(), floor.pos().m_123341_(), floor.pos().m_123342_(), floor.pos().m_123343_());
      }
   }

   public boolean m_6375_(double mx, double my, int button) {
      if (button == 0 && DarkUi.inside(mx, my, this.left + 6, this.viewTop(), 238, this.viewHeight())) {
         int row = (int)((my - this.viewTop() + this.scroll) / 26.0);
         if (row >= 0 && row < this.data.floors.size()) {
            ElevatorDisplayPacket.FloorEntry floor = this.data.floors.get(this.floorAt(row));
            ModMessages.sendToServer(new ElevatorCallPacket(this.data.displayPos, floor.pos()));
            this.m_7379_();
            return true;
         }
      }

      return super.m_6375_(mx, my, button);
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      gui.m_280509_(0, 0, this.f_96543_, this.f_96544_, -1275068416);
      DarkUi.panel(gui, this.left, this.top, 250, this.panelHeight, 36);
      gui.m_280430_(this.f_96547_, this.f_96539_, this.left + 14, this.top + 8, -13058568);
      String sub = this.data.moving
         ? DarkUi.tr("gui.beautifuldecor.elevator.moving")
         : DarkUi.tr(this.hasSideStops() ? "gui.beautifuldecor.elevator.stops" : "gui.beautifuldecor.elevator.floors", this.data.floors.size());
      gui.m_280488_(this.f_96547_, sub, this.left + 14, this.top + 21, this.data.moving ? -278748 : -7563867);
      int viewTop = this.viewTop();
      int viewHeight = this.viewHeight();
      gui.m_280588_(this.left + 1, viewTop, this.left + 250 - 1, viewTop + viewHeight);
      List<ElevatorDisplayPacket.FloorEntry> floors = this.data.floors;

      for (int row = 0; row < floors.size(); row++) {
         int y = viewTop + row * 26 - this.scroll;
         if (y + 26 >= viewTop && y <= viewTop + viewHeight) {
            int index = this.floorAt(row);
            ElevatorDisplayPacket.FloorEntry floor = floors.get(index);
            boolean hover = DarkUi.inside(mouseX, mouseY, this.left + 6, y, 238, 24) && DarkUi.inside(mouseX, mouseY, this.left + 6, viewTop, 238, viewHeight);
            boolean own = index == this.data.ownFloor;
            gui.m_280509_(this.left + 6, y, this.left + 250 - 6, y + 26 - 2, own ? -15840669 : (hover ? -13683134 : -14473168));
            gui.m_280509_(this.left + 6, y, this.left + 9, y + 26 - 2, floor.cabinHere() ? -13315175 : -13880772);
            gui.m_280488_(this.f_96547_, floor.name(), this.left + 18, y + 8, -1512720);
            String right = floor.cabinHere()
               ? DarkUi.tr("gui.beautifuldecor.elevator.cabin")
               : (own ? DarkUi.tr("gui.beautifuldecor.elevator.here") : this.where(floor));
            int rightColor = floor.cabinHere() ? -13315175 : (own ? -13058568 : -7563867);
            gui.m_280488_(this.f_96547_, right, this.left + 250 - 16 - this.f_96547_.m_92895_(right), y + 8, rightColor);
         }
      }

      gui.m_280618_();
      super.m_88315_(gui, mouseX, mouseY, partialTick);
   }
}
