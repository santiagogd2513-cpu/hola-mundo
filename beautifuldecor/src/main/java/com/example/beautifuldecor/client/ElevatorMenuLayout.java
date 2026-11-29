package com.example.beautifuldecor.client;

import java.util.LinkedHashMap;
import java.util.Map;

final class ElevatorMenuLayout {
   static final int PREFERRED_W = 460;
   static final int MIN_W = 410;
   static final int MIN_H = 214;
   static final int MAX_H = 250;
   static final int COL_W = 128;
   static final int GAP = 10;
   static final int PAD = 10;
   static final int HEADER = 30;
   static final int TOP = 32;
   static final int TEXT_H = 9;
   static final int BUTTON_H = 14;
   static final int STEP_W = 30;
   static final int STEP_GAP = 2;
   static final int SHIFT_BTN_W = 21;
   static final int SIDE_N = 0;
   static final int SIDE_W = 1;
   static final int SIDE_E = 2;
   static final int SIDE_S = 3;
   final int width;
   final int height;
   final int leftX;
   final int centreX;
   final int centreW;
   final int rightX;
   final ElevatorMenuLayout.R headingSide;
   final ElevatorMenuLayout.R[] side = new ElevatorMenuLayout.R[4];
   final ElevatorMenuLayout.R ctrl;
   final ElevatorMenuLayout.R labelShift;
   final ElevatorMenuLayout.R[] shiftAxis = new ElevatorMenuLayout.R[3];
   final ElevatorMenuLayout.R[][] shift = new ElevatorMenuLayout.R[3][4];
   final ElevatorMenuLayout.R[] shiftValue = new ElevatorMenuLayout.R[3];
   final ElevatorMenuLayout.R labelName;
   final ElevatorMenuLayout.R nameBox;
   final ElevatorMenuLayout.R headingPlatform;
   final ElevatorMenuLayout.R grid;
   final ElevatorMenuLayout.R layerPrev;
   final ElevatorMenuLayout.R layerLabel;
   final ElevatorMenuLayout.R layerNext;
   final ElevatorMenuLayout.R counts;
   final ElevatorMenuLayout.R hover;
   final ElevatorMenuLayout.R headingSize;
   final ElevatorMenuLayout.R[] sizeLabel = new ElevatorMenuLayout.R[3];
   final ElevatorMenuLayout.R[][] size = new ElevatorMenuLayout.R[3][4];
   final ElevatorMenuLayout.R labelSpeed;
   final ElevatorMenuLayout.R[] speed = new ElevatorMenuLayout.R[4];
   final ElevatorMenuLayout.R zoneDims;
   final ElevatorMenuLayout.R zoneCells;
   final ElevatorMenuLayout.R save;
   final ElevatorMenuLayout.R close;

   ElevatorMenuLayout(int width, int height) {
      this.width = width;
      this.height = height;
      this.leftX = 10;
      this.rightX = width - 10 - 128;
      this.centreX = this.leftX + 128 + 10;
      this.centreW = this.rightX - 10 - this.centreX;
      this.headingSide = new ElevatorMenuLayout.R(this.leftX, 32, 128, 9);
      int compassW = 36;
      int compassX = this.leftX + (128 - (3 * compassW + 8)) / 2;
      int row1 = 43;
      int row2 = row1 + 14 + 1;
      int row3 = row2 + 14 + 1;
      this.side[0] = new ElevatorMenuLayout.R(compassX + compassW + 4, row1, compassW, 14);
      this.side[1] = new ElevatorMenuLayout.R(compassX, row2, compassW, 14);
      this.ctrl = new ElevatorMenuLayout.R(compassX + compassW + 4, row2, compassW, 14);
      this.side[2] = new ElevatorMenuLayout.R(compassX + 2 * (compassW + 4), row2, compassW, 14);
      this.side[3] = new ElevatorMenuLayout.R(compassX + compassW + 4, row3, compassW, 14);
      this.labelShift = new ElevatorMenuLayout.R(this.leftX, row3 + 14 + 4, 128, 9);

      for (int i = 0; i < 3; i++) {
         int y = this.labelShift.bottom() + 2 + i * 15;
         this.shiftAxis[i] = new ElevatorMenuLayout.R(this.leftX, y, 10, 14);
         this.shift[i][0] = new ElevatorMenuLayout.R(this.leftX + 12, y, 21, 14);
         this.shift[i][1] = new ElevatorMenuLayout.R(this.leftX + 34, y, 21, 14);
         this.shiftValue[i] = new ElevatorMenuLayout.R(this.leftX + 56, y, 26, 14);
         this.shift[i][2] = new ElevatorMenuLayout.R(this.leftX + 83, y, 21, 14);
         this.shift[i][3] = new ElevatorMenuLayout.R(this.leftX + 105, y, 21, 14);
      }

      this.labelName = new ElevatorMenuLayout.R(this.leftX, this.shiftAxis[2].bottom() + 5, 128, 9);
      this.nameBox = new ElevatorMenuLayout.R(this.leftX, this.labelName.bottom() + 1, 128, 14);
      this.headingSize = new ElevatorMenuLayout.R(this.rightX, 32, 128, 9);

      for (int i = 0; i < 3; i++) {
         int base = 43 + i * 27;
         this.sizeLabel[i] = new ElevatorMenuLayout.R(this.rightX, base, 128, 9);

         for (int k = 0; k < 4; k++) {
            this.size[i][k] = new ElevatorMenuLayout.R(this.rightX + k * 32, base + 10, 30, 14);
         }
      }

      this.labelSpeed = new ElevatorMenuLayout.R(this.rightX, this.size[2][0].bottom() + 4, 128, 9);

      for (int k = 0; k < 4; k++) {
         this.speed[k] = new ElevatorMenuLayout.R(this.rightX + k * 32, this.labelSpeed.bottom() + 1, 30, 14);
      }

      this.zoneDims = new ElevatorMenuLayout.R(this.rightX, this.speed[0].bottom() + 5, 128, 9);
      this.zoneCells = new ElevatorMenuLayout.R(this.rightX, this.zoneDims.bottom() + 1, 128, 9);
      int bottomY = height - 28;
      this.save = new ElevatorMenuLayout.R(width / 2 - 4 - 136, bottomY, 136, 18);
      this.close = new ElevatorMenuLayout.R(width / 2 + 4, bottomY, 136, 18);
      this.headingPlatform = new ElevatorMenuLayout.R(this.centreX, 32, this.centreW, 9);
      int limit = bottomY - 6;
      this.hover = new ElevatorMenuLayout.R(this.centreX, limit - 9, this.centreW, 9);
      this.counts = new ElevatorMenuLayout.R(this.centreX, this.hover.y - 1 - 9, this.centreW, 9);
      int layerY = this.counts.y - 4 - 14;
      this.layerPrev = new ElevatorMenuLayout.R(this.centreX, layerY, 16, 14);
      this.layerNext = new ElevatorMenuLayout.R(this.centreX + this.centreW - 16, layerY, 16, 14);
      this.layerLabel = new ElevatorMenuLayout.R(this.centreX + 18, layerY, this.centreW - 36, 14);
      int gridY = this.headingPlatform.bottom() + 3;
      this.grid = new ElevatorMenuLayout.R(this.centreX, gridY, this.centreW, layerY - 4 - gridY);
   }

   static int panelHeight(int screenHeight) {
      return Math.max(214, Math.min(250, screenHeight - 8));
   }

   static int panelWidth(int screenWidth) {
      return Math.max(410, Math.min(460, screenWidth - 8));
   }

   Map<String, ElevatorMenuLayout.R> all() {
      Map<String, ElevatorMenuLayout.R> all = new LinkedHashMap<>();
      all.put("headingSide", this.headingSide);
      all.put("sideN", this.side[0]);
      all.put("sideW", this.side[1]);
      all.put("ctrl", this.ctrl);
      all.put("sideE", this.side[2]);
      all.put("sideS", this.side[3]);
      all.put("labelShift", this.labelShift);

      for (int i = 0; i < 3; i++) {
         all.put("shiftAxis" + i, this.shiftAxis[i]);

         for (int k = 0; k < 4; k++) {
            all.put("shift" + i + "_" + k, this.shift[i][k]);
         }

         all.put("shiftValue" + i, this.shiftValue[i]);
      }

      all.put("labelName", this.labelName);
      all.put("nameBox", this.nameBox);
      all.put("headingPlatform", this.headingPlatform);
      all.put("grid", this.grid);
      all.put("layerPrev", this.layerPrev);
      all.put("layerLabel", this.layerLabel);
      all.put("layerNext", this.layerNext);
      all.put("counts", this.counts);
      all.put("hover", this.hover);
      all.put("headingSize", this.headingSize);

      for (int i = 0; i < 3; i++) {
         all.put("sizeLabel" + i, this.sizeLabel[i]);

         for (int k = 0; k < 4; k++) {
            all.put("size" + i + "_" + k, this.size[i][k]);
         }
      }

      all.put("labelSpeed", this.labelSpeed);

      for (int k = 0; k < 4; k++) {
         all.put("speed" + k, this.speed[k]);
      }

      all.put("zoneDims", this.zoneDims);
      all.put("zoneCells", this.zoneCells);
      all.put("save", this.save);
      all.put("close", this.close);
      return all;
   }

   record R(int x, int y, int w, int h) {
      boolean inside(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }

      boolean overlaps(ElevatorMenuLayout.R o) {
         return this.x < o.x + o.w && o.x < this.x + this.w && this.y < o.y + o.h && o.y < this.y + this.h;
      }

      int right() {
         return this.x + this.w;
      }

      int bottom() {
         return this.y + this.h;
      }
   }
}
