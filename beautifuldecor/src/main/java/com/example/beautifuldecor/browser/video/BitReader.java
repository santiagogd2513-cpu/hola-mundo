package com.example.beautifuldecor.browser.video;

public final class BitReader {
   final byte[] buf;
   int pos;
   final int endBits;
   private int stopBit = -2;

   public BitReader(byte[] data, int offset, int length) {
      this.buf = data;
      this.pos = offset * 8;
      this.endBits = (offset + length) * 8;
   }

   public int bitPos() {
      return this.pos;
   }

   public void setBitPos(int p) {
      this.pos = p;
   }

   public int bitsLeft() {
      return this.endBits - this.pos;
   }

   public int peek(int n) {
      int p = this.pos >> 3;
      int len = this.endBits >> 3;
      long v;
      if (p + 4 < len) {
         byte[] b = this.buf;
         v = (long)(b[p] & 255) << 32 | (long)(b[p + 1] & 255) << 24 | (b[p + 2] & 255) << 16 | (b[p + 3] & 255) << 8 | b[p + 4] & 255;
      } else {
         v = 0L;

         for (int i = 0; i < 5; i++) {
            v = v << 8 | (p + i < len ? this.buf[p + i] & 255 : 0);
         }
      }

      int shift = 40 - (this.pos & 7) - n;
      return (int)(v >>> shift & (1L << n) - 1L);
   }

   public void skip(int n) {
      this.pos += n;
   }

   public int u(int n) {
      if (n == 0) {
         return 0;
      } else {
         int v = this.peek(n);
         this.pos += n;
         return v;
      }
   }

   public int u1() {
      int p = this.pos++;
      int i = p >> 3;
      return i >= this.endBits >> 3 ? 0 : this.buf[i] >> 7 - (p & 7) & 1;
   }

   public boolean flag() {
      return this.u1() != 0;
   }

   public int ue() {
      int w = this.peek(32);
      if (w != 0) {
         int lz = Integer.numberOfLeadingZeros(w);
         if (lz <= 15) {
            int len = 2 * lz + 1;
            this.pos += len;
            return (w >>> 32 - len) - 1;
         }
      }

      int zeros = 0;

      while (this.u1() == 0) {
         if (++zeros > 32 || this.pos > this.endBits + 64) {
            throw new IllegalStateException("exp-golomb inválido");
         }
      }

      long v = zeros == 0 ? 0L : this.u(zeros) & 4294967295L;
      return (int)((1L << zeros) - 1L + v);
   }

   public int se() {
      int k = this.ue();
      return (k & 1) != 0 ? k + 1 >> 1 : -(k >> 1);
   }

   public int te(int max) {
      return max > 1 ? this.ue() : this.u1() ^ 1;
   }

   public boolean byteAligned() {
      return (this.pos & 7) == 0;
   }

   public void alignToByte() {
      this.pos = this.pos + 7 & -8;
   }

   public boolean moreRbspData() {
      if (this.stopBit == -2) {
         int last = (this.endBits >> 3) - 1;

         while (last >= 0 && this.buf[last] == 0) {
            last--;
         }

         this.stopBit = last < 0 ? -1 : last * 8 + 7 - Integer.numberOfTrailingZeros(this.buf[last] & 255);
      }

      return this.pos < this.stopBit;
   }
}
