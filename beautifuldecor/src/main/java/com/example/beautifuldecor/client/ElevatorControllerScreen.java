package com.example.beautifuldecor.client;

import com.example.beautifuldecor.elevator.ElevatorShaft;
import com.example.beautifuldecor.elevator.ElevatorZone;
import com.example.beautifuldecor.entity.ElevatorCabinEntity;
import com.example.beautifuldecor.network.ElevatorControllerPacket;
import com.example.beautifuldecor.network.ElevatorSavePacket;
import com.example.beautifuldecor.network.ModMessages;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ElevatorControllerScreen extends Screen {
   private static final String[] ROW_KEYS = new String[]{
      "gui.beautifuldecor.elevator.width", "gui.beautifuldecor.elevator.depth", "gui.beautifuldecor.elevator.height"
   };
   private static final String[] STEP_LABELS = new String[]{"-5", "-1", "+1", "+5"};
   private static final String[] SHIFT_AXES = new String[]{"X", "Y", "Z"};
   private static final String[] SPEED_LABELS = new String[]{"-5", "-0.5", "+0.5", "+5"};
   private static final Direction[] SIDE_BY_SLOT = new Direction[]{Direction.NORTH, Direction.WEST, Direction.EAST, Direction.SOUTH};
   private static final int SCAN_EVERY = 5;
   private static final int OVERLAY_EVERY = 160;
   private static final int GRID_INSET = 9;
   private static final int MAX_CELL = 24;
   private static final int GRID_BG = -16052975;
   private static final int CELL_EMPTY = -15262942;
   private static final int STAY_FILL = -12969442;
   private static final int STAY_EDGE = -2074022;
   private static final int NO_MAP_COLOR = 10148072;
   private final BlockPos pos;
   private Direction facing;
   private int cabWidth;
   private int cabDepth;
   private int cabHeight;
   private final int[] shift = new int[3];
   private float speed;
   private final String initialName;
   private EditBox nameBox;
   private ElevatorMenuLayout lay;
   private int left;
   private int top;
   private int layer = -1;
   private ElevatorPlatformView.Grid grid;
   private ElevatorZone gridZone;
   private boolean travelling;
   private boolean dirty = true;
   private int ticks;
   private final MutableBlockPos scratch = new MutableBlockPos();

   public ElevatorControllerScreen(ElevatorControllerPacket packet) {
      super(Component.translatable("block.beautifuldecor.elevator_controller"));
      this.pos = packet.pos;
      this.facing = packet.facing;
      this.cabWidth = packet.width;
      this.cabDepth = packet.depth;
      this.cabHeight = packet.height;
      this.shift[0] = packet.offX;
      this.shift[1] = packet.offY;
      this.shift[2] = packet.offZ;
      this.speed = packet.speed;
      this.initialName = packet.name;
   }

   protected void init() {
      super.init();
      String keep = this.nameBox != null ? this.nameBox.getValue() : this.initialName;
      this.lay = new ElevatorMenuLayout(ElevatorMenuLayout.panelWidth(this.width), ElevatorMenuLayout.panelHeight(this.height));
      this.left = (this.width - this.lay.width) / 2;
      this.top = (this.height - this.lay.height) / 2;
      ElevatorMenuLayout.R box = this.lay.nameBox;
      this.nameBox = new EditBox(this.font, this.left + box.x(), this.top + box.y(), box.w(), box.h(), Component.empty());
      this.nameBox.setMaxLength(24);
      this.nameBox.setValue(keep);
      this.addRenderableWidget(this.nameBox);
      this.changed();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      super.tick();
      this.ticks++;
      if (this.dirty || this.ticks % 5 == 0) {
         this.rescan();
      }

      if (this.ticks % 160 == 0) {
         this.preview();
      }
   }

   private ElevatorZone zone() {
      return ElevatorZone.of(this.pos, this.facing, this.cabWidth, this.cabDepth, this.cabHeight, this.shift[0], this.shift[1], this.shift[2]);
   }

   private void preview() {
      ElevatorOverlay.show(this.zone());
   }

   private void changed() {
      this.dirty = true;
      this.preview();
      this.rescan();
   }

   private void rescan() {
      this.dirty = false;
      Level level = Minecraft.getInstance().level;
      if (level != null) {
         ElevatorZone zone = this.zone();
         this.gridZone = zone;
         this.grid = ElevatorPlatformView.scan(zone.sizeX(), zone.sizeY(), zone.sizeZ(), this.layer, (x, y, z) -> this.sample(level, zone, x, y, z));
         this.layer = this.grid.layer;
         this.travelling = ElevatorShaft.travellingCabin(level, this.pos) != null;
      }
   }

   private int sample(Level level, ElevatorZone zone, int x, int y, int z) {
      this.scratch.set(zone.minX() + x, zone.minY() + y, zone.minZ() + z);
      BlockState state = level.getBlockState(this.scratch);
      if (state.isAir()) {
         return 0;
      } else if (!ElevatorCabinEntity.isMovable(state)) {
         return 1;
      } else {
         int rgb = state.getMapColor(level, this.scratch).col & 16777215;
         return 0xFF000000 | (rgb == 0 ? 10148072 : rgb);
      }
   }

   private String rowValue(int row) {
      return String.valueOf(row == 0 ? this.cabWidth : (row == 1 ? this.cabDepth : this.cabHeight));
   }

   private void adjustSize(int row, int button) {
      boolean large = button == 0 || button == 3;
      int sign = button < 2 ? -1 : 1;
      switch (row) {
         case 0:
            this.cabWidth = Mth.clamp(this.cabWidth + sign * (large ? 5 : 1), 1, 50);
            break;
         case 1:
            this.cabDepth = Mth.clamp(this.cabDepth + sign * (large ? 5 : 1), 1, 50);
            break;
         default:
            this.cabHeight = Mth.clamp(this.cabHeight + sign * (large ? 5 : 1), 1, 24);
      }

      while (this.cabWidth * this.cabDepth * this.cabHeight > 60000 && this.cabHeight > 1) {
         this.cabHeight--;
      }

      this.changed();
   }

   private void adjustShift(int axis, int button) {
      int step = button == 0 ? -5 : (button == 1 ? -1 : (button == 2 ? 1 : 5));
      this.shift[axis] = Mth.clamp(this.shift[axis] + step, -64, 64);
      this.changed();
   }

   private void adjustSpeed(int button) {
      boolean large = button == 0 || button == 3;
      int sign = button < 2 ? -1 : 1;
      this.speed = Mth.clamp(Math.round((this.speed + sign * (large ? 5.0F : 0.5F)) * 2.0F) / 2.0F, 1.0F, 20.0F);
   }

   private void stepLayer(int delta) {
      this.layer = ElevatorPlatformView.stepLayer(this.layer, delta, this.cabHeight);
      this.changed();
   }

   private String sideName(Direction side) {
      return DarkUi.tr("gui.beautifuldecor.elevator.side." + side.getName());
   }

   private boolean in(ElevatorMenuLayout.R r, double mx, double my) {
      return r.inside(mx - this.left, my - this.top);
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (button == 0) {
         for (int row = 0; row < 3; row++) {
            for (int k = 0; k < 4; k++) {
               if (this.in(this.lay.size[row][k], mx, my)) {
                  this.adjustSize(row, k);
                  return true;
               }
            }
         }

         for (int kx = 0; kx < 4; kx++) {
            if (this.in(this.lay.speed[kx], mx, my)) {
               this.adjustSpeed(kx);
               return true;
            }
         }

         for (int axis = 0; axis < 3; axis++) {
            for (int kxx = 0; kxx < 4; kxx++) {
               if (this.in(this.lay.shift[axis][kxx], mx, my)) {
                  this.adjustShift(axis, kxx);
                  return true;
               }
            }

            if (this.in(this.lay.shiftValue[axis], mx, my)) {
               this.shift[axis] = 0;
               this.changed();
               return true;
            }
         }

         for (int slot = 0; slot < 4; slot++) {
            if (this.in(this.lay.side[slot], mx, my)) {
               this.facing = SIDE_BY_SLOT[slot];
               this.changed();
               return true;
            }
         }

         if (this.in(this.lay.layerPrev, mx, my)) {
            this.stepLayer(-1);
            return true;
         }

         if (this.in(this.lay.layerNext, mx, my)) {
            this.stepLayer(1);
            return true;
         }

         if (this.in(this.lay.layerLabel, mx, my)) {
            this.layer = -1;
            this.changed();
            return true;
         }

         if (this.in(this.lay.save, mx, my)) {
            ModMessages.sendToServer(
               new ElevatorSavePacket(
                  this.pos,
                  this.facing,
                  this.cabWidth,
                  this.cabDepth,
                  this.cabHeight,
                  this.shift[0],
                  this.shift[1],
                  this.shift[2],
                  this.speed,
                  this.nameBox.getValue()
               )
            );
            this.onClose();
            return true;
         }

         if (this.in(this.lay.close, mx, my)) {
            this.onClose();
            return true;
         }
      }

      return super.mouseClicked(mx, my, button);
   }

   public boolean mouseScrolled(double mx, double my, double delta) {
      if (delta != 0.0 && (this.in(this.lay.grid, mx, my) || this.in(this.lay.layerLabel, mx, my))) {
         this.stepLayer(delta > 0.0 ? 1 : -1);
         return true;
      } else {
         return super.mouseScrolled(mx, my, delta);
      }
   }

   private void text(GuiGraphics gui, ElevatorMenuLayout.R row, String text, int color) {
      gui.drawString(this.font, this.font.plainSubstrByWidth(text, row.w()), this.left + row.x(), this.top + row.y(), color);
   }

   private void textRight(GuiGraphics gui, ElevatorMenuLayout.R row, String text, int color) {
      String clipped = this.font.plainSubstrByWidth(text, row.w());
      gui.drawString(this.font, clipped, this.left + row.right() - this.font.width(clipped), this.top + row.y(), color);
   }

   private void button(GuiGraphics gui, ElevatorMenuLayout.R r, String label, int mouseX, int mouseY, boolean active) {
      DarkUi.button(
         gui, this.font, this.left + r.x(), this.top + r.y(), r.w(), r.h(), this.font.plainSubstrByWidth(label, r.w() - 4), this.in(r, mouseX, mouseY), active
      );
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      gui.fill(0, 0, this.width, this.height, -1275068416);
      DarkUi.panel(gui, this.left, this.top, this.lay.width, this.lay.height, 30);
      gui.drawString(this.font, this.title, this.left + 16, this.top + 11, -13058568);
      String where = this.pos.getX() + ", " + this.pos.getY() + ", " + this.pos.getZ();
      gui.drawString(this.font, where, this.left + this.lay.width - 16 - this.font.width(where), this.top + 11, -7563867);
      int lineTop = this.top + 32;
      int lineBottom = this.top + this.lay.save.y() - 8;
      gui.fill(this.left + this.lay.centreX - 5, lineTop, this.left + this.lay.centreX - 4, lineBottom, -13880772);
      gui.fill(this.left + this.lay.rightX - 5, lineTop, this.left + this.lay.rightX - 4, lineBottom, -13880772);
      this.drawLeft(gui, mouseX, mouseY);
      this.drawRight(gui, mouseX, mouseY);
      this.drawPlatform(gui, mouseX, mouseY);
      this.button(gui, this.lay.save, DarkUi.tr("gui.beautifuldecor.elevator.save"), mouseX, mouseY, true);
      this.button(gui, this.lay.close, DarkUi.tr("gui.beautifuldecor.elevator.close"), mouseX, mouseY, false);
      super.render(gui, mouseX, mouseY, partialTick);
      if (this.nameBox.getValue().isEmpty() && !this.nameBox.isFocused()) {
         gui.drawString(
            this.font,
            DarkUi.tr("gui.beautifuldecor.elevator.name_hint"),
            this.left + this.lay.nameBox.x() + 4,
            this.top + this.lay.nameBox.y() + 4,
            -7563867
         );
      }
   }

   private void drawLeft(GuiGraphics gui, int mouseX, int mouseY) {
      this.text(gui, this.lay.headingSide, DarkUi.tr("gui.beautifuldecor.elevator.side"), -13058568);

      for (int slot = 0; slot < 4; slot++) {
         this.button(gui, this.lay.side[slot], this.sideName(SIDE_BY_SLOT[slot]), mouseX, mouseY, SIDE_BY_SLOT[slot] == this.facing);
      }

      ElevatorMenuLayout.R c = this.lay.ctrl;
      gui.fill(this.left + c.x(), this.top + c.y(), this.left + c.right(), this.top + c.bottom(), -13880772);
      gui.fill(this.left + c.x() + 1, this.top + c.y() + 1, this.left + c.right() - 1, this.top + c.bottom() - 1, -14999770);
      String ctrl = DarkUi.tr("gui.beautifuldecor.elevator.ctrl");
      gui.drawString(this.font, ctrl, this.left + c.x() + (c.w() - this.font.width(ctrl)) / 2, this.top + c.y() + 4, -7563867);
      this.text(gui, this.lay.labelShift, DarkUi.tr("gui.beautifuldecor.elevator.shift"), -13058568);

      for (int axis = 0; axis < 3; axis++) {
         ElevatorMenuLayout.R letter = this.lay.shiftAxis[axis];
         gui.drawString(this.font, SHIFT_AXES[axis], this.left + letter.x(), this.top + letter.y() + 4, -1512720);

         for (int k = 0; k < 4; k++) {
            this.button(gui, this.lay.shift[axis][k], STEP_LABELS[k], mouseX, mouseY, false);
         }

         int value = this.shift[axis];
         this.button(gui, this.lay.shiftValue[axis], value > 0 ? "+" + value : String.valueOf(value), mouseX, mouseY, value != 0);
      }

      this.text(gui, this.lay.labelName, DarkUi.tr("gui.beautifuldecor.elevator.name"), -1512720);
   }

   private void drawRight(GuiGraphics gui, int mouseX, int mouseY) {
      this.text(gui, this.lay.headingSize, DarkUi.tr("gui.beautifuldecor.elevator.size"), -13058568);
      boolean alongZ = this.facing.getAxis() == Axis.Z;
      String[] axes = new String[]{String.valueOf(ElevatorPlatformView.widthAxis(alongZ)), String.valueOf(ElevatorPlatformView.depthAxis(alongZ)), "Y"};

      for (int row = 0; row < 3; row++) {
         this.text(gui, this.lay.sizeLabel[row], DarkUi.tr(ROW_KEYS[row]) + " (" + DarkUi.tr("gui.beautifuldecor.elevator.axis", axes[row]) + ")", -1512720);
         this.textRight(gui, this.lay.sizeLabel[row], this.rowValue(row), -13058568);

         for (int k = 0; k < 4; k++) {
            this.button(gui, this.lay.size[row][k], STEP_LABELS[k], mouseX, mouseY, false);
         }
      }

      this.text(gui, this.lay.labelSpeed, DarkUi.tr("gui.beautifuldecor.elevator.speed"), -1512720);
      this.textRight(gui, this.lay.labelSpeed, DarkUi.tr("gui.beautifuldecor.elevator.speed_value", String.format(Locale.ROOT, "%.1f", this.speed)), -13058568);

      for (int k = 0; k < 4; k++) {
         this.button(gui, this.lay.speed[k], SPEED_LABELS[k], mouseX, mouseY, false);
      }

      this.text(gui, this.lay.zoneDims, DarkUi.tr("gui.beautifuldecor.elevator.zone", this.cabWidth, this.cabDepth, this.cabHeight), -278748);
      this.text(gui, this.lay.zoneCells, DarkUi.tr("gui.beautifuldecor.elevator.zone_cells", this.cabWidth * this.cabDepth * this.cabHeight), -7563867);
   }

   private void drawPlatform(GuiGraphics gui, int mouseX, int mouseY) {
      this.text(gui, this.lay.headingPlatform, DarkUi.tr("gui.beautifuldecor.elevator.platform"), -13058568);
      ElevatorMenuLayout.R area = this.lay.grid;
      int ax = this.left + area.x();
      int ay = this.top + area.y();
      gui.fill(ax - 1, ay - 1, ax + area.w() + 1, ay + area.h() + 1, -13880772);
      gui.fill(ax, ay, ax + area.w(), ay + area.h(), -16052975);
      gui.drawString(this.font, "N", ax + 2, ay + 1, -7563867);
      ElevatorPlatformView.Grid g = this.grid;
      ElevatorZone zone = this.gridZone;
      int sizeY = zone == null ? this.cabHeight : zone.sizeY();
      String layerText;
      if (this.layer == -1) {
         layerText = DarkUi.tr("gui.beautifuldecor.elevator.platform.top");
      } else {
         layerText = DarkUi.tr("gui.beautifuldecor.elevator.platform.layer", this.layer + 1, sizeY, (zone == null ? 0 : zone.minY()) + this.layer);
         if (this.font.width(layerText) + 6 > this.lay.layerLabel.w()) {
            layerText = DarkUi.tr("gui.beautifuldecor.elevator.platform.layer_short", this.layer + 1, sizeY);
         }
      }

      this.button(gui, this.lay.layerPrev, "<", mouseX, mouseY, false);
      this.button(gui, this.lay.layerNext, ">", mouseX, mouseY, false);
      this.button(gui, this.lay.layerLabel, layerText, mouseX, mouseY, this.layer == -1);
      if (g != null && zone != null) {
         int inner = 9;
         int cs = ElevatorPlatformView.cellSize(area.w() - 2 * inner, area.h() - 2 * inner, g.sizeX, g.sizeZ, 24);
         int gw = cs * g.sizeX;
         int gh = cs * g.sizeZ;
         int gx = ax + (area.w() - gw) / 2;
         int gy = ay + (area.h() - gh) / 2;
         gui.fill(gx, gy, gx + gw, gy + gh, -15262942);
         boolean lines = cs >= 5;
         if (lines) {
            for (int x = 0; x <= g.sizeX; x++) {
               gui.fill(gx + x * cs, gy, gx + x * cs + 1, gy + gh + 1, -16052975);
            }

            for (int z = 0; z <= g.sizeZ; z++) {
               gui.fill(gx, gy + z * cs, gx + gw + 1, gy + z * cs + 1, -16052975);
            }
         }

         int pad = lines ? 1 : 0;

         for (int z = 0; z < g.sizeZ; z++) {
            for (int x = 0; x < g.sizeX; x++) {
               int i = g.index(x, z);
               int cell = g.cells[i];
               if (cell != 0) {
                  int x0 = gx + x * cs + pad;
                  int y0 = gy + z * cs + pad;
                  int x1 = gx + (x + 1) * cs;
                  int y1 = gy + (z + 1) * cs;
                  if (cell == 1) {
                     if (cs >= 5) {
                        gui.fill(x0, y0, x1, y1, -2074022);
                        gui.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, -12969442);
                     } else {
                        gui.fill(x0, y0, x1, y1, -2074022);
                     }
                  } else {
                     int color = g.layer == -1 ? ElevatorPlatformView.shade(cell, g.heights[i], g.sizeY) : cell;
                     gui.fill(x0, y0, x1, y1, color);
                  }
               }
            }
         }

         int rx = this.pos.getX() - zone.minX();
         int rz = this.pos.getZ() - zone.minZ();
         int[] mark = ElevatorPlatformView.markerCenter(gx, gy, cs, g.sizeX, g.sizeZ, rx, rz, 5);
         gui.fill(mark[0] - 3, mark[1] - 3, mark[0] + 3, mark[1] + 3, -13058568);
         gui.fill(mark[0] - 2, mark[1] - 2, mark[0] + 2, mark[1] + 2, -15840669);
         int hovered = ElevatorPlatformView.cellAt(mouseX, mouseY, gx, gy, cs, g.sizeX, g.sizeZ);
         String hoverLine = null;
         if (hovered >= 0) {
            int hx = hovered % g.sizeX;
            int hz = hovered / g.sizeX;
            gui.fill(gx + hx * cs - 1, gy + hz * cs - 1, gx + (hx + 1) * cs + 1, gy + hz * cs, -1512720);
            gui.fill(gx + hx * cs - 1, gy + (hz + 1) * cs, gx + (hx + 1) * cs + 1, gy + (hz + 1) * cs + 1, -1512720);
            gui.fill(gx + hx * cs - 1, gy + hz * cs, gx + hx * cs, gy + (hz + 1) * cs, -1512720);
            gui.fill(gx + (hx + 1) * cs, gy + hz * cs, gx + (hx + 1) * cs + 1, gy + (hz + 1) * cs, -1512720);
            hoverLine = this.hoverText(g, zone, hovered, hx, hz);
         }

         if (this.travelling) {
            this.centered(gui, area, DarkUi.tr("gui.beautifuldecor.elevator.platform.travelling"), -278748);
         } else if (g.movable == 0 && g.stays == 0) {
            this.centered(gui, area, DarkUi.tr("gui.beautifuldecor.elevator.platform.empty"), -7563867);
         }

         this.text(gui, this.lay.counts, DarkUi.tr("gui.beautifuldecor.elevator.platform.counts", g.movable), -1512720);
         if (hoverLine != null) {
            this.text(gui, this.lay.hover, hoverLine, -7563867);
         } else if (this.overShiftValue(mouseX, mouseY)) {
            this.text(gui, this.lay.hover, DarkUi.tr("gui.beautifuldecor.elevator.shift_reset"), -13058568);
         } else if (g.stays > 0) {
            this.text(gui, this.lay.hover, DarkUi.tr("gui.beautifuldecor.elevator.platform.stays", g.stays), -2074022);
         } else {
            this.text(gui, this.lay.hover, DarkUi.tr("gui.beautifuldecor.elevator.platform.hint"), -7563867);
         }
      }
   }

   private boolean overShiftValue(int mouseX, int mouseY) {
      for (int axis = 0; axis < 3; axis++) {
         if (this.in(this.lay.shiftValue[axis], mouseX, mouseY)) {
            return true;
         }
      }

      return false;
   }

   private void centered(GuiGraphics gui, ElevatorMenuLayout.R area, String text, int color) {
      int w = this.font.width(text);
      int x = this.left + area.x() + (area.w() - w) / 2;
      int y = this.top + area.y() + (area.h() - 8) / 2;
      gui.fill(x - 3, y - 3, x + w + 3, y + 11, -872415232);
      gui.drawString(this.font, text, x, y, color);
   }

   private String hoverText(ElevatorPlatformView.Grid g, ElevatorZone zone, int index, int hx, int hz) {
      int cell = g.cells[index];
      int hy = g.heights[index];
      if (cell != 0 && hy >= 0) {
         int wx = zone.minX() + hx;
         int wy = zone.minY() + hy;
         int wz = zone.minZ() + hz;
         Level level = Minecraft.getInstance().level;
         if (level == null) {
            return null;
         } else {
            BlockState state = level.getBlockState(this.scratch.set(wx, wy, wz));
            String coords = " " + wx + ", " + wy + ", " + wz;
            String name = this.font.plainSubstrByWidth(state.getBlock().getName().getString(), Math.max(10, this.lay.hover.w() - this.font.width(coords)));
            return name + coords;
         }
      } else {
         return null;
      }
   }
}
