package com.example.beautifuldecor.client;

import com.example.beautifuldecor.ad.AudioFalloff;
import com.example.beautifuldecor.block.HsComputers;
import com.example.beautifuldecor.browser.audio.AudioPipe;
import com.example.beautifuldecor.browser.audio.PcmSource;
import com.example.beautifuldecor.client.audio.OggSource;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.openal.AL10;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public final class HsAudioPlayer {
   public static final int IDLE = 0;
   public static final int LOADING = 1;
   public static final int PLAYING = 2;
   public static final int PAUSED = 3;
   public static final int ERROR = 4;
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final HsAudioPlayer INSTANCE = new HsAudioPlayer();
   private static final int BUFFERS = 8;
   private static final int PREBUFFER_FILE = 6;
   private static final int PREBUFFER_LIVE = 16;
   private static final double FULL_VOLUME_BLOCKS = 12.0;
   private static final double STOP_BLOCKS = 40.0;
   private volatile int state = 0;
   private volatile String title = "";
   private volatile String message = "";
   private volatile float volume = 0.8F;
   private volatile float distanceGain = 1.0F;
   private final SoundPhysics.External physics = new SoundPhysics.External();
   private volatile boolean muteWhenFar;
   private volatile boolean curved;
   private volatile double fullBlocks = 12.0;
   private volatile double maxBlocks = 40.0;
   private volatile boolean paused;
   private volatile boolean live;
   private volatile long elapsedMs;
   private volatile long loaded;
   private volatile long total = -1L;
   private volatile long token;
   private volatile BlockPos anchor;
   private volatile ResourceKey<Level> dimension;
   private volatile Supplier<Vec3> follow;
   private volatile BooleanSupplier followAlive;
   private volatile boolean icyTitles;
   private volatile String nowPlaying = "";
   private volatile String stationName = "";
   private int alErrors;

   private HsAudioPlayer() {
   }

   public static HsAudioPlayer get() {
      return INSTANCE;
   }

   public static HsAudioPlayer create() {
      return new HsAudioPlayer();
   }

   public int state() {
      return this.state;
   }

   public String title() {
      return this.title;
   }

   public String message() {
      return this.message;
   }

   public float volume() {
      return this.volume;
   }

   public void setVolume(float v) {
      this.volume = Math.max(0.0F, Math.min(1.0F, v));
   }

   public long elapsedMs() {
      return this.elapsedMs;
   }

   public String nowPlaying() {
      return this.nowPlaying;
   }

   public String stationName() {
      return this.stationName;
   }

   public boolean live() {
      return this.live;
   }

   public float loadProgress() {
      long t = this.total;
      return t > 0L ? Math.min(1.0F, (float)this.loaded / (float)t) : -1.0F;
   }

   public void play(String url, Path file, String name, BlockPos computer, ResourceKey<Level> dim) {
      long my;
      synchronized (this) {
         my = ++this.token;
         this.state = 1;
         this.title = name == null ? "" : name;
         this.message = "";
         this.paused = false;
         this.live = false;
         this.elapsedMs = 0L;
         this.loaded = 0L;
         this.total = -1L;
         this.anchor = computer;
         this.dimension = dim;
         this.distanceGain = 1.0F;
         this.alErrors = 0;
         this.follow = null;
         this.followAlive = null;
         this.icyTitles = false;
         this.nowPlaying = "";
         this.stationName = "";
      }

      Thread t = new Thread(() -> this.run(my, url, file), "HS Audio");
      t.setDaemon(true);
      t.start();
   }

   public void playFollowing(String url, String name, Supplier<Vec3> where, BooleanSupplier alive, ResourceKey<Level> dim) {
      long my;
      synchronized (this) {
         my = ++this.token;
         this.state = 1;
         this.title = name == null ? "" : name;
         this.message = "";
         this.paused = false;
         this.live = false;
         this.elapsedMs = 0L;
         this.loaded = 0L;
         this.total = -1L;
         this.anchor = null;
         this.follow = where;
         this.followAlive = alive;
         this.dimension = dim;
         this.distanceGain = 1.0F;
         this.alErrors = 0;
         this.icyTitles = true;
         this.nowPlaying = "";
         this.stationName = "";
      }

      Thread t = new Thread(() -> this.run(my, url, null), "HS Radio");
      t.setDaemon(true);
      t.start();
   }

   public synchronized void stop() {
      this.token++;
      this.state = 0;
      this.message = "";
      this.paused = false;
   }

   public synchronized void togglePause() {
      if (this.state == 2) {
         this.paused = true;
         this.state = 3;
      } else if (this.state == 3) {
         this.paused = false;
         this.state = 2;
      }
   }

   public void tick(Minecraft minecraft) {
      try {
         this.tickInner(minecraft);
      } catch (Throwable var5) {
         LOGGER.error("[BeautifulDecor] audio: error en el tick; se detiene el sonido", var5);

         try {
            this.stop();
         } catch (Throwable var4) {
         }
      }
   }

   private void tickInner(Minecraft minecraft) {
      int s = this.state;
      if (s != 0 && s != 4) {
         Supplier<Vec3> where = this.follow;
         if (where == null) {
            BlockPos pos = this.anchor;
            if (minecraft.f_91073_ != null && minecraft.f_91074_ != null && pos != null && minecraft.f_91073_.m_46472_() == this.dimension) {
               double d = minecraft.f_91074_.m_20182_().m_82554_(Vec3.m_82512_(pos));
               if (d > this.maxBlocks) {
                  if (this.muteWhenFar) {
                     this.distanceGain = 0.0F;
                  } else {
                     this.stop();
                  }
               } else if (minecraft.f_91073_.m_46749_(pos) && !HsComputers.isOn(minecraft.f_91073_.m_8055_(pos))) {
                  this.stop();
               } else {
                  this.distanceGain = this.distanceGainAt(d);
                  Vec3 c = Vec3.m_82512_(pos);
                  this.physics.update(minecraft, c.f_82479_, c.f_82480_, c.f_82481_);
               }
            } else {
               this.stop();
            }
         } else {
            BooleanSupplier alive = this.followAlive;
            Vec3 at = minecraft.f_91073_ != null && minecraft.f_91074_ != null && minecraft.f_91073_.m_46472_() == this.dimension ? where.get() : null;
            if (at != null && (alive == null || alive.getAsBoolean())) {
               double d = minecraft.f_91074_.m_20182_().m_82554_(at);
               if (d > this.maxBlocks) {
                  this.stop();
               } else {
                  this.distanceGain = this.distanceGainAt(d);
                  this.physics.update(minecraft, at.f_82479_, at.f_82480_, at.f_82481_);
               }
            } else {
               this.stop();
            }
         }
      }
   }

   public void setMuteWhenFar(boolean mute) {
      this.muteWhenFar = mute;
   }

   public void setRange(double full, double max) {
      this.fullBlocks = full;
      this.maxBlocks = Math.max(max, full + 1.0);
      this.curved = true;
   }

   private float distanceGainAt(double d) {
      if (this.curved) {
         return AudioFalloff.gain(d, this.fullBlocks, this.maxBlocks);
      } else {
         return d <= 12.0 ? 1.0F : (float)Math.max(0.0, 1.0 - (d - 12.0) / 28.0);
      }
   }

   private float gain() {
      float g = this.volume * this.distanceGain;

      try {
         Options options = Minecraft.m_91087_().f_91066_;
         g *= options.m_92147_(SoundSource.MASTER) * options.m_92147_(SoundSource.RECORDS);
      } catch (RuntimeException var3) {
      }

      return Math.max(0.0F, Math.min(1.0F, g));
   }

   private boolean current(long my) {
      return this.token == my;
   }

   private AudioPipe.Env env(final long my) {
      return new AudioPipe.Env() {
         @Override
         public boolean active() {
            return HsAudioPlayer.this.current(my);
         }

         @Override
         public PcmSource ogg(byte[] data) throws IOException {
            return new OggSource(data);
         }

         @Override
         public String text(String key) {
            return Component.m_237115_("gui.beautifuldecor.browser.audio." + key).getString();
         }

         @Override
         public void title(String t) {
            if (HsAudioPlayer.this.current(my)) {
               HsAudioPlayer.this.nowPlaying = t == null ? "" : t;
            }
         }

         @Override
         public void station(String name) {
            if (HsAudioPlayer.this.current(my)) {
               HsAudioPlayer.this.stationName = name == null ? "" : name;
            }
         }

         @Override
         public void progress(long done, long all) {
            if (HsAudioPlayer.this.current(my)) {
               HsAudioPlayer.this.loaded = done;
               HsAudioPlayer.this.total = all;
            }
         }
      };
   }

   private void run(long my, String url, Path file) {
      AudioPipe pipe = new AudioPipe(this.env(my), 1500L, this.icyTitles);
      Thread decoder = new Thread(() -> pipe.run(url, file), "HS Audio decoder");
      decoder.setDaemon(true);
      decoder.start();
      int source = 0;
      int[] buffers = new int[8];
      int made = 0;
      ByteBuffer direct = null;

      try {
         while (this.current(my) && !pipe.ready && pipe.error == null) {
            sleep(25L);
         }

         if (this.current(my)) {
            if (!pipe.ready) {
               throw asIo(pipe.error);
            }

            int channels = pipe.channels;
            int rate = pipe.rate;
            boolean isLive = pipe.live;
            LOGGER.info("[BeautifulDecor] audio: «{}» {} canal(es), {} Hz{}", new Object[]{this.title, channels, rate, isLive ? ", en vivo" : ""});
            int format = channels == 1 ? 4353 : 4355;
            int frameBytes = 2 * channels;
            source = AL10.alGenSources();
            if (source == 0) {
               throw new IOException(Component.m_237115_("gui.beautifuldecor.browser.audio.no_channel").getString());
            }

            while (made < 8) {
               buffers[made] = AL10.alGenBuffers();
               made++;
            }

            AL10.alSourcei(source, 514, 1);
            AL10.alSource3f(source, 4100, 0.0F, 0.0F, 0.0F);
            AL10.alSourcei(source, 4103, 0);
            AL10.alSourcef(source, 4106, this.gain());
            direct = MemoryUtil.memAlloc(32768);
            this.alCheck("al preparar la fuente");
            int[] sizes = new int[8];
            ArrayDeque<Integer> free = new ArrayDeque<>();

            for (int i = 0; i < 8; i++) {
               free.add(i);
            }

            int threshold = isLive ? 16 : 6;
            boolean buffering = true;
            boolean started = false;
            boolean pausedAl = false;
            long playedFrames = 0L;
            int underruns = 0;
            this.live = isLive;

            while (this.current(my)) {
               if (this.paused) {
                  if (!pausedAl && started) {
                     AL10.alSourcePause(source);
                     pausedAl = true;
                  }

                  sleep(50L);
               } else {
                  if (pausedAl) {
                     AL10.alSourcePlay(source);
                     pausedAl = false;
                  }

                  AL10.alSourcef(source, 4106, this.gain());
                  this.physics.apply(source);
                  if (this.physics.valid) {
                     AL10.alSource3f(source, 4100, this.physics.panX, this.physics.panY, this.physics.panZ);
                  }

                  int processed = AL10.alGetSourcei(source, 4118);

                  while (processed-- > 0) {
                     int buf = AL10.alSourceUnqueueBuffers(source);

                     for (int i = 0; i < 8; i++) {
                        if (buffers[i] == buf) {
                           playedFrames += sizes[i] / frameBytes;
                           sizes[i] = 0;
                           free.add(i);
                           break;
                        }
                     }
                  }

                  int queued = AL10.alGetSourcei(source, 4117);
                  boolean drained = pipe.queue.isEmpty();
                  if (queued == 0 && started && drained && !pipe.eof && pipe.error == null && !buffering) {
                     buffering = true;
                     this.setPlayingState(my, 1);
                  }

                  if (buffering && (pipe.queue.size() >= threshold || pipe.eof || pipe.error != null)) {
                     buffering = false;
                  }

                  if (!buffering) {
                     while (!free.isEmpty()) {
                        byte[] data = pipe.queue.poll();
                        if (data == null) {
                           break;
                        }

                        int ix = free.poll();
                        direct.clear();
                        direct.put(data, 0, data.length);
                        direct.flip();
                        AL10.alBufferData(buffers[ix], format, direct, rate);
                        sizes[ix] = data.length;
                        AL10.alSourceQueueBuffers(source, buffers[ix]);
                        this.alCheck("al encolar sonido");
                     }

                     queued = AL10.alGetSourcei(source, 4117);
                     if (queued == 0 && drained && pipe.queue.isEmpty()) {
                        if (pipe.eof) {
                           return;
                        }

                        if (pipe.error != null) {
                           throw asIo(pipe.error);
                        }
                     }

                     if (queued > 0 && AL10.alGetSourcei(source, 4112) != 4114) {
                        AL10.alSourcePlay(source);
                        this.alCheck("al empezar a sonar");
                        if (!started) {
                           LOGGER.info("[BeautifulDecor] audio: empezó a sonar");
                        } else if (++underruns <= 5) {
                           LOGGER.info("[BeautifulDecor] audio: se quedó sin datos y se reanudó ({} veces)", underruns);
                        }

                        started = true;
                     }

                     if (queued > 0) {
                        this.setPlayingState(my, 2);
                     }
                  }

                  if (started) {
                     this.elapsedMs = (long)(((float)playedFrames + AL10.alGetSourcef(source, 4132) * rate) * 1000.0 / rate);
                  }

                  sleep(25L);
               }
            }

            return;
         }
      } catch (Throwable var42) {
         if (this.current(my)) {
            LOGGER.error("[BeautifulDecor] audio: error en el hilo del sonido", var42);
            this.message = friendly(var42);
            this.state = 4;
         }

         return;
      } finally {
         LOGGER.info("[BeautifulDecor] audio: terminó o se detuvo (llegó a {} s)", this.elapsedMs / 1000L);
         pipe.abort();
         this.physics.release();
         cleanup(source, buffers, made);
         if (direct != null) {
            MemoryUtil.memFree(direct);
         }

         synchronized (this) {
            if (this.current(my) && this.state != 4) {
               this.state = 0;
            }
         }
      }
   }

   private void alCheck(String when) {
      try {
         int err = AL10.alGetError();
         if (err != 0 && this.alErrors++ < 8) {
            LOGGER.warn("[BeautifulDecor] audio: OpenAL dio el error 0x{} {}", Integer.toHexString(err), when);
         }
      } catch (Throwable var3) {
      }
   }

   private synchronized void setPlayingState(long my, int wanted) {
      if (this.current(my) && !this.paused && (this.state == 1 || this.state == 2)) {
         this.state = wanted;
      }
   }

   private static IOException asIo(Throwable t) {
      return t instanceof IOException io ? io : new IOException(t == null ? "?" : t.toString(), t);
   }

   private static void cleanup(int source, int[] buffers, int made) {
      try {
         if (source != 0) {
            AL10.alSourceStop(source);
            int queued = AL10.alGetSourcei(source, 4117);

            for (int i = 0; i < queued; i++) {
               AL10.alSourceUnqueueBuffers(source);
            }

            AL10.alDeleteSources(source);
         }

         for (int i = 0; i < made; i++) {
            AL10.alDeleteBuffers(buffers[i]);
         }
      } catch (Throwable var5) {
      }
   }

   private static void sleep(long ms) {
      try {
         Thread.sleep(ms);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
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

      return Component.m_237110_("gui.beautifuldecor.browser.audio.error", new Object[]{reason}).getString();
   }
}
