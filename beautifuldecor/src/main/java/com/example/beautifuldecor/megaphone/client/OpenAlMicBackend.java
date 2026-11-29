package com.example.beautifuldecor.megaphone.client;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;

final class OpenAlMicBackend implements MicBackend {
   private static final int MAX_READ = 2560;
   private long device;
   private ByteBuffer bytes;
   private ShortBuffer shorts;

   @Override
   public String name() {
      return "OpenAL";
   }

   @Override
   public void open() {
      long dev = ALC11.alcCaptureOpenDevice((ByteBuffer)null, 16000, 4353, 16000);
      if (dev == 0L) {
         throw new IllegalStateException("OpenAL no encontró un micrófono (error " + ALC10.alcGetError(0L) + ")");
      } else {
         this.device = dev;
         this.bytes = BufferUtils.createByteBuffer(5120).order(ByteOrder.nativeOrder());
         this.shorts = this.bytes.asShortBuffer();
         ALC11.alcCaptureStart(dev);
      }
   }

   @Override
   public int read(short[] out, int max) {
      if (this.device == 0L) {
         return 0;
      } else {
         int available = ALC10.alcGetInteger(this.device, 786);
         if (available <= 0) {
            return 0;
         } else {
            int n = Math.min(available, Math.min(max, 2560));
            this.bytes.clear();
            ALC11.alcCaptureSamples(this.device, this.bytes, n);
            this.shorts.clear();
            this.shorts.get(out, 0, n);
            return n;
         }
      }
   }

   @Override
   public void close() {
      long dev = this.device;
      this.device = 0L;
      if (dev != 0L) {
         try {
            ALC11.alcCaptureStop(dev);
         } finally {
            ALC11.alcCaptureCloseDevice(dev);
         }
      }
   }
}
