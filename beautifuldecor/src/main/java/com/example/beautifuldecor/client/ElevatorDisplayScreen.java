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
      super(Component.translatable("block.beautifuldecor.elevator_display"));
      this.data = data;
   }

   protected void init() {
      super.init();
      int content = this.data.floors.size() * 26;
      this.panelHeight = Mth.clamp(40 + content + 10, 128, this.height - 24);
      this.left = (this.width - 250) / 2;
      this.top = (this.height - this.panelHeight) / 2;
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

   public boolean isPauseScreen() {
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
      this.scroll = Mth.clamp(this.scroll, 0, max);
   }

   public boolean mouseScrolled(double mx, double my, double delta) {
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
         return "Y " + floor.pos().getY();
      } else if (this.data.ownFloor >= 0 && this.data.ownFloor < this.data.floors.size()) {
         BlockPos own = this.data.floors.get(this.data.ownFloor).pos();
         int from = ElevatorLines.along(floor.axis(), own.getX(), own.getY(), own.getZ());
         int to = ElevatorLines.along(floor.axis(), floor.pos().getX(), floor.pos().getY(), floor.pos().getZ());
         return DarkUi.tr("gui.beautifuldecor.elevator.dir." + ElevatorLines.directionKey(floor.axis(), from, to), Math.abs(to - from));
      } else {
         return (floor.axis() == 0 ? "X " : "Z ")
            + ElevatorLines.along(floor.axis(), floor.pos().getX(), floor.pos().getY(), floor.pos().getZ());
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (button == 0 && DarkUi.inside(mx, my, this.left + 6, this.viewTop(), 238, this.viewHeight())) {
         int row = (int)((my - this.viewTop() + this.scroll) / 26.0);
         if (row >= 0 && row < this.data.floors.size()) {
            ElevatorDisplayPacket.FloorEntry floor = this.data.floors.get(this.floorAt(row));
            ModMessages.sendToServer(new ElevatorCallPacket(this.data.displayPos, floor.pos()));
            this.onClose();
            return true;
         }
      }

      return super.mouseClicked(mx, my, button);
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      gui.fill(0, 0, this.width, this.height, -1275068416);
      DarkUi.panel(gui, this.left, this.top, 250, this.panelHeight, 36);
      gui.drawString(this.font, this.title, this.left + 14, this.top + 8, -13058568);
      String sub = this.data.moving
         ? DarkUi.tr("gui.beautifuldecor.elevator.moving")
         : DarkUi.tr(this.hasSideStops() ? "gui.beautifuldecor.elevator.stops" : "gui.beautifuldecor.elevator.floors", this.data.floors.size());
      gui.drawString(this.font, sub, this.left + 14, this.top + 21, this.data.moving ? -278748 : -7563867);
      int viewTop = this.viewTop();
      int viewHeight = this.viewHeight();
      gui.enableScissor(this.left + 1, viewTop, this.left + 250 - 1, viewTop + viewHeight);
      List<ElevatorDisplayPacket.FloorEntry> floors = this.data.floors;

      for (int row = 0; row < floors.size(); row++) {
         int y = viewTop + row * 26 - this.scroll;
         if (y + 26 >= viewTop && y <= viewTop + viewHeight) {
            int index = this.floorAt(row);
            ElevatorDisplayPacket.FloorEntry floor = floors.get(index);
            boolean hover = DarkUi.inside(mouseX, mouseY, this.left + 6, y, 238, 24) && DarkUi.inside(mouseX, mouseY, this.left + 6, viewTop, 238, viewHeight);
            boolean own = index == this.data.ownFloor;
            gui.fill(this.left + 6, y, this.left + 250 - 6, y + 26 - 2, own ? -15840669 : (hover ? -13683134 : -14473168));
            gui.fill(this.left + 6, y, this.left + 9, y + 26 - 2, floor.cabinHere() ? -13315175 : -13880772);
            gui.drawString(this.font, floor.name(), this.left + 18, y + 8, -1512720);
            String right = floor.cabinHere()
               ? DarkUi.tr("gui.beautifuldecor.elevator.cabin")
               : (own ? DarkUi.tr("gui.beautifuldecor.elevator.here") : this.where(floor));
            int rightColor = floor.cabinHere() ? -13315175 : (own ? -13058568 : -7563867);
            gui.drawString(this.font, right, this.left + 250 - 16 - this.font.width(right), y + 8, rightColor);
         }
      }

      gui.disableScissor();
      super.render(gui, mouseX, mouseY, partialTick);
   }
}
