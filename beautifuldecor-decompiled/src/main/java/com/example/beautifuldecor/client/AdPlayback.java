package com.example.beautifuldecor.client;

import com.example.beautifuldecor.ad.AdBrands;
import com.example.beautifuldecor.ad.AudioFalloff;
import com.example.beautifuldecor.block.entity.AdScreenBlockEntity;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class AdPlayback {
   private static final int MAX_ACTIVE = 4;
   public static final double VIDEO_RANGE = 256.0;
   private static final int COOLDOWN_TICKS = 100;
   private static final int ADS_PER_NEWS = 3;
   private static final int NEWS_TICKS = 400;
   private static final int ADS_PER_LOTTERY = 5;
   private static final int LOTTERY_TICKS = 300;
   private static final int RETRY_TICKS = 160;
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final List<AdScreenBlockEntity> SCREENS = new CopyOnWriteArrayList<>();
   private static final Map<AdScreenBlockEntity, AdPlayback.Session> SESSIONS = new IdentityHashMap<>();
   private static final Set<String> EXTRACTED = new HashSet<>();
   private static int cooldown;
   private static long ticks;

   private AdPlayback() {
   }

   public static void register(AdScreenBlockEntity screen) {
      if (!SCREENS.contains(screen)) {
         SCREENS.add(screen);
      }
   }

   public static void unregister(AdScreenBlockEntity screen) {
      SCREENS.remove(screen);
   }

   public static AdPlayback.Session sessionOf(AdScreenBlockEntity screen) {
      return SESSIONS.get(screen);
   }

   public static void reset() {
      for (AdPlayback.Session s : SESSIONS.values()) {
         release(s);
      }

      SESSIONS.clear();
      SCREENS.clear();
      cooldown = 0;
      NewsClient.reset();
      LotteryClient.reset();
   }

   public static int startIndexOf(AdScreenBlockEntity screen) {
      BlockPos p = screen.m_58899_();
      return AdBrands.startIndex(p.m_123341_(), p.m_123342_(), p.m_123343_());
   }

   public static void tick(Minecraft mc) {
      ticks++;
      if (cooldown > 0) {
         cooldown--;
      } else {
         try {
            tickInner(mc);
         } catch (Throwable var4) {
            LOGGER.error("[BeautifulDecor] pantallas de anuncios: error en la gestión; se sueltan todas", var4);

            try {
               reset();
            } catch (Throwable var3) {
               SESSIONS.clear();
            }

            cooldown = 100;
         }
      }
   }

   private static void tickInner(Minecraft mc) {
      if (mc.f_91073_ != null && mc.f_91074_ != null) {
         SCREENS.removeIf(sx -> sx.m_58901_() || sx.m_58904_() != mc.f_91073_);
         if (!SCREENS.isEmpty() || !SESSIONS.isEmpty()) {
            Vec3 me = mc.f_91074_.m_20182_();
            List<AdPlayback.Candidate> want = new ArrayList<>();

            for (AdScreenBlockEntity screen : SCREENS) {
               if (screen.isOn()) {
                  double d = me.m_82554_(screen.center());
                  double limit = SESSIONS.containsKey(screen) ? 272.0 : 256.0;
                  if (d <= limit) {
                     want.add(new AdPlayback.Candidate(screen, d));
                  }
               }
            }

            want.sort(Comparator.comparingDouble(AdPlayback.Candidate::distance));
            List<AdScreenBlockEntity> keep = new ArrayList<>();

            for (int i = 0; i < want.size() && i < 4; i++) {
               keep.add(want.get(i).screen());
            }

            Iterator<Entry<AdScreenBlockEntity, AdPlayback.Session>> it = SESSIONS.entrySet().iterator();

            while (it.hasNext()) {
               Entry<AdScreenBlockEntity, AdPlayback.Session> e = it.next();
               if (!keep.contains(e.getKey())) {
                  release(e.getValue());
                  it.remove();
               }
            }

            for (AdScreenBlockEntity screenx : keep) {
               AdPlayback.Session s = SESSIONS.get(screenx);
               if (s == null) {
                  HsVideoPlayer vp = HsVideoPlayer.create();
                  vp.audio().setRange(AudioFalloff.adFull(screenx.sizeBlocks()), AudioFalloff.adMax(screenx.sizeBlocks()));
                  vp.audio().setMuteWhenFar(true);
                  s = new AdPlayback.Session(vp, startIndexOf(screenx));
                  SESSIONS.put(screenx, s);
                  playCurrent(mc, screenx, s);
               }
            }

            for (Entry<AdScreenBlockEntity, AdPlayback.Session> e : new ArrayList<>(SESSIONS.entrySet())) {
               advance(mc, e.getKey(), e.getValue());
            }
         }
      } else {
         if (!SESSIONS.isEmpty() || !SCREENS.isEmpty()) {
            reset();
         }
      }
   }

   private static void advance(Minecraft mc, AdScreenBlockEntity screen, AdPlayback.Session s) {
      try {
         if (s.news) {
            if (ticks - s.newsStartTick >= (s.lottery ? 300 : 400)) {
               s.news = false;
               s.lottery = false;
               s.index = AdBrands.next(s.index);
               playCurrent(mc, screen, s);
            }

            return;
         }

         s.video.audio().tick(mc);
         s.video.update();
         int st = s.video.state();
         if (s.failedAt >= 0L) {
            if (ticks - s.failedAt >= 160L) {
               s.index = AdBrands.next(s.index);
               playCurrent(mc, screen, s);
            }
         } else if (st == 3) {
            s.adsPlayed++;
            if (s.adsPlayed % 3 == 0 || s.seenNewsVersion != NewsClient.version()) {
               s.seenNewsVersion = NewsClient.version();
               s.news = true;
               s.newsStartTick = ticks;
               s.newsStartMs = System.currentTimeMillis();
               return;
            }

            if (s.adsPlayed % 5 == 0) {
               s.news = true;
               s.lottery = true;
               s.newsStartTick = ticks;
               s.newsStartMs = System.currentTimeMillis();
               return;
            }

            s.index = AdBrands.next(s.index);
            playCurrent(mc, screen, s);
         } else if (st == 4) {
            LOGGER.warn("[BeautifulDecor] anuncio '{}' falló: {}", AdBrands.brand(s.index), s.video.message());
            s.failedAt = ticks;
         }
      } catch (Throwable var4) {
         LOGGER.error("[BeautifulDecor] pantalla de anuncios en {}: falló el video", screen.m_58899_(), var4);
         s.failedAt = ticks;
      }
   }

   private static void playCurrent(Minecraft mc, AdScreenBlockEntity screen, AdPlayback.Session s) {
      s.failedAt = -1L;

      try {
         String brand = AdBrands.brand(s.index);
         Path file = extract(mc, brand);
         BlockPos anchor = BlockPos.m_274446_(screen.center());
         ResourceKey<Level> dim = mc.f_91073_.m_46472_();
         s.video.play(null, file, brand + ".mp4", anchor, dim);
      } catch (Throwable var7) {
         LOGGER.error("[BeautifulDecor] pantalla de anuncios en {}: no se pudo empezar el anuncio", screen.m_58899_(), var7);
         s.failedAt = ticks;
      }
   }

   private static void release(AdPlayback.Session s) {
      if (s != null) {
         try {
            s.video.stop();
            s.video.update();
         } catch (Throwable var2) {
            LOGGER.error("[BeautifulDecor] pantallas de anuncios: error al soltar el reproductor", var2);
         }
      }
   }

   private static Path extract(Minecraft mc, String brand) throws IOException {
      Path dir = mc.f_91069_.toPath().resolve("beautifuldecor-ads");
      Path file = dir.resolve(brand + ".mp4");
      if (EXTRACTED.contains(brand) && Files.isRegularFile(file)) {
         return file;
      } else {
         Files.createDirectories(dir);
         ResourceLocation rl = new ResourceLocation("beautifuldecor", AdBrands.videoPath(brand));

         byte[] data;
         try (InputStream in = mc.m_91098_().m_215595_(rl)) {
            data = in.readAllBytes();
         }

         if (!Files.isRegularFile(file) || Files.size(file) != data.length) {
            Path tmp = dir.resolve(brand + ".mp4.tmp");
            Files.write(tmp, data);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
         }

         EXTRACTED.add(brand);
         return file;
      }
   }

   private record Candidate(AdScreenBlockEntity screen, double distance) {
   }

   public static final class Session {
      public final HsVideoPlayer video;
      public int index;
      long failedAt = -1L;
      public boolean news;
      public boolean lottery;
      public long newsStartMs;
      long newsStartTick;
      int adsPlayed;
      int seenNewsVersion;

      Session(HsVideoPlayer video, int index) {
         this.video = video;
         this.index = index;
         this.seenNewsVersion = NewsClient.version();
      }
   }
}
