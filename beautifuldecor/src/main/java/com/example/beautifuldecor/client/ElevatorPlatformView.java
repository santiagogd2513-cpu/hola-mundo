package com.example.beautifuldecor.client;

import java.util.Arrays;

final class ElevatorPlatformView {
   static final int EMPTY = 0;
   static final int STAYS = 1;
   static final int TOP = -1;

   private ElevatorPlatformView() {
   }

   static boolean isMovableCell(int cell) {
      return cell != 0 && cell != 1;
   }

   static ElevatorPlatformView.Grid scan(int sizeX, int sizeY, int sizeZ, int layer, ElevatorPlatformView.Source source) {
      int shownLayer = clampLayer(layer, sizeY);
      ElevatorPlatformView.Grid grid = new ElevatorPlatformView.Grid(sizeX, sizeY, sizeZ, shownLayer);

      for (int z = 0; z < sizeZ; z++) {
         for (int x = 0; x < sizeX; x++) {
            int shown = 0;
            int shownY = -1;

            for (int y = sizeY - 1; y >= 0; y--) {
               int cell = source.cell(x, y, z);
               if (cell != 0) {
                  if (cell == 1) {
                     grid.stays++;
                  } else {
                     grid.movable++;
                  }

                  if (shownLayer == -1) {
                     if (cell != 1) {
                        if (shown == 0 || shown == 1) {
                           shown = cell;
                           shownY = y;
                        }
                     } else if (shown == 0) {
                        shown = 1;
                        shownY = y;
                     }
                  } else if (y == shownLayer) {
                     shown = cell;
                     shownY = y;
                  }
               }
            }

            int i = grid.index(x, z);
            grid.cells[i] = shown;
            grid.heights[i] = shownY;
         }
      }

      return grid;
   }

   static int clampLayer(int layer, int sizeY) {
      return layer < 0 ? -1 : Math.min(layer, Math.max(0, sizeY - 1));
   }

   static int stepLayer(int layer, int delta, int sizeY) {
      int next = clampLayer(layer, sizeY);
      if (delta > 0) {
         return next == -1 ? 0 : clampLayer(next + 1, sizeY);
      } else {
         return next == -1 ? -1 : (next - 1 < 0 ? -1 : next - 1);
      }
   }

   static int shade(int argb, int layer, int sizeY) {
      if (sizeY <= 1) {
         return argb;
      } else {
         double factor = 0.62 + 0.38 * (layer + 1) / sizeY;
         int r = (int)Math.round((argb >> 16 & 0xFF) * factor);
         int g = (int)Math.round((argb >> 8 & 0xFF) * factor);
         int b = (int)Math.round((argb & 0xFF) * factor);
         return 0xFF000000 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
      }
   }

   static int cellSize(int areaW, int areaH, int sizeX, int sizeZ, int max) {
      int fit = Math.min(areaW / Math.max(1, sizeX), areaH / Math.max(1, sizeZ));
      return Math.max(1, Math.min(max, fit));
   }

   static int cellAt(double mx, double my, int gridX, int gridY, int cell, int sizeX, int sizeZ) {
      if (!(mx < gridX) && !(my < gridY)) {
         int cx = (int)((mx - gridX) / cell);
         int cz = (int)((my - gridY) / cell);
         return cx < sizeX && cz < sizeZ ? cz * sizeX + cx : -1;
      } else {
         return -1;
      }
   }

   static int[] markerCenter(int gridX, int gridY, int cell, int sizeX, int sizeZ, int rx, int rz, int offset) {
      int mx = rx < 0 ? gridX - offset : (rx >= sizeX ? gridX + sizeX * cell + offset : gridX + rx * cell + cell / 2);
      int my = rz < 0 ? gridY - offset : (rz >= sizeZ ? gridY + sizeZ * cell + offset : gridY + rz * cell + cell / 2);
      return new int[]{mx, my};
   }

   static char widthAxis(boolean facingAlongZ) {
      return (char)(facingAlongZ ? 'X' : 'Z');
   }

   static char depthAxis(boolean facingAlongZ) {
      return (char)(facingAlongZ ? 'Z' : 'X');
   }

   static final class Grid {
      final int sizeX;
      final int sizeY;
      final int sizeZ;
      final int layer;
      final int[] cells;
      final int[] heights;
      int movable;
      int stays;

      Grid(int sizeX, int sizeY, int sizeZ, int layer) {
         this.sizeX = sizeX;
         this.sizeY = sizeY;
         this.sizeZ = sizeZ;
         this.layer = layer;
         this.cells = new int[sizeX * sizeZ];
         this.heights = new int[sizeX * sizeZ];
         Arrays.fill(this.heights, -1);
      }

      int index(int x, int z) {
         return z * this.sizeX + x;
      }
   }

   interface Source {
      int cell(int var1, int var2, int var3);
   }
}
