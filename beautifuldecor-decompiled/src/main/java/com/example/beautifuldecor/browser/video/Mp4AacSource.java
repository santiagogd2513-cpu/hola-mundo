package com.example.beautifuldecor.browser.video;

import com.example.beautifuldecor.browser.audio.AacDecoder;
import com.example.beautifuldecor.browser.audio.PcmSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;

public final class Mp4AacSource implements PcmSource {
   private static final int MAX_BAD_UNITS = 100;
   private static final int SILENT_RATE = 8000;
   private final Mp4 mp4;
   private final Mp4.Track track;
   private final AacDecoder decoder;
   private final int channels;
   private int next;
   private byte[] pending = new byte[0];
   private int pendingPos;
   private long skipBytes = -1L;
   private int bad;

   private Mp4AacSource(Mp4 mp4, Mp4.Track track, AacDecoder decoder) {
      this.mp4 = mp4;
      this.track = track;
      this.decoder = decoder;
      this.channels = decoder.channels();
   }

   public static boolean looksLikeMp4(byte[] head) {
      if (head != null && head.length >= 8) {
         String type = new String(head, 4, 4, StandardCharsets.ISO_8859_1);

         return switch (type) {
            case "ftyp", "moov", "mdat", "free", "skip", "wide", "styp", "moof", "pnot" -> true;
            default -> false;
         };
      } else {
         return false;
      }
   }

   public static PcmSource open(Path file) throws IOException {
      Mp4 m = Mp4.open(file);
      boolean ok = false;

      try {
         m.cutToFile();
         Mp4.Track a = m.audio;
         if (a == null || a.audioConfig == null || a.objectType != 64 || a.sampleCount() == 0) {
            long dur = m.durationUs();
            return new Mp4AacSource.Silence(dur);
         } else {
            AacDecoder d;
            try {
               d = new AacDecoder(a.audioConfig);
            } catch (RuntimeException var10) {
               return new Mp4AacSource.Silence(m.durationUs());
            }

            Mp4AacSource s = new Mp4AacSource(m, a, d);
            ok = true;
            return s;
         }
      } finally {
         if (!ok) {
            m.close();
         }
      }
   }

   @Override
   public int channels() {
      return this.channels;
   }

   @Override
   public int sampleRate() {
      return this.decoder.sampleRate();
   }

   @Override
   public int read(byte[] buf) throws IOException {
      while (this.pendingPos >= this.pending.length) {
         if (this.next >= this.track.sampleCount()) {
            return -1;
         }

         this.fill();
      }

      int n = Math.min(buf.length, this.pending.length - this.pendingPos);
      System.arraycopy(this.pending, this.pendingPos, buf, 0, n);
      this.pendingPos += n;
      return n;
   }

   private void fill() throws IOException {
      int i = this.next++;
      if (this.skipBytes < 0L) {
         long pts = this.track.ptsUs(0);
         this.skipBytes = pts < 0L ? (-pts * this.decoder.sampleRate() + 500000L) / 1000000L * 2L * this.channels : 0L;
      }

      byte[] pcm;
      try {
         short[] s = this.decoder.decode(this.mp4.readSample(this.track, i));
         pcm = new byte[s.length * 2];

         for (int k = 0; k < s.length; k++) {
            pcm[2 * k] = (byte)s[k];
            pcm[2 * k + 1] = (byte)(s[k] >> 8);
         }

         this.bad = 0;
      } catch (RuntimeException var5) {
         if (++this.bad > 100) {
            throw new IOException("audio AAC dañado", var5);
         }

         pcm = new byte[2048 * this.channels];
      }

      int skip = (int)Math.min((long)pcm.length, this.skipBytes);
      this.skipBytes -= skip;
      this.pending = pcm;
      this.pendingPos = skip;
   }

   @Override
   public void close() throws IOException {
      this.mp4.close();
   }

   private static final class Silence implements PcmSource {
      private long bytesLeft;

      Silence(long durationUs) {
         long frames = Math.max(8000L, durationUs * 8000L / 1000000L);
         this.bytesLeft = frames * 2L;
      }

      @Override
      public int channels() {
         return 1;
      }

      @Override
      public int sampleRate() {
         return 8000;
      }

      @Override
      public int read(byte[] buf) {
         if (this.bytesLeft <= 0L) {
            return -1;
         } else {
            int n = (int)Math.min((long)buf.length, this.bytesLeft);
            n &= -2;
            if (n <= 0) {
               return -1;
            } else {
               Arrays.fill(buf, 0, n, (byte)0);
               this.bytesLeft -= n;
               return n;
            }
         }
      }

      @Override
      public void close() {
         this.bytesLeft = 0L;
      }
   }
}
