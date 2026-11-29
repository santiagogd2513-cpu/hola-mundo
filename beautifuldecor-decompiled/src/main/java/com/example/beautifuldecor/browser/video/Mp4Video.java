package com.example.beautifuldecor.browser.video;

import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.PriorityQueue;

public final class Mp4Video implements Closeable {
   public static final int MAX_PIXELS = 921600;
   private final Mp4 mp4;
   private final Mp4.Track track;
   private final H264Decoder decoder = new H264Decoder();
   private final PriorityQueue<Mp4Video.Entry> heap = new PriorityQueue<>();
   private final int width;
   private final int height;
   private final int depth;
   private int nextSample;
   private long seq;
   private boolean ended;

   private Mp4Video(Mp4 mp4, Mp4.Track track, int width, int height, int depth) {
      this.mp4 = mp4;
      this.track = track;
      this.width = width;
      this.height = height;
      this.depth = depth;
   }

   public static Mp4Video open(Path file) throws IOException {
      Mp4 m = Mp4.open(file);
      boolean ok = false;

      Mp4Video u;
      try {
         boolean cut = m.cutToFile();
         Mp4.Track v = m.video;
         if (cut && v != null && v.sampleCount() == 0) {
            throw new Mp4Video.Truncated(m.fileLength(), m.requiredBytes());
         }

         if (v == null) {
            throw new Mp4Video.Unsupported(m.unsupportedVideo != null ? m.unsupportedVideo : "");
         }

         if (v.sampleCount() == 0 || v.sps.isEmpty() || v.pps.isEmpty()) {
            throw new Mp4Video.Unsupported("");
         }

         H264Decoder probe = new H264Decoder();

         int[] size;
         try {
            probe.setParameterSets(v.sps, v.pps, v.nalLengthSize);
            size = probe.visibleSize();
         } catch (H264Decoder.Unsupported var15) {
            throw new Mp4Video.Unsupported(var15.getMessage());
         } catch (RuntimeException var16) {
            throw new Mp4Video.Unsupported("");
         }

         if (size == null || size[0] <= 0 || size[1] <= 0) {
            throw new Mp4Video.Unsupported("");
         }

         if ((long)size[0] * size[1] > 921600L) {
            throw new Mp4Video.Unsupported("size " + size[0] + "x" + size[1]);
         }

         Mp4Video r = new Mp4Video(m, v, size[0], size[1], reorderDepth(v));

         try {
            r.decoder.setParameterSets(v.sps, v.pps, v.nalLengthSize);
         } catch (H264Decoder.Unsupported var14) {
            throw new Mp4Video.Unsupported(var14.getMessage());
         }

         ok = true;
         u = r;
      } finally {
         if (!ok) {
            m.close();
         }
      }

      return u;
   }

   private static int reorderDepth(Mp4.Track v) {
      int n = v.sampleCount();
      long[] pts = new long[n];
      boolean sorted = true;

      for (int i = 0; i < n; i++) {
         pts[i] = v.ptsUs(i);
         if (i > 0 && pts[i] < pts[i - 1]) {
            sorted = false;
         }
      }

      if (sorted) {
         return 0;
      } else {
         Integer[] order = new Integer[n];

         for (int ix = 0; ix < n; ix++) {
            order[ix] = ix;
         }

         Arrays.sort(order, (a, b) -> {
            int c = Long.compare(pts[a], pts[b]);
            return c != 0 ? c : Integer.compare(a, b);
         });
         int depth = 0;

         for (int d = 0; d < n; d++) {
            depth = Math.max(depth, order[d] - d);
         }

         return Math.min(depth, 16);
      }
   }

   public int width() {
      return this.width;
   }

   public int height() {
      return this.height;
   }

   public long durationUs() {
      return this.mp4.durationUs();
   }

   public long fileLength() {
      return this.mp4.fileLength();
   }

   public long requiredBytes() {
      return this.mp4.requiredBytes();
   }

   public boolean isCut() {
      return this.mp4.isCut();
   }

   public int frameCount() {
      return this.track.sampleCount();
   }

   public Mp4Video.Frame next(long skipBeforeUs, int[] spare) throws IOException {
      try {
         while (this.heap.size() <= this.depth && (!this.ended || this.heap.isEmpty())) {
            if (this.ended) {
               return null;
            }

            if (this.nextSample >= this.track.sampleCount()) {
               H264Pic last = this.decoder.flush();
               if (last != null) {
                  this.decoder.release(last);
               }

               this.ended = true;
            } else {
               int i = this.nextSample++;
               H264Pic p = this.decoder.decode(this.mp4.readSample(this.track, i));
               if (p != null) {
                  p.ptsUs = this.track.ptsUs(i);
                  this.heap.add(new Mp4Video.Entry(p, this.seq++));
               }
            }
         }

         return this.convert(this.heap.poll().pic, skipBeforeUs, spare);
      } catch (H264Decoder.Unsupported var6) {
         throw new Mp4Video.Unsupported(var6.getMessage());
      }
   }

   private Mp4Video.Frame convert(H264Pic p, long skipBeforeUs, int[] spare) {
      long pts = p.ptsUs;
      int[] out = null;
      if (pts >= skipBeforeUs) {
         int need = this.width * this.height;
         out = spare != null && spare.length >= need ? spare : new int[need];
         p.toAbgr(out);
      }

      this.decoder.release(p);
      return new Mp4Video.Frame(pts, out);
   }

   @Override
   public void close() throws IOException {
      this.heap.clear();
      this.mp4.close();
   }

   private static final class Entry implements Comparable<Mp4Video.Entry> {
      final H264Pic pic;
      final long seq;

      Entry(H264Pic pic, long seq) {
         this.pic = pic;
         this.seq = seq;
      }

      public int compareTo(Mp4Video.Entry o) {
         int c = Long.compare(this.pic.ptsUs, o.pic.ptsUs);
         return c != 0 ? c : Long.compare(this.seq, o.seq);
      }
   }

   public static final class Frame {
      public final long ptsUs;
      public final int[] abgr;

      Frame(long ptsUs, int[] abgr) {
         this.ptsUs = ptsUs;
         this.abgr = abgr;
      }
   }

   public static final class Truncated extends IOException {
      private static final long serialVersionUID = 1L;
      public final long have;
      public final long need;

      public Truncated(long have, long need) {
         super("archivo cortado: mide " + have + " bytes y el video llega hasta el " + need);
         this.have = have;
         this.need = need;
      }
   }

   public static final class Unsupported extends IOException {
      private static final long serialVersionUID = 1L;

      public Unsupported(String message) {
         super(message);
      }
   }
}
