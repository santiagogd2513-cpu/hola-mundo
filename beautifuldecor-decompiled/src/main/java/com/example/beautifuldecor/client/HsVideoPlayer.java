package com.example.beautifuldecor.client;

import com.example.beautifuldecor.browser.Downloads;
import com.example.beautifuldecor.browser.Http;
import com.example.beautifuldecor.browser.Url;
import com.example.beautifuldecor.browser.video.Mp4;
import com.example.beautifuldecor.browser.video.Mp4AacSource;
import com.example.beautifuldecor.browser.video.Mp4Video;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

public final class HsVideoPlayer {
   public static final int IDLE = 0;
   public static final int LOADING = 1;
   public static final int PLAYING = 2;
   public static final int ENDED = 3;
   public static final int ERROR = 4;
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final HsVideoPlayer INSTANCE = new HsVideoPlayer(HsAudioPlayer.get());
   private static final long MAX_BYTES = 805306368L;
   private static final long LATE_US = 100000L;
   static final int FULL_RES_PIXELS = 600000;
   private static final boolean FULL_RES = Boolean.getBoolean("beautifuldecor.video.fullres");
   private static final long MIN_UPLOAD_GAP_US = 28000L;
   private static final long STATS_EVERY_US = 5000000L;
   private static final int MAX_PASSES = 16;
   private static final int MAX_STALLS = 3;
   private static final Pattern CONTENT_RANGE = Pattern.compile("bytes\\s+(\\d+)-(\\d+)/(\\d+|\\*)");
   private static final AtomicInteger IDS = new AtomicInteger();
   private static final String TEMP_PREFIX = "stream-";
   private static final String TEMP_SUFFIX = ".mp4.part";
   private static final Set<Path> IN_USE = ConcurrentHashMap.newKeySet();
   private final HsAudioPlayer audio;
   private volatile int state = 0;
   private volatile String title = "";
   private volatile String message = "";
   private volatile String notice = "";
   private volatile long loaded;
   private volatile long total = -1L;
   private volatile int width;
   private volatile int height;
   private volatile int shrink = 1;
   private volatile long token;
   private volatile boolean decodeDone;
   private volatile long decoded;
   private volatile long skippedLate;
   private volatile long uploaded;
   private long lastUploadUs;
   private long lastStatsUs;
   private boolean firstFrameLogged;
   private final ArrayBlockingQueue<HsVideoPlayer.Item> queue = new ArrayBlockingQueue<>(4);
   private final ConcurrentLinkedQueue<int[]> spares = new ConcurrentLinkedQueue<>();
   private final ConcurrentLinkedQueue<int[]> smalls = new ConcurrentLinkedQueue<>();
   private volatile boolean audioStarted;
   private volatile boolean audioRan;
   private volatile long baseUs;
   private volatile long baseWallUs;
   private DynamicTexture texture;
   private ResourceLocation textureId;
   private int texW;
   private int texH;
   private boolean shown;
   private volatile boolean releasePending;
   private volatile Path tempFile;

   private HsVideoPlayer(HsAudioPlayer audio) {
      this.audio = audio;
   }

   public static HsVideoPlayer get() {
      return INSTANCE;
   }

   public static HsVideoPlayer create() {
      return new HsVideoPlayer(HsAudioPlayer.create());
   }

   public HsAudioPlayer audio() {
      return this.audio;
   }

   public int state() {
      return this.state;
   }

   public boolean active() {
      return this.state != 0;
   }

   public String title() {
      return this.title;
   }

   public String message() {
      return this.message;
   }

   public String notice() {
      return this.notice;
   }

   public float loadProgress() {
      long t = this.total;
      return t > 0L ? Math.min(1.0F, (float)this.loaded / (float)t) : -1.0F;
   }

   public boolean hasFrame() {
      return this.shown && this.textureId != null;
   }

   public ResourceLocation textureId() {
      return this.textureId;
   }

   public int videoWidth() {
      return this.texW;
   }

   public int videoHeight() {
      return this.texH;
   }

   public void play(String url, Path file, String name, BlockPos computer, ResourceKey<Level> dim) {
      this.stop();
      this.audio.stop();
      long my;
      synchronized (this) {
         my = ++this.token;
         this.state = 1;
         this.title = name == null ? "" : name;
         this.message = "";
         this.notice = "";
         this.loaded = 0L;
         this.total = -1L;
         this.width = 0;
         this.height = 0;
         this.shrink = 1;
         this.decodeDone = false;
         this.audioStarted = false;
         this.audioRan = false;
         this.baseUs = 0L;
         this.baseWallUs = 0L;
         this.decoded = 0L;
         this.skippedLate = 0L;
         this.uploaded = 0L;
         this.queue.clear();
      }

      this.lastUploadUs = 0L;
      this.lastStatsUs = 0L;
      this.firstFrameLogged = false;
      LOGGER.info("[BeautifulDecor] video: empieza «{}» ({})", name == null ? "" : name, url != null ? "desde internet" : "archivo local");
      Thread t = new Thread(() -> this.run(my, url, file, computer, dim), "HS Video");
      t.setDaemon(true);
      t.setPriority(4);
      t.start();
   }

   public void stop() {
      boolean was;
      synchronized (this) {
         was = this.state != 0;
         this.token++;
         this.state = 0;
         this.message = "";
         this.notice = "";
         this.queue.clear();
         this.decodeDone = false;
      }

      if (was) {
         LOGGER.info("[BeautifulDecor] video: parado (se subieron {} cuadros)", this.uploaded);
         this.audio.stop();
      }

      this.releasePending = true;
      this.deleteTemp();
   }

   public void togglePause() {
      if (this.state == 2) {
         this.audio.togglePause();
      }
   }

   private boolean current(long my) {
      return this.token == my;
   }

   private long clockUs() {
      if (!this.audioStarted) {
         return 0L;
      } else {
         HsAudioPlayer audio = this.audio;
         int s = audio.state();
         long now = System.nanoTime() / 1000L;
         if (s == 2 || s == 3) {
            this.audioRan = true;
            this.baseUs = audio.elapsedMs() * 1000L;
            this.baseWallUs = now;
            return this.baseUs;
         } else if (s == 1) {
            this.baseWallUs = now;
            return this.baseUs;
         } else {
            if (!this.audioRan) {
               this.audioRan = true;
               this.baseWallUs = now;
            }

            return this.baseUs + (now - this.baseWallUs);
         }
      }
   }

   private void run(long my, String url, Path file, BlockPos computer, ResourceKey<Level> dim) {
      Mp4Video video = null;

      try {
         Path path = file;
         if (file == null) {
            path = this.download(my, url);
         }

         if (!this.current(my)) {
            return;
         }

         try {
            video = Mp4Video.open(path);
         } catch (Mp4Video.Unsupported var34) {
            throw new IOException(describe(var34.getMessage()), var34);
         } catch (Mp4Video.Truncated var35) {
            LOGGER.error(
               "[BeautifulDecor] video: archivo cortado, mide {} bytes y el video llega hasta el {}; no hay ni un cuadro completo", var35.have, var35.need
            );
            throw new IOException(
               Component.m_237110_("gui.beautifuldecor.browser.video.incomplete", new Object[]{mb(var35.have), mb(var35.need)}).getString(), var35
            );
         }

         if (video.isCut()) {
            LOGGER.warn(
               "[BeautifulDecor] video: archivo cortado, mide {} bytes y el video llega hasta el {}; se reproduce solo el principio ({} cuadros, {})",
               new Object[]{video.fileLength(), video.requiredBytes(), video.frameCount(), clock(video.durationUs())}
            );
            this.notice = Component.m_237110_(
                  "gui.beautifuldecor.browser.video.cut", new Object[]{mb(video.fileLength()), mb(video.requiredBytes()), clock(video.durationUs())}
               )
               .getString();
         }

         int vw = video.width();
         int vh = video.height();
         int k = !FULL_RES && (long)vw * vh > 600000L && vw >= 2 && vh >= 2 ? 2 : 1;
         int tw = vw / k;
         int th = vh / k;
         this.shrink = k;
         this.width = tw;
         this.height = th;
         Runtime rt = Runtime.getRuntime();
         LOGGER.info(
            "[BeautifulDecor] video: {}x{}, {} cuadros; textura {}x{}; memoria de Java {} de {} MB",
            new Object[]{vw, vh, video.frameCount(), tw, th, rt.totalMemory() - rt.freeMemory() >> 20, rt.maxMemory() >> 20}
         );
         this.state = 2;
         if (this.current(my)) {
            this.audio.play(null, path, this.title, computer, dim);
            this.audioStarted = true;

            while (this.current(my)) {
               int[] spare = this.spares.poll();
               Mp4Video.Frame f = video.next(this.clockUs() - 100000L, spare);
               if (f == null) {
                  break;
               }

               this.decoded++;
               int[] px = f.abgr;
               if (px == null) {
                  this.skippedLate++;
                  if (spare != null) {
                     this.spares.offer(spare);
                  }
               } else if (k > 1) {
                  int[] small = this.smalls.poll();
                  if (small == null || small.length < tw * th) {
                     small = new int[tw * th];
                  }

                  halve(px, vw, small, tw, th);
                  this.spares.offer(px);
                  px = small;
               }

               boolean put = false;
               HsVideoPlayer.Item item = new HsVideoPlayer.Item(my, f.ptsUs, px);

               while (this.current(my) && !put) {
                  put = this.queue.offer(item, 50L, TimeUnit.MILLISECONDS);
               }
            }

            if (this.current(my)) {
               this.decodeDone = true;
               LOGGER.info("[BeautifulDecor] video: decodificado hasta el final ({} cuadros, {} omitidos por llegar tarde)", this.decoded, this.skippedLate);
            }

            return;
         }
      } catch (InterruptedException var36) {
         Thread.currentThread().interrupt();
         return;
      } catch (Throwable var37) {
         if (this.current(my)) {
            LOGGER.error("[BeautifulDecor] video: error en el hilo del video", var37);
            this.message = friendly(var37);
            this.state = 4;
            this.audio.stop();
         }

         return;
      } finally {
         if (video != null) {
            try {
               video.close();
            } catch (RuntimeException | IOException var33) {
            }
         }
      }
   }

   static void halve(int[] src, int sw, int[] dst, int dw, int dh) {
      for (int y = 0; y < dh; y++) {
         int r0 = 2 * y * sw;
         int r1 = r0 + sw;
         int o = y * dw;

         for (int x = 0; x < dw; x++) {
            int a = src[r0];
            int b = src[r0 + 1];
            int c = src[r1];
            int d = src[r1 + 1];
            r0 += 2;
            r1 += 2;
            int rb = (a & 16711935) + (b & 16711935) + (c & 16711935) + (d & 16711935) + 131074;
            int g = (a & 0xFF00) + (b & 0xFF00) + (c & 0xFF00) + (d & 0xFF00) + 512;
            dst[o + x] = 0xFF000000 | rb >>> 2 & 16711935 | g >>> 2 & 0xFF00;
         }
      }
   }

   private Path download(long my, String url) throws IOException {
      Path dir = Downloads.folder();
      Files.createDirectories(dir);
      purgeOldTemps(dir);
      Path tmp = dir.resolve("stream-" + IDS.incrementAndGet() + ".mp4.part");
      synchronized (this) {
         if (!this.current(my)) {
            throw new IOException("cancelado");
         }

         this.tempFile = tmp;
         IN_USE.add(tmp);
      }

      byte[] buf = new byte[65536];
      byte[] head = new byte[12];
      int headLen = 0;
      long done = 0L;
      long expected = -1L;
      long best = 0L;
      int stalls = 0;
      int passes = 0;
      boolean gaveUpBlind = false;
      boolean noCache = false;
      boolean triedNoCache = false;

      while (true) {
         label322: {
            label229:
            if (passes < 16) {
               boolean resume = done > 0L;
               long startedAt = done;
               IOException cut = null;
               Map<String, String> ask = new HashMap<>();
               ask.put("Range", "bytes=" + done + "-");
               if (noCache) {
                  ask.put("Cache-Control", "no-cache");
                  ask.put("Pragma", "no-cache");
               }

               try (Http.Response r = Http.request("GET", url, null, ask, null)) {
                  if (resume && r.status == 416) {
                     break label229;
                  }

                  if (r.status >= 400) {
                     throw new IOException("HTTP " + r.status);
                  }

                  boolean partial = r.status == 206;
                  if (partial) {
                     long from = rangeStart(r);
                     if (from >= 0L && from != done) {
                        throw new IOException("HTTP 206 con otro trozo (empieza en " + from + " y se pidió desde " + done + ")");
                     }
                  }

                  if (resume && !partial) {
                     if (r.length >= 0L && r.length <= done) {
                        break label229;
                     }

                     done = 0L;
                     startedAt = 0L;
                  }

                  long total = partial ? totalFromRange(r, done) : r.length;
                  if (total > 805306368L) {
                     throw new IOException(Component.m_237110_("gui.beautifuldecor.browser.video.file_too_big", new Object[]{768L}).getString());
                  }

                  if (total > 0L) {
                     expected = total;
                  }

                  this.total = expected;
                  if (passes == 0) {
                     LOGGER.info("[BeautifulDecor] video: direcciones de {}: {}", Url.hostOf(r.url), addresses(Url.hostOf(r.url)));
                     LOGGER.info(
                        "[BeautifulDecor] video: bajando {}; el servidor responde {} con {} bytes ({}); content-range={}, accept-ranges={}, server={}, via={}, content-encoding={}, transfer-encoding={}",
                        new Object[]{
                           r.url,
                           r.status,
                           r.length,
                           r.mime,
                           header(r, "content-range"),
                           header(r, "accept-ranges"),
                           header(r, "server"),
                           header(r, "via"),
                           header(r, "content-encoding"),
                           header(r, "transfer-encoding")
                        }
                     );
                  }

                  if (startedAt == 0L) {
                     headLen = 0;
                  }

                  InputStream in = r.body;

                  try (OutputStream out = resume && partial
                        ? Files.newOutputStream(tmp, StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND)
                        : Files.newOutputStream(tmp)) {
                     while (true) {
                        int n;
                        try {
                           n = in.read(buf);
                        } catch (IOException var35) {
                           if (!this.current(my)) {
                              throw var35;
                           }

                           cut = var35;
                           break;
                        }

                        if (n < 0) {
                           break;
                        }

                        if (!this.current(my)) {
                           throw new IOException("cancelado");
                        }

                        if (headLen < head.length && startedAt == 0L) {
                           int take = Math.min(n, head.length - headLen);
                           System.arraycopy(buf, 0, head, headLen, take);
                           headLen += take;
                           if (headLen >= head.length && !Mp4AacSource.looksLikeMp4(head)) {
                              throw new IOException(Component.m_237115_("gui.beautifuldecor.browser.video.not_mp4").getString());
                           }
                        }

                        out.write(buf, 0, n);
                        done += n;
                        this.loaded = done;
                        if (done > 805306368L) {
                           throw new IOException(Component.m_237110_("gui.beautifuldecor.browser.video.file_too_big", new Object[]{768L}).getString());
                        }
                     }
                  }
               }

               if (done < 16L || !Mp4AacSource.looksLikeMp4(head)) {
                  throw new IOException(Component.m_237115_("gui.beautifuldecor.browser.video.not_mp4").getString());
               }

               long byMp4 = neededBytes(tmp);
               long need = Math.max(expected, byMp4);
               if (expected <= 0L && byMp4 > done) {
                  expected = byMp4;
               }

               boolean unknown = expected <= 0L && byMp4 < 0L;
               if (!triedNoCache && cut == null && expected > 0L && done >= expected && byMp4 > done) {
                  LOGGER.warn(
                     "[BeautifulDecor] video: el servidor entregó {} bytes como si fueran todo, pero el video necesita {}; se pide de nuevo sin cachés",
                     done,
                     byMp4
                  );
                  triedNoCache = true;
                  noCache = true;
                  done = 0L;
                  best = 0L;
                  stalls = 0;
                  expected = -1L;
                  break label322;
               }

               if (need > 0L && done < need || unknown) {
                  if (done > best) {
                     best = done;
                     stalls = 0;
                  } else {
                     stalls++;
                  }

                  if (unknown) {
                     LOGGER.warn("[BeautifulDecor] video: el archivo no se puede leer con {} bytes (intento {}); se pide el resto", done, passes + 1);
                  } else {
                     LOGGER.warn(
                        "[BeautifulDecor] video: la descarga se cortó en {} de {} bytes (intento {}); se pide el resto", new Object[]{done, need, passes + 1}
                     );
                  }

                  if (stalls < (unknown && cut == null ? 1 : 3)) {
                     break label322;
                  }

                  gaveUpBlind = unknown;
               }
            }

            long byMp4x = neededBytes(tmp);
            long needx = Math.max(expected, byMp4x);
            if (byMp4x >= 0L || (expected <= 0L || done >= expected) && !gaveUpBlind) {
               if (needx > 0L && done < needx) {
                  LOGGER.warn(
                     "[BeautifulDecor] video: la descarga quedó incompleta ({} de {} bytes tras {} intentos); se reproduce lo que hay",
                     new Object[]{done, needx, passes + 1}
                  );
                  return tmp;
               }

               LOGGER.info("[BeautifulDecor] video: descarga completa, {} bytes en {} intento(s)", done, passes + 1);
               return tmp;
            }

            LOGGER.error(
               "[BeautifulDecor] video: no se pudo completar la descarga ({} de {} bytes tras {} intentos)",
               new Object[]{done, needx > 0L ? String.valueOf(needx) : "?", passes + 1}
            );
            throw new IOException(
               Component.m_237110_("gui.beautifuldecor.browser.video.incomplete", new Object[]{mb(done), needx > 0L ? mb(needx) : "?"}).getString()
            );
         }

         passes++;
      }
   }

   private static String addresses(String host) {
      try {
         StringBuilder b = new StringBuilder();

         for (InetAddress a : InetAddress.getAllByName(host)) {
            if (b.length() > 0) {
               b.append(", ");
            }

            b.append(a.getHostAddress());
         }

         return b.toString();
      } catch (RuntimeException | IOException var6) {
         return "?(" + var6.getClass().getSimpleName() + ")";
      }
   }

   private static String header(Http.Response r, String name) {
      List<String> v = r.headers.get(name);
      return v != null && !v.isEmpty() ? String.join(",", v) : "-";
   }

   private static long rangeStart(Http.Response r) {
      List<String> values = r.headers.get("content-range");
      if (values != null) {
         for (String v : values) {
            Matcher m = CONTENT_RANGE.matcher(v == null ? "" : v);
            if (m.find()) {
               try {
                  return Long.parseLong(m.group(1));
               } catch (NumberFormatException var6) {
               }
            }
         }
      }

      return -1L;
   }

   private static long totalFromRange(Http.Response r, long have) {
      List<String> values = r.headers.get("content-range");
      if (values != null) {
         for (String v : values) {
            Matcher m = CONTENT_RANGE.matcher(v == null ? "" : v);
            if (m.find() && !m.group(3).equals("*")) {
               try {
                  return Long.parseLong(m.group(3));
               } catch (NumberFormatException var8) {
               }
            }
         }
      }

      return r.length >= 0L ? have + r.length : -1L;
   }

   private static long neededBytes(Path file) {
      try {
         long var2;
         try (Mp4 m = Mp4.open(file)) {
            var2 = m.requiredBytes();
         }

         return var2;
      } catch (RuntimeException | IOException var6) {
         return -1L;
      }
   }

   private static String clock(long us) {
      long s = Math.max(0L, us / 1000000L);
      return String.format(Locale.ROOT, "%d:%02d", s / 60L, s % 60L);
   }

   private static String mb(long bytes) {
      return String.format(Locale.ROOT, "%.1f", bytes / 1048576.0);
   }

   private static void purgeOldTemps(Path dir) {
      try (Stream<Path> s = Files.list(dir)) {
         s.filter(p -> {
            String n = p.getFileName().toString();
            return n.startsWith("stream-") && n.endsWith(".mp4.part");
         }).filter(p -> !IN_USE.contains(p)).forEach(p -> {
            try {
               Files.deleteIfExists(p);
            } catch (RuntimeException | IOException var2) {
            }
         });
      } catch (RuntimeException | IOException var6) {
      }
   }

   private void deleteTemp() {
      Path t = this.tempFile;
      this.tempFile = null;
      if (t != null) {
         IN_USE.remove(t);

         try {
            Files.deleteIfExists(t);
         } catch (RuntimeException | IOException var3) {
            t.toFile().deleteOnExit();
         }
      }
   }

   private static String describe(String reason) {
      if (reason == null || reason.isEmpty()) {
         return Component.m_237115_("gui.beautifuldecor.browser.video.no_video").getString();
      } else {
         return reason.startsWith("size ")
            ? Component.m_237110_("gui.beautifuldecor.browser.video.too_big", new Object[]{reason.substring(5)}).getString()
            : Component.m_237110_("gui.beautifuldecor.browser.video.unsupported", new Object[]{reason}).getString();
      }
   }

   private static String friendly(Throwable e) {
      String reason;
      if (e instanceof UnknownHostException) {
         reason = Component.m_237115_("gui.beautifuldecor.browser.audio.no_server").getString();
      } else if (e instanceof SocketTimeoutException) {
         reason = Component.m_237115_("gui.beautifuldecor.browser.audio.timeout").getString();
      } else if (e instanceof OutOfMemoryError) {
         reason = Component.m_237115_("gui.beautifuldecor.browser.audio.too_big").getString();
      } else {
         String m = e.getMessage();
         reason = m != null && !m.isBlank() ? m : e.getClass().getSimpleName();
      }

      return Component.m_237110_("gui.beautifuldecor.browser.video.error", new Object[]{reason}).getString();
   }

   private static void sleep(long ms) {
      try {
         Thread.sleep(ms);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
      }
   }

   public void update() {
      try {
         this.updateInner();
      } catch (Throwable var4) {
         LOGGER.error("[BeautifulDecor] video: error al actualizar el cuadro", var4);
         this.message = friendly(var4);
         this.state = 4;

         try {
            this.audio.stop();
         } catch (Throwable var3) {
         }
      }
   }

   private void updateInner() {
      if (this.releasePending) {
         this.releaseTexture();
      }

      int s = this.state;
      if (s == 2 || s == 3) {
         long nowUs = System.nanoTime() / 1000L;
         boolean throttled = this.shown && nowUs - this.lastUploadUs < 28000L;
         if (!throttled) {
            long clock = this.clockUs();
            boolean poster = !this.shown;
            long my = this.token;
            HsVideoPlayer.Item best = null;

            HsVideoPlayer.Item it;
            while ((it = this.queue.peek()) != null && (it.token() != my || it.ptsUs() <= clock || poster && best == null)) {
               this.queue.poll();
               if (it.token() == my) {
                  if (best != null && best.px() != null) {
                     this.recycle(best.px());
                  }

                  best = it;
               }
            }

            if (best != null && best.px() != null) {
               try {
                  this.upload(best.px());
                  this.lastUploadUs = nowUs;
               } catch (Throwable var13) {
                  LOGGER.error("[BeautifulDecor] video: no se pudo subir el cuadro a la GPU", var13);
                  this.message = friendly(var13);
                  this.state = 4;
                  this.audio.stop();
               }
            }
         }

         if (s == 2 && this.decodeDone && this.queue.isEmpty()) {
            this.state = 3;
            LOGGER.info("[BeautifulDecor] video: terminó ({} cuadros subidos)", this.uploaded);
         }

         if (this.lastStatsUs == 0L) {
            this.lastStatsUs = nowUs;
         }

         if (this.state == 2 && nowUs - this.lastStatsUs >= 5000000L) {
            this.lastStatsUs = nowUs;
            Runtime rt = Runtime.getRuntime();
            LOGGER.info(
               "[BeautifulDecor] video: {} cuadros decodificados, {} omitidos por tarde, {} subidos; cola {}; sonido {} en {} s; memoria de Java {} de {} MB",
               new Object[]{
                  this.decoded,
                  this.skippedLate,
                  this.uploaded,
                  this.queue.size(),
                  this.audio.state(),
                  this.audio.elapsedMs() / 1000L,
                  rt.totalMemory() - rt.freeMemory() >> 20,
                  rt.maxMemory() >> 20
               }
            );
         }
      }
   }

   private void recycle(int[] px) {
      (this.shrink > 1 ? this.smalls : this.spares).offer(px);
   }

   private void upload(int[] px) {
      int w = this.width;
      int h = this.height;
      if (this.texture == null || this.texW != w || this.texH != h) {
         this.releaseTexture();
         DynamicTexture tex = new DynamicTexture(new NativeImage(Format.RGBA, w, h, false));
         tex.m_117960_(true, false);
         this.textureId = new ResourceLocation("beautifuldecor", "hs_browser/video_" + IDS.incrementAndGet());
         Minecraft.m_91087_().m_91097_().m_118495_(this.textureId, tex);
         this.texture = tex;
         this.texW = w;
         this.texH = h;
      }

      NativeImage img = this.texture.m_117991_();
      if (img != null && px.length >= w * h) {
         int i = 0;

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               img.m_84988_(x, y, px[i++]);
            }
         }

         this.texture.m_117985_();
         this.shown = true;
         this.uploaded++;
         if (!this.firstFrameLogged) {
            this.firstFrameLogged = true;
            LOGGER.info("[BeautifulDecor] video: primer cuadro en pantalla ({}x{})", w, h);
         }
      }

      this.recycle(px);
   }

   private void releaseTexture() {
      this.releasePending = false;
      this.shown = false;
      ResourceLocation id = this.textureId;
      this.texture = null;
      this.textureId = null;
      this.texW = 0;
      this.texH = 0;
      if (id != null) {
         try {
            Minecraft.m_91087_().m_91097_().m_118513_(id);
         } catch (Throwable var3) {
         }
      }
   }

   public boolean draw(GuiGraphics gui, int x, int y, int w, int h) {
      if (this.hasFrame() && this.texW > 0 && this.texH > 0) {
         try {
            float scale = Math.min((float)w / this.texW, (float)h / this.texH);
            int dw = Math.max(1, Math.round(this.texW * scale));
            int dh = Math.max(1, Math.round(this.texH * scale));
            int dx = x + (w - dw) / 2;
            int dy = y + (h - dh) / 2;
            gui.m_280411_(this.textureId, dx, dy, dw, dh, 0.0F, 0.0F, this.texW, this.texH, this.texW, this.texH);
            return true;
         } catch (Throwable var11) {
            LOGGER.error("[BeautifulDecor] video: error al dibujar el cuadro en la pantalla", var11);
            this.message = friendly(var11);
            this.state = 4;
            this.audio.stop();
            return false;
         }
      } else {
         return false;
      }
   }

   private record Item(long token, long ptsUs, int[] px) {
   }
}
