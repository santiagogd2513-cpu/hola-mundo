package com.example.beautifuldecor.browser.video;

final class H264Inter {
   private H264Inter() {
   }

   private static int clip(int v) {
      return v < 0 ? 0 : Math.min(v, 255);
   }

   static void luma(byte[] ref, int pw, int ph, int x, int y, int fx, int fy, int w, int h, byte[] out, int outOff, int outStride, H264Inter.Scratch sc) {
      byte[] src;
      int base;
      int stride;
      if (x - 2 >= 0 && y - 2 >= 0 && x + w + 3 <= pw && y + h + 3 <= ph) {
         src = ref;
         stride = pw;
         base = y * pw + x;
      } else {
         int ew = w + 5;
         int eh = h + 5;
         byte[] e = sc.edge;

         for (int j = 0; j < eh; j++) {
            int yy = y - 2 + j;
            yy = yy < 0 ? 0 : Math.min(yy, ph - 1);
            int row = yy * pw;

            for (int i = 0; i < ew; i++) {
               int xx = x - 2 + i;
               xx = xx < 0 ? 0 : Math.min(xx, pw - 1);
               e[j * ew + i] = ref[row + xx];
            }
         }

         src = e;
         stride = ew;
         base = 2 * ew + 2;
      }

      if (fx == 0 && fy == 0) {
         for (int j = 0; j < h; j++) {
            System.arraycopy(src, base + j * stride, out, outOff + j * outStride, w);
         }
      } else if (fy == 0) {
         for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
               int b = bHalf(src, base + j * stride + i);
               if (fx == 2) {
                  out[outOff + j * outStride + i] = (byte)b;
               } else {
                  int g = src[base + j * stride + i + (fx == 3 ? 1 : 0)] & 255;
                  out[outOff + j * outStride + i] = (byte)(g + b + 1 >> 1);
               }
            }
         }
      } else if (fx == 0) {
         for (int j = 0; j < h; j++) {
            for (int ix = 0; ix < w; ix++) {
               int hh = hHalf(src, base + j * stride + ix, stride);
               if (fy == 2) {
                  out[outOff + j * outStride + ix] = (byte)hh;
               } else {
                  int g = src[base + (j + (fy == 3 ? 1 : 0)) * stride + ix] & 255;
                  out[outOff + j * outStride + ix] = (byte)(g + hh + 1 >> 1);
               }
            }
         }
      } else if (fx != 2 && fy != 2) {
         for (int j = 0; j < h; j++) {
            for (int ixx = 0; ixx < w; ixx++) {
               int b = bHalf(src, base + (j + (fy == 3 ? 1 : 0)) * stride + ixx);
               int hh = hHalf(src, base + j * stride + ixx + (fx == 3 ? 1 : 0), stride);
               out[outOff + j * outStride + ixx] = (byte)(b + hh + 1 >> 1);
            }
         }
      } else {
         int[] tmp = sc.tmp;

         for (int j = -2; j < h + 3; j++) {
            for (int ixx = 0; ixx < w; ixx++) {
               int p = base + j * stride + ixx;
               tmp[(j + 2) * w + ixx] = (src[p - 2] & 255)
                  - 5 * (src[p - 1] & 255)
                  + 20 * (src[p] & 255)
                  + 20 * (src[p + 1] & 255)
                  - 5 * (src[p + 2] & 255)
                  + (src[p + 3] & 255);
            }
         }

         for (int j = 0; j < h; j++) {
            for (int ixx = 0; ixx < w; ixx++) {
               int t = (j + 2) * w + ixx;
               int j1 = tmp[t - 2 * w] - 5 * tmp[t - w] + 20 * tmp[t] + 20 * tmp[t + w] - 5 * tmp[t + 2 * w] + tmp[t + 3 * w];
               int jj = clip(j1 + 512 >> 10);
               int res;
               if (fx == 2 && fy == 2) {
                  res = jj;
               } else if (fx == 2) {
                  int bb = clip(tmp[t + (fy == 3 ? w : 0)] + 16 >> 5);
                  res = jj + bb + 1 >> 1;
               } else {
                  int hh = hHalf(src, base + j * stride + ixx + (fx == 3 ? 1 : 0), stride);
                  res = jj + hh + 1 >> 1;
               }

               out[outOff + j * outStride + ixx] = (byte)res;
            }
         }
      }
   }

   private static int bHalf(byte[] s, int p) {
      int v = (s[p - 2] & 255) - 5 * (s[p - 1] & 255) + 20 * (s[p] & 255) + 20 * (s[p + 1] & 255) - 5 * (s[p + 2] & 255) + (s[p + 3] & 255);
      return clip(v + 16 >> 5);
   }

   private static int hHalf(byte[] s, int p, int stride) {
      int v = (s[p - 2 * stride] & 255)
         - 5 * (s[p - stride] & 255)
         + 20 * (s[p] & 255)
         + 20 * (s[p + stride] & 255)
         - 5 * (s[p + 2 * stride] & 255)
         + (s[p + 3 * stride] & 255);
      return clip(v + 16 >> 5);
   }

   static void chroma(byte[] ref, int pw, int ph, int x, int y, int fx, int fy, int w, int h, byte[] out, int outOff, int outStride, H264Inter.Scratch sc) {
      byte[] src;
      int base;
      int stride;
      if (x >= 0 && y >= 0 && x + w + 1 <= pw && y + h + 1 <= ph) {
         src = ref;
         stride = pw;
         base = y * pw + x;
      } else {
         int ew = w + 1;
         int eh = h + 1;
         byte[] e = sc.edge;

         for (int j = 0; j < eh; j++) {
            int yy = y + j;
            yy = yy < 0 ? 0 : Math.min(yy, ph - 1);
            int row = yy * pw;

            for (int i = 0; i < ew; i++) {
               int xx = x + i;
               xx = xx < 0 ? 0 : Math.min(xx, pw - 1);
               e[j * ew + i] = ref[row + xx];
            }
         }

         src = e;
         stride = ew;
         base = 0;
      }

      int wa = (8 - fx) * (8 - fy);
      int wb = fx * (8 - fy);
      int wc = (8 - fx) * fy;
      int wd = fx * fy;

      for (int j = 0; j < h; j++) {
         int p = base + j * stride;

         for (int i = 0; i < w; i++) {
            int v = wa * (src[p + i] & 255) + wb * (src[p + i + 1] & 255) + wc * (src[p + i + stride] & 255) + wd * (src[p + i + stride + 1] & 255);
            out[outOff + j * outStride + i] = (byte)(v + 32 >> 6);
         }
      }
   }

   static final class Scratch {
      final byte[] edge = new byte[441];
      final int[] tmp = new int[336];
   }
}
