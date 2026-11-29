package com.example.beautifuldecor.megaphone.client;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.TargetDataLine;
import javax.sound.sampled.DataLine.Info;

final class JavaSoundMicBackend implements MicBackend {
   private TargetDataLine line;
   private byte[] raw = new byte[5120];

   @Override
   public String name() {
      return "JavaSound";
   }

   @Override
   public void open() throws Exception {
      AudioFormat format = new AudioFormat(16000.0F, 16, 1, true, false);
      Info info = new Info(TargetDataLine.class, format);
      if (!AudioSystem.isLineSupported(info)) {
         throw new IllegalStateException("Java Sound no encontró un micrófono");
      } else {
         TargetDataLine opened = (TargetDataLine)AudioSystem.getLine(info);
         opened.open(format, 32000);
         opened.start();
         this.line = opened;
      }
   }

   @Override
   public int read(short[] out, int max) {
      TargetDataLine current = this.line;
      if (current == null) {
         return 0;
      } else {
         int availableBytes = current.available();
         int n = Math.min(Math.min(availableBytes / 2, max), this.raw.length / 2);
         if (n <= 0) {
            return 0;
         } else {
            int got = current.read(this.raw, 0, n * 2) / 2;

            for (int i = 0; i < got; i++) {
               out[i] = (short)(this.raw[2 * i] & 255 | this.raw[2 * i + 1] << 8);
            }

            return got;
         }
      }
   }

   @Override
   public void close() {
      TargetDataLine current = this.line;
      this.line = null;
      if (current != null) {
         current.stop();
         current.close();
      }
   }
}
