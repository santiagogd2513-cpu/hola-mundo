package com.example.beautifuldecor.browser.video;

import java.io.Closeable;
import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Mp4 implements Closeable {
   private final RandomAccessFile file;
   private final long fileLength;
   public Mp4.Track video;
   public Mp4.Track audio;
   public String unsupportedVideo;
   public String unsupportedAudio;
   private final List<Mp4.Track> tracks = new ArrayList<>();
   private boolean fragmented;
   private long movieTimescale = 1000L;
   private long movieDuration;
   private long requiredBeforeCut;

   private Mp4(RandomAccessFile f) throws IOException {
      this.file = f;
      this.fileLength = f.length();
   }

   public static Mp4 open(Path path) throws IOException {
      RandomAccessFile f = new RandomAccessFile(path.toFile(), "r");
      Mp4 m = new Mp4(f);

      try {
         m.parseTop();
         m.pick();
         return m;
      } catch (RuntimeException | IOException e) {
         f.close();
         throw e;
      }
   }

   @Override
   public void close() throws IOException {
      this.file.close();
   }

   public long durationUs() {
      long d = 0L;
      if (this.video != null) {
         d = Math.max(d, this.video.durationUs());
      }

      if (this.audio != null) {
         d = Math.max(d, this.audio.durationUs());
      }

      if (d == 0L && this.movieDuration > 0L) {
         d = this.movieDuration * 1000000L / Math.max(1L, this.movieTimescale);
      }

      return d;
   }

   public long fileLength() {
      return this.fileLength;
   }

   public long requiredBytes() {
      long max = this.requiredBeforeCut;

      for (Mp4.Track t : new Mp4.Track[]{this.video, this.audio}) {
         if (t != null) {
            for (int i = 0; i < t.count; i++) {
               max = Math.max(max, t.offset[i] + t.size[i]);
            }
         }
      }

      return max;
   }

   public boolean isCut() {
      return this.requiredBytes() > this.fileLength;
   }

   public boolean cutToFile() {
      long required = this.requiredBytes();
      if (required <= this.fileLength) {
         return false;
      } else {
         this.requiredBeforeCut = required;
         Mp4.Track[] ts = new Mp4.Track[]{this.video, this.audio};
         int[] inside = new int[2];
         long limit = 9223372036854775807L;

         for (int n = 0; n < 2; n++) {
            Mp4.Track t = ts[n];
            if (t != null) {
               int k = 0;

               while (k < t.count && t.size[k] >= 0 && t.offset[k] >= 0L && t.offset[k] + t.size[k] <= this.fileLength) {
                  k++;
               }

               inside[n] = k;
               if (k < t.count) {
                  limit = Math.min(limit, k == 0 ? 0L : t.dtsUs(k));
               }
            }
         }

         for (int nx = 0; nx < 2; nx++) {
            Mp4.Track t = ts[nx];
            if (t != null) {
               int k = inside[nx];

               while (k > 0 && t.dtsUs(k - 1) >= limit) {
                  k--;
               }

               t.count = k;
            }
         }

         return true;
      }
   }

   public synchronized byte[] readSample(Mp4.Track t, int i) throws IOException {
      int n = t.size[i];
      if (n >= 0 && t.offset[i] >= 0L && t.offset[i] + n <= this.fileLength) {
         byte[] b = new byte[n];
         this.file.seek(t.offset[i]);
         this.file.readFully(b);
         return b;
      } else {
         throw new EOFException(
            "muestra fuera del archivo (muestra "
               + i
               + " de "
               + t.count
               + ", hasta el byte "
               + (t.offset[i] + n)
               + " y el archivo mide "
               + this.fileLength
               + ")"
         );
      }
   }

   private byte[] readAt(long pos, int n) throws IOException {
      if (pos >= 0L && pos + n <= this.fileLength) {
         byte[] b = new byte[n];
         synchronized (this) {
            this.file.seek(pos);
            this.file.readFully(b);
            return b;
         }
      } else {
         throw new EOFException("caja truncada");
      }
   }

   private void parseTop() throws IOException {
      long pos = 0L;
      boolean gotMoov = false;

      while (pos + 8L <= this.fileLength) {
         byte[] h = this.readAt(pos, 8);
         long size = u32(h, 0);
         String type = new String(h, 4, 4, StandardCharsets.ISO_8859_1);
         long header = 8L;
         if (size == 1L) {
            byte[] big = this.readAt(pos + 8L, 8);
            size = u32(big, 0) << 32 | u32(big, 4);
            header = 16L;
         } else if (size == 0L) {
            size = this.fileLength - pos;
         }

         if (size < header || pos + size > this.fileLength) {
            if (!type.equals("mdat")) {
               if (!gotMoov) {
                  throw new IOException("caja dañada o archivo incompleto (" + type + ")");
               }
               break;
            }

            size = this.fileLength - pos;
         }

         if (type.equals("moov")) {
            if (size > 67108864L) {
               throw new IOException("moov demasiado grande");
            }

            ByteBuffer bb = ByteBuffer.wrap(this.readAt(pos + header, (int)(size - header)));
            this.parseMoov(bb);
            gotMoov = true;
         } else if (type.equals("moof")) {
            if (!gotMoov) {
               throw new IOException("fragmento antes del moov");
            }

            ByteBuffer bb = ByteBuffer.wrap(this.readAt(pos + header, (int)Math.min(size - header, 16777216L)));
            this.parseMoof(bb, pos);
         }

         pos += size;
      }

      if (!gotMoov) {
         throw new IOException("no es un MP4 (no hay moov)");
      }
   }

   private static long u32(byte[] b, int o) {
      return (b[o] & 255L) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255;
   }

   private static void children(ByteBuffer bb, Mp4.Visitor v) throws IOException {
      while (bb.remaining() >= 8) {
         int start = bb.position();
         long size = bb.getInt() & 4294967295L;
         byte[] t = new byte[4];
         bb.get(t);
         String type = new String(t, StandardCharsets.ISO_8859_1);
         int header = 8;
         if (size == 1L) {
            if (bb.remaining() < 8) {
               return;
            }

            size = bb.getLong();
            header = 16;
         } else if (size == 0L) {
            size = bb.limit() - start;
         }

         if (size < header || start + size > bb.limit()) {
            return;
         }

         ByteBuffer body = bb.duplicate();
         body.position(start + header);
         body.limit((int)(start + size));
         body = body.slice();
         v.visit(type, body);
         bb.position((int)(start + size));
      }
   }

   private void parseMoov(ByteBuffer moov) throws IOException {
      children(moov, (type, body) -> {
         switch (type) {
            case "mvhd":
               int ver = body.get() & 255;
               body.position(body.position() + 3);
               if (ver == 1) {
                  body.position(body.position() + 16);
                  this.movieTimescale = body.getInt() & 4294967295L;
                  this.movieDuration = body.getLong();
               } else {
                  body.position(body.position() + 8);
                  this.movieTimescale = body.getInt() & 4294967295L;
                  this.movieDuration = body.getInt() & 4294967295L;
               }
               break;
            case "trak":
               Mp4.Track t = new Mp4.Track();
               this.parseTrak(body, t);
               if (t.timescale > 0) {
                  this.tracks.add(t);
               }
               break;
            case "mvex":
               this.fragmented = true;
               children(body, (t2, b2) -> {
                  if (t2.equals("trex")) {
                     b2.position(b2.position() + 4);
                     int id = b2.getInt();
                     b2.getInt();
                     int dd = b2.getInt();
                     int ds = b2.getInt();
                     int df = b2.getInt();

                     for (Mp4.Track tx : this.tracks) {
                        if (tx.id == id) {
                           tx.defDuration = dd;
                           tx.defSize = ds;
                           tx.defFlags = df;
                        }
                     }
                  }
               });
         }
      });
   }

   private void parseTrak(ByteBuffer trak, Mp4.Track t) throws IOException {
      long[] editMedia = new long[]{0L};
      children(trak, (type, body) -> {
         switch (type) {
            case "tkhd":
               int ver = body.get() & 255;
               body.position(body.position() + 3);
               if (ver == 1) {
                  body.position(body.position() + 16);
                  t.id = body.getInt();
               } else {
                  body.position(body.position() + 8);
                  t.id = body.getInt();
               }
               break;
            case "edts":
               children(body, (t2, b2) -> {
                  if (t2.equals("elst")) {
                     int verx = b2.get() & 255;
                     b2.position(b2.position() + 3);
                     int n = b2.getInt();

                     for (int i = 0; i < n && b2.remaining() >= (verx == 1 ? 20 : 12); i++) {
                        long mediaTime;
                        if (verx == 1) {
                           b2.getLong();
                           mediaTime = b2.getLong();
                        } else {
                           b2.getInt();
                           mediaTime = b2.getInt();
                        }

                        b2.getInt();
                        if (mediaTime >= 0L) {
                           editMedia[0] = mediaTime;
                           break;
                        }
                     }
                  }
               });
               break;
            case "mdia":
               this.parseMdia(body, t);
         }
      });
      t.editShift = editMedia[0];
   }

   private void parseMdia(ByteBuffer mdia, Mp4.Track t) throws IOException {
      children(mdia, (type, body) -> {
         switch (type) {
            case "mdhd":
               int ver = body.get() & 255;
               body.position(body.position() + 3);
               if (ver == 1) {
                  body.position(body.position() + 16);
                  t.timescale = body.getInt();
                  t.durationUnits = body.getLong();
               } else {
                  body.position(body.position() + 8);
                  t.timescale = body.getInt();
                  t.durationUnits = body.getInt() & 4294967295L;
               }
               break;
            case "hdlr":
               body.position(body.position() + 8);
               byte[] h = new byte[4];
               body.get(h);
               t.handler = new String(h, StandardCharsets.ISO_8859_1);
               break;
            case "minf":
               children(body, (t2, b2) -> {
                  if (t2.equals("stbl")) {
                     this.parseStbl(b2, t);
                  }
               });
         }
      });
   }

   private void parseStbl(ByteBuffer stbl, Mp4.Track t) throws IOException {
      int[] var10000 = new int[]{0};
      long[] chunkOffsets = new long[0];
      int[][] stsc = new int[0][];
      int[] sizes = new int[0];
      var10000 = new int[]{0};
      long[] durationsFlat = null;
      int[] sttsCounts = new int[0];
      int[] sttsDeltas = new int[0];
      int[] cttsCounts = new int[0];
      int[] cttsOffs = new int[0];
      int[] syncList = null;
      boolean[] var47 = new boolean[]{false};
      Object[] holder = new Object[8];
      children(stbl, (type, body) -> {
         switch (type) {
            case "stsd":
               this.parseStsd(body, t);
               break;
            case "stts":
               body.position(body.position() + 4);
               int nx = body.getInt();
               int[] c = new int[nx];
               int[] d = new int[nx];

               for (int i = 0; i < nx; i++) {
                  c[i] = body.getInt();
                  d[i] = body.getInt();
               }

               holder[0] = c;
               holder[1] = d;
               break;
            case "ctts":
               int ver = body.get() & 255;
               body.position(body.position() + 3);
               int nxxxxx = body.getInt();
               int[] ctsCounts = new int[nxxxxx];
               int[] ctsOffsets = new int[nxxxxx];

               for (int i = 0; i < nxxxxx; i++) {
                  ctsCounts[i] = body.getInt();
                  ctsOffsets[i] = body.getInt();
               }

               holder[2] = ctsCounts;
               holder[3] = ctsOffsets;
               break;
            case "stsc":
               body.position(body.position() + 4);
               int nxx = body.getInt();
               int[][] sx = new int[nxx][3];

               for (int i = 0; i < nxx; i++) {
                  sx[i][0] = body.getInt();
                  sx[i][1] = body.getInt();
                  sx[i][2] = body.getInt();
               }

               holder[4] = sx;
               break;
            case "stsz":
               body.position(body.position() + 4);
               int cs = body.getInt();
               int nxxxxxx = body.getInt();
               int[] szx = new int[nxxxxxx];

               for (int i = 0; i < nxxxxxx; i++) {
                  szx[i] = cs != 0 ? cs : body.getInt();
               }

               holder[5] = szx;
               break;
            case "stco":
               body.position(body.position() + 4);
               int nxxx = body.getInt();
               long[] stcoOffsets = new long[nxxx];

               for (int i = 0; i < nxxx; i++) {
                  stcoOffsets[i] = body.getInt() & 4294967295L;
               }

               holder[6] = stcoOffsets;
               break;
            case "co64":
               body.position(body.position() + 4);
               int nxxxxxxx = body.getInt();
               long[] chunkOffsets64 = new long[nxxxxxxx];

               for (int i = 0; i < nxxxxxxx; i++) {
                  chunkOffsets64[i] = body.getLong();
               }

               holder[6] = chunkOffsets64;
               break;
            case "stss":
               body.position(body.position() + 4);
               int nxxxx = body.getInt();
               int[] sxx = new int[nxxxx];

               for (int i = 0; i < nxxxx; i++) {
                  sxx[i] = body.getInt();
               }

               holder[7] = sxx;
         }
      });
      int[] sc = (int[])holder[0];
      int[] sd = (int[])holder[1];
      int[] sz = (int[])holder[5];
      long[] co = (long[])holder[6];
      int[][] sts = (int[][])holder[4];
      if (sz != null && co != null && sts != null && sc != null) {
         int n = sz.length;
         t.grow(n);
         t.count = n;
         int sample = 0;

         for (int c = 0; c < co.length && sample < n; c++) {
            int chunkNo = c + 1;
            int per = 0;

            for (int[] e : sts) {
               if (e[0] <= chunkNo) {
                  per = e[1];
               }
            }

            long off = co[c];

            for (int k = 0; k < per && sample < n; sample++) {
               t.offset[sample] = off;
               t.size[sample] = sz[sample];
               off += sz[sample];
               k++;
            }
         }

         if (sample < n) {
            t.count = sample;
            n = sample;
         }

         long time = 0L;
         int idx = 0;

         for (int ex = 0; ex < sc.length && idx < n; ex++) {
            for (int k = 0; k < sc[ex] && idx < n; idx++) {
               t.dts[idx] = time;
               time += sd[ex] & 4294967295L;
               k++;
            }
         }

         while (idx < n) {
            t.dts[idx] = time;
            idx++;
         }

         int[] cc = (int[])holder[2];
         int[] co2 = (int[])holder[3];
         if (cc != null) {
            idx = 0;

            for (int ex = 0; ex < cc.length && idx < n; ex++) {
               for (int k = 0; k < cc[ex] && idx < n; idx++) {
                  t.cts[idx] = co2[ex];
                  k++;
               }
            }
         }

         int[] ss = (int[])holder[7];
         if (ss == null) {
            Arrays.fill(t.sync, 0, n, true);
         } else {
            for (int s : ss) {
               if (s >= 1 && s <= n) {
                  t.sync[s - 1] = true;
               }
            }
         }
      }
   }

   private void parseStsd(ByteBuffer stsd, Mp4.Track t) throws IOException {
      stsd.position(stsd.position() + 4);
      int entries = stsd.getInt();
      if (entries >= 1) {
         int start = stsd.position();
         long size = stsd.getInt() & 4294967295L;
         byte[] ty = new byte[4];
         stsd.get(ty);
         t.codec = new String(ty, StandardCharsets.ISO_8859_1);
         int end = (int)Math.min((long)stsd.limit(), start + size);
         if (t.handler.equals("vide")) {
            stsd.position(stsd.position() + 6 + 2 + 16);
            t.width = stsd.getShort() & '\uffff';
            t.height = stsd.getShort() & '\uffff';
            stsd.position(start + 8 + 78);
         } else {
            if (!t.handler.equals("soun")) {
               return;
            }

            stsd.position(stsd.position() + 6 + 2);
            int ver = stsd.getShort() & '\uffff';
            stsd.position(stsd.position() + 6);
            t.channels = stsd.getShort() & '\uffff';
            stsd.position(stsd.position() + 2 + 2 + 2);
            t.sampleRate = stsd.getInt() >>> 16;
            if (ver == 1) {
               stsd.position(stsd.position() + 16);
            } else if (ver == 2) {
               stsd.position(stsd.position() + 36);
            }
         }

         if (stsd.position() < end) {
            ByteBuffer kids = stsd.duplicate();
            kids.limit(end);
            kids = kids.slice();
            children(kids, (type, body) -> {
               if (type.equals("avcC")) {
                  byte[] raw = new byte[body.remaining()];
                  body.get(raw);
                  t.avcC = raw;
                  parseAvcC(raw, t);
               } else if (type.equals("esds")) {
                  body.position(body.position() + 4);
                  parseEsds(body, t);
               } else if (type.equals("wave")) {
                  children(body, (t2, b2) -> {
                     if (t2.equals("esds")) {
                        b2.position(b2.position() + 4);
                        parseEsds(b2, t);
                     }
                  });
               }
            });
         }
      }
   }

   private static void parseAvcC(byte[] raw, Mp4.Track t) {
      if (raw.length >= 7) {
         t.nalLengthSize = (raw[4] & 3) + 1;
         int p = 5;
         int ns = raw[p++] & 31;

         for (int i = 0; i < ns && p + 2 <= raw.length; i++) {
            int len = (raw[p] & 255) << 8 | raw[p + 1] & 255;
            p += 2;
            if (p + len > raw.length) {
               return;
            }

            t.sps.add(Arrays.copyOfRange(raw, p, p + len));
            p += len;
         }

         if (p < raw.length) {
            int np = raw[p++] & 255;

            for (int i = 0; i < np && p + 2 <= raw.length; i++) {
               int len = (raw[p] & 255) << 8 | raw[p + 1] & 255;
               p += 2;
               if (p + len > raw.length) {
                  return;
               }

               t.pps.add(Arrays.copyOfRange(raw, p, p + len));
               p += len;
            }
         }
      }
   }

   private static int descLen(ByteBuffer b) {
      int len = 0;

      for (int i = 0; i < 4 && b.hasRemaining(); i++) {
         int x = b.get() & 255;
         len = len << 7 | x & 127;
         if ((x & 128) == 0) {
            break;
         }
      }

      return len;
   }

   private static void parseEsds(ByteBuffer b, Mp4.Track t) {
      try {
         while (b.remaining() >= 2) {
            int tag = b.get() & 255;
            int len = descLen(b);
            if (tag == 3) {
               b.position(b.position() + 2);
               int flags = b.get() & 255;
               if ((flags & 128) != 0) {
                  b.position(b.position() + 2);
               }

               if ((flags & 64) != 0) {
                  int n = b.get() & 255;
                  b.position(b.position() + n);
               }

               if ((flags & 32) != 0) {
                  b.position(b.position() + 2);
               }
            } else if (tag == 4) {
               t.objectType = b.get() & 255;
               b.position(b.position() + 12);
            } else {
               if (tag == 5) {
                  byte[] cfg = new byte[Math.min(len, b.remaining())];
                  b.get(cfg);
                  t.audioConfig = cfg;
                  return;
               }

               b.position(Math.min(b.limit(), b.position() + len));
            }
         }
      } catch (RuntimeException ignored) {
      }
   }

   private void parseMoof(ByteBuffer moof, long moofPos) throws IOException {
      children(moof, (type, body) -> {
         if (type.equals("traf")) {
            this.parseTraf(body, moofPos);
         }
      });
   }

   private void parseTraf(ByteBuffer traf, long moofPos) throws IOException {
      Mp4.Track[] tr = new Mp4.Track[]{null};
      long[] baseOffset = new long[]{moofPos};
      long[] baseTime = new long[]{-1L};
      int[] defDur = new int[]{0};
      int[] defSize = new int[]{0};
      int[] defFlags = new int[]{0};
      long[] cursor = new long[]{-1L};
      children(traf, (type, body) -> {
         switch (type) {
            case "tfhd":
               int vf = body.getInt();
               int flags = vf & 16777215;
               int id = body.getInt();

               for (Mp4.Track t : this.tracks) {
                  if (t.id == id) {
                     tr[0] = t;
                  }
               }

               if (tr[0] == null) {
                  return;
               }

               defDur[0] = tr[0].defDuration;
               defSize[0] = tr[0].defSize;
               defFlags[0] = tr[0].defFlags;
               if ((flags & 1) != 0) {
                  baseOffset[0] = body.getLong();
               }

               if ((flags & 2) != 0) {
                  body.getInt();
               }

               if ((flags & 8) != 0) {
                  defDur[0] = body.getInt();
               }

               if ((flags & 16) != 0) {
                  defSize[0] = body.getInt();
               }

               if ((flags & 32) != 0) {
                  defFlags[0] = body.getInt();
               }
               break;
            case "tfdt": {
               int ver = body.get() & 255;
               body.position(body.position() + 3);
               baseTime[0] = ver == 1 ? body.getLong() : body.getInt() & 4294967295L;
               break;
            }
            case "trun": {
               Mp4.Track tx = tr[0];
               if (tx == null) {
                  return;
               }

               int trunVf = body.getInt();
               int ver = trunVf >>> 24;
               int trunFlags = trunVf & 16777215;
               int n = body.getInt();
               long dataOff = baseOffset[0];
               if ((trunFlags & 1) != 0) {
                  dataOff += body.getInt();
               } else if (cursor[0] >= 0L) {
                  dataOff = cursor[0];
               }

               int firstFlags = defFlags[0];
               boolean hasFirst = (trunFlags & 4) != 0;
               if (hasFirst) {
                  firstFlags = body.getInt();
               }

               long time;
               if (baseTime[0] >= 0L) {
                  time = baseTime[0];
                  baseTime[0] = -1L;
               } else if (tx.count > 0) {
                  time = tx.dts[tx.count - 1] + (tx.count > 1 ? tx.dts[tx.count - 1] - tx.dts[tx.count - 2] : defDur[0]);
               } else {
                  time = 0L;
               }

               tx.grow(tx.count + n);

               for (int i = 0; i < n; i++) {
                  int dur = (trunFlags & 256) != 0 ? body.getInt() : defDur[0];
                  int sz = (trunFlags & 512) != 0 ? body.getInt() : defSize[0];
                  int fl = (trunFlags & 1024) != 0 ? body.getInt() : (i == 0 && hasFirst ? firstFlags : defFlags[0]);
                  int co = (trunFlags & 2048) != 0 ? body.getInt() : 0;
                  int k = tx.count++;
                  tx.offset[k] = dataOff;
                  tx.size[k] = sz;
                  tx.dts[k] = time;
                  tx.cts[k] = co;
                  tx.sync[k] = (fl & 65536) == 0;
                  dataOff += sz;
                  time += dur & 4294967295L;
               }

               cursor[0] = dataOff;
            }
         }
      });
   }

   private void pick() {
      for (Mp4.Track t : this.tracks) {
         if (t.handler.equals("vide") && this.video == null && this.unsupportedVideo == null) {
            if ((t.codec.equals("avc1") || t.codec.equals("avc3")) && t.avcC != null && !t.sps.isEmpty()) {
               this.video = t;
            } else {
               this.unsupportedVideo = t.codec;
            }
         } else if (t.handler.equals("soun") && this.audio == null && this.unsupportedAudio == null) {
            if (t.codec.equals("mp4a") && t.objectType == 64 && t.audioConfig != null) {
               this.audio = t;
            } else {
               this.unsupportedAudio = t.codec + (t.objectType != 0 ? "/" + Integer.toHexString(t.objectType) : "");
            }
         }
      }

      if (this.video != null && this.video.count == 0) {
         this.video = null;
      }

      if (this.audio != null && this.audio.count == 0) {
         this.audio = null;
      }
   }

   public static final class Track {
      public int id;
      public String handler = "";
      public String codec = "";
      public int timescale = 1000;
      public long durationUnits;
      public int width;
      public int height;
      public byte[] avcC;
      public int nalLengthSize = 4;
      public List<byte[]> sps = new ArrayList<>();
      public List<byte[]> pps = new ArrayList<>();
      public byte[] audioConfig;
      public int objectType;
      public int channels;
      public int sampleRate;
      int count;
      long[] offset = new long[0];
      int[] size = new int[0];
      long[] dts = new long[0];
      int[] cts = new int[0];
      boolean[] sync = new boolean[0];
      long editShift;
      int defDuration;
      int defSize;
      int defFlags;

      public int sampleCount() {
         return this.count;
      }

      public int size(int i) {
         return this.size[i];
      }

      public boolean isSync(int i) {
         return this.sync[i];
      }

      public long dtsUs(int i) {
         return (this.dts[i] - this.editShift) * 1000000L / this.timescale;
      }

      public long ptsUs(int i) {
         return (this.dts[i] + this.cts[i] - this.editShift) * 1000000L / this.timescale;
      }

      public long durationUs() {
         if (this.count > 0) {
            long end = this.dts[this.count - 1] - this.dts[0];
            long last = this.count > 1 ? this.dts[this.count - 1] - this.dts[this.count - 2] : 0L;
            long byTable = (end + last) * 1000000L / this.timescale;
            if (byTable > 0L) {
               return byTable;
            }
         }

         return this.durationUnits * 1000000L / Math.max(1, this.timescale);
      }

      void grow(int n) {
         if (n > this.offset.length) {
            int cap = Math.max(n, this.offset.length * 2 + 64);
            this.offset = Arrays.copyOf(this.offset, cap);
            this.size = Arrays.copyOf(this.size, cap);
            this.dts = Arrays.copyOf(this.dts, cap);
            this.cts = Arrays.copyOf(this.cts, cap);
            this.sync = Arrays.copyOf(this.sync, cap);
         }
      }
   }

   private interface Visitor {
      void visit(String var1, ByteBuffer var2) throws IOException;
   }
}
