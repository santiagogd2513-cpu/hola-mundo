package com.example.beautifuldecor.browser.audio;

import com.example.beautifuldecor.browser.Http;
import com.example.beautifuldecor.browser.Url;
import com.example.beautifuldecor.browser.video.Mp4AacSource;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class AudioPipe {
   public static final int CHUNK = 32768;
   public static final int QUEUE_CHUNKS = 48;
   public static final int MAX_RECONNECTS = 5;
   public static final long MAX_OGG_BYTES = 100663296L;
   public final ArrayBlockingQueue<byte[]> queue = new ArrayBlockingQueue<>(48);
   public volatile boolean ready;
   public volatile int channels;
   public volatile int rate;
   public volatile boolean live;
   public volatile boolean eof;
   public volatile Throwable error;
   private volatile Closeable connection;
   private final AudioPipe.Env env;
   private final long retryDelayMs;
   private final boolean icyTitles;

   public AudioPipe(AudioPipe.Env env, long retryDelayMs) {
      this(env, retryDelayMs, false);
   }

   public AudioPipe(AudioPipe.Env env, long retryDelayMs, boolean icyTitles) {
      this.env = env;
      this.retryDelayMs = retryDelayMs;
      this.icyTitles = icyTitles;
   }

   public void abort() {
      Closeable c = this.connection;
      if (c != null) {
         try {
            c.close();
         } catch (RuntimeException | IOException var3) {
         }
      }
   }

   public void run(String url, Path file) {
      int reconnects = 0;

      try {
         while (this.env.active()) {
            AudioPipe.Opened opened = null;
            boolean gotData = false;

            try {
               opened = this.open(url, file);
               PcmSource src = opened.source;
               if (!this.ready) {
                  this.live = opened.live;
                  this.channels = src.channels();
                  this.rate = src.sampleRate();
                  this.ready = true;
               } else if (this.channels != src.channels() || this.rate != src.sampleRate()) {
                  throw new IOException(this.env.text("format_changed"));
               }

               int frameBytes = 2 * this.channels;
               byte[] chunk = new byte[32768];

               int n;
               while (this.env.active() && (n = src.read(chunk)) > 0) {
                  n -= n % frameBytes;
                  if (n > 0) {
                     gotData = true;
                     if (!this.put(Arrays.copyOf(chunk, n))) {
                        return;
                     }
                  }
               }
            } catch (IOException var28) {
               if (!this.ready || !this.live || file != null) {
                  throw var28;
               }
            } finally {
               if (opened != null) {
                  try {
                     opened.source.close();
                  } catch (RuntimeException | IOException var26) {
                  }

                  try {
                     opened.connection.close();
                  } catch (RuntimeException | IOException var25) {
                  }
               }

               this.connection = null;
            }

            if (!this.env.active() || !this.live || file != null) {
               break;
            }

            reconnects = gotData ? 1 : reconnects + 1;
            if (reconnects > 5) {
               throw new IOException(this.env.text("lost"));
            }

            try {
               Thread.sleep(this.retryDelayMs);
            } catch (InterruptedException var27) {
               Thread.currentThread().interrupt();
               return;
            }
         }

         this.eof = true;
      } catch (Throwable var30) {
         this.error = var30;
      }
   }

   private boolean put(byte[] data) {
      try {
         while (this.env.active()) {
            if (this.queue.offer(data, 100L, TimeUnit.MILLISECONDS)) {
               return true;
            }
         }
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
      }

      return false;
   }

   private AudioPipe.Opened open(String url, Path file) throws IOException {
      if (file != null) {
         byte[] head = new byte[12];

         int got;
         try (InputStream probe = Files.newInputStream(file)) {
            got = probe.readNBytes(head, 0, head.length);
         }

         if (got >= 8 && Mp4AacSource.looksLikeMp4(head)) {
            return new AudioPipe.Opened(Mp4AacSource.open(file), () -> {}, false);
         } else {
            long size = Files.size(file);
            InputStream in = new BufferedInputStream(Files.newInputStream(file), 65536);

            try {
               return this.build(in, in, size, false);
            } catch (RuntimeException | IOException var10) {
               in.close();
               throw var10;
            }
         }
      } else {
         return this.openUrl(url, 0);
      }
   }

   private AudioPipe.Opened openUrl(String url, int depth) throws IOException {
      Http.Response r = this.icyTitles ? Http.request("GET", url, null, Map.of("Icy-MetaData", "1"), null) : Http.get(url, null);
      this.connection = r;
      if (!this.icyTitles || depth >= 2 || r.status >= 400 || !Url.isPlaylistMime(r.mime) && !Url.isPlaylistName(Url.fileName(r.url, r.disposition, null))) {
         try {
            if (r.status >= 400) {
               throw new IOException("HTTP " + r.status);
            } else {
               InputStream body = r.body;
               if (this.icyTitles) {
                  if (r.icyName != null) {
                     this.env.station(r.icyName);
                  }

                  int metaint = metaint(r.headers);
                  if (metaint > 0) {
                     body = new IcyStream(body, metaint, this.env::title);
                  }
               }

               return this.build(new BufferedInputStream(body, 32768), r, r.length, r.isLiveStream());
            }
         } catch (RuntimeException | IOException var10) {
            r.close();
            throw var10;
         }
      } else {
         String target;
         try {
            byte[] data = Http.readLimited(r.body, 65536, new boolean[1]);
            target = playlistTarget(r.url, Http.decode(data, r.charset, false));
         } finally {
            r.close();
         }

         if (target == null) {
            throw new IOException(this.env.text("format"));
         } else {
            return this.openUrl(target, depth + 1);
         }
      }
   }

   static String playlistTarget(String base, String text) {
      if (text != null && !text.contains("#EXT-X-")) {
         for (String raw : text.split("\\r?\\n")) {
            String line = raw.trim();
            if (!line.isEmpty() && !line.startsWith("#") && !line.startsWith("[")) {
               String lower = line.toLowerCase(Locale.ROOT);
               String candidate = null;
               if (lower.startsWith("file") && lower.contains("=")) {
                  candidate = line.substring(line.indexOf(61) + 1).trim();
               } else if (!lower.contains("=") || lower.startsWith("http")) {
                  candidate = line;
               }

               if (candidate != null && !candidate.isEmpty()) {
                  String abs = Url.resolve(base, candidate);
                  if (abs != null && Url.isWeb(abs)) {
                     return abs;
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   static int metaint(Map<String, List<String>> headers) {
      if (headers == null) {
         return 0;
      } else {
         List<String> values = headers.get("icy-metaint");
         if (values != null && !values.isEmpty() && values.get(0) != null) {
            try {
               int n = Integer.parseInt(values.get(0).trim());
               return n > 0 && n <= 1048576 ? n : 0;
            } catch (NumberFormatException var3) {
               return 0;
            }
         } else {
            return 0;
         }
      }
   }

   private AudioPipe.Opened build(InputStream raw, Closeable connection, long length, boolean live) throws IOException {
      BufferedInputStream in = raw instanceof BufferedInputStream b ? b : new BufferedInputStream(raw, 32768);
      in.mark(16);
      byte[] head = in.readNBytes(12);
      in.reset();
      PcmSource src;
      if (head.length >= 4 && head[0] == 79 && head[1] == 103 && head[2] == 103 && head[3] == 83) {
         if (live) {
            throw new IOException(this.env.text("live_ogg"));
         }

         src = this.env.ogg(this.readAll(in, length));
      } else if (head.length >= 12
         && head[0] == 82
         && head[1] == 73
         && head[2] == 70
         && head[3] == 70
         && head[8] == 87
         && head[9] == 65
         && head[10] == 86
         && head[11] == 69) {
         src = new WavSource(in);
      } else {
         if (Mp4AacSource.looksLikeMp4(head)) {
            throw new IOException(this.env.text("format"));
         }

         if (!Mp3Source.available()) {
            throw new IOException(this.env.text("format"));
         }

         try {
            src = new Mp3Source(in);
         } catch (IOException var10) {
            throw new IOException(this.env.text("format"), var10);
         }
      }

      return new AudioPipe.Opened(src, connection, live);
   }

   private byte[] readAll(InputStream in, long length) throws IOException {
      if (length > 100663296L) {
         throw new IOException(this.env.text("too_big"));
      } else {
         ByteArrayOutputStream out = new ByteArrayOutputStream(length > 0L ? (int)length : 1048576);
         byte[] buf = new byte[32768];
         long loaded = 0L;

         int n;
         while ((n = in.read(buf)) >= 0) {
            if (!this.env.active()) {
               throw new IOException("cancelado");
            }

            out.write(buf, 0, n);
            loaded += n;
            this.env.progress(loaded, length);
            if (out.size() > 100663296L) {
               throw new IOException(this.env.text("too_big"));
            }
         }

         this.env.progress(0L, -1L);
         return out.toByteArray();
      }
   }

   public interface Env {
      boolean active();

      PcmSource ogg(byte[] var1) throws IOException;

      String text(String var1);

      void progress(long var1, long var3);

      default void title(String title) {
      }

      default void station(String name) {
      }
   }

   private static final class Opened {
      final PcmSource source;
      final Closeable connection;
      final boolean live;

      Opened(PcmSource source, Closeable connection, boolean live) {
         this.source = source;
         this.connection = connection;
         this.live = live;
      }
   }
}
