package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.entity.TelevisionBlockEntity;
import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class TvPlayback {
   private static final double START_BLOCKS = 32.0;
   private static final double STOP_BLOCKS = 40.0;
   private static final int MAX_ACTIVE = 2;
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int COOLDOWN_TICKS = 100;
   private static final List<TelevisionBlockEntity> TVS = new CopyOnWriteArrayList<>();
   private static final Map<TelevisionBlockEntity, TvPlayback.Session> SESSIONS = new IdentityHashMap<>();
   private static int cooldown;

   private TvPlayback() {
   }

   public static void register(TelevisionBlockEntity tv) {
      if (!TVS.contains(tv)) {
         TVS.add(tv);
      }
   }

   public static void unregister(TelevisionBlockEntity tv) {
      TVS.remove(tv);
   }

   public static TvPlayback.Session sessionOf(TelevisionBlockEntity tv) {
      return SESSIONS.get(tv);
   }

   public static void reset() {
      for (TvPlayback.Session s : SESSIONS.values()) {
         release(s);
      }

      SESSIONS.clear();
      TVS.clear();
      cooldown = 0;
   }

   public static void tick(Minecraft mc) {
      if (cooldown > 0) {
         cooldown--;
      } else {
         try {
            tickInner(mc);
         } catch (Throwable var4) {
            LOGGER.error("[BeautifulDecor] televisores: error en la gestión de los videos; se sueltan todos", var4);
            cooldown = 100;

            try {
               reset();
               cooldown = 100;
            } catch (Throwable var3) {
               SESSIONS.clear();
            }
         }
      }
   }

   private static void tickInner(Minecraft mc) {
      if (mc.f_91073_ != null && mc.f_91074_ != null) {
         TVS.removeIf(tv -> tv.m_58901_() || tv.m_58904_() != mc.f_91073_);
         if (!TVS.isEmpty() || !SESSIONS.isEmpty()) {
            Vec3 me = mc.f_91074_.m_20182_();
            List<TvPlayback.Candidate> want = new ArrayList<>();

            for (TelevisionBlockEntity tv : TVS) {
               if (tv.isPlaying() && !tv.getVideoPath().trim().isEmpty()) {
                  double d = me.m_82554_(Vec3.m_82512_(tv.m_58899_()));
                  double limit = SESSIONS.containsKey(tv) ? 40.0 : 32.0;
                  if (d <= limit) {
                     want.add(new TvPlayback.Candidate(tv, d));
                  }
               }
            }

            want.sort(Comparator.comparingDouble(TvPlayback.Candidate::distance));
            List<TelevisionBlockEntity> keep = new ArrayList<>();

            for (int i = 0; i < want.size() && i < 2; i++) {
               keep.add(want.get(i).tv());
            }

            Iterator<Entry<TelevisionBlockEntity, TvPlayback.Session>> it = SESSIONS.entrySet().iterator();

            while (it.hasNext()) {
               Entry<TelevisionBlockEntity, TvPlayback.Session> e = it.next();
               if (!keep.contains(e.getKey())) {
                  release(e.getValue());
                  it.remove();
               }
            }

            for (TelevisionBlockEntity tvx : keep) {
               TvPlayback.Session s = SESSIONS.get(tvx);
               if (s != null && (s.token != tvx.getStartCount() || !s.path.equals(tvx.getVideoPath().trim()))) {
                  release(s);
                  SESSIONS.remove(tvx);
                  s = null;
               }

               if (s == null) {
                  SESSIONS.put(tvx, startSafely(mc, tvx));
               }
            }

            for (Entry<TelevisionBlockEntity, TvPlayback.Session> e : new ArrayList<>(SESSIONS.entrySet())) {
               TvPlayback.Session sx = e.getValue();
               if (sx.video != null) {
                  try {
                     sx.video.audio().tick(mc);
                     sx.video.update();
                  } catch (Throwable var9) {
                     fail(e.getKey(), var9);
                  }
               }
            }
         }
      } else {
         if (!SESSIONS.isEmpty() || !TVS.isEmpty()) {
            reset();
         }
      }
   }

   static void fail(TelevisionBlockEntity tv, Throwable t) {
      try {
         TvPlayback.Session old = SESSIONS.get(tv);
         if (old == null) {
            return;
         }

         if (old.video == null) {
            if (!old.crashed) {
               LOGGER.error("[BeautifulDecor] televisor: no se pudo dibujar el mensaje de error; la pantalla queda en blanco", t);
               SESSIONS.put(tv, new TvPlayback.Session(null, old.error, old.token, old.path, true));
            }

            return;
         }

         LOGGER.error("[BeautifulDecor] televisor en {}: falló el video; se suelta el reproductor", tv.m_58899_(), t);
         release(old);
         String reason = t.getMessage() != null && !t.getMessage().isBlank() ? t.getMessage() : t.getClass().getSimpleName();
         SESSIONS.put(
            tv,
            new TvPlayback.Session(null, Component.m_237110_("gui.beautifuldecor.browser.video.error", new Object[]{reason}).getString(), old.token, old.path)
         );
      } catch (Throwable var4) {
      }
   }

   private static TvPlayback.Session startSafely(Minecraft mc, TelevisionBlockEntity tv) {
      try {
         return start(mc, tv);
      } catch (Throwable var4) {
         LOGGER.error("[BeautifulDecor] televisor en {}: no se pudo empezar el video", tv.m_58899_(), var4);
         String reason = var4.getMessage() != null && !var4.getMessage().isBlank() ? var4.getMessage() : var4.getClass().getSimpleName();
         return new TvPlayback.Session(
            null, Component.m_237110_("gui.beautifuldecor.browser.video.error", new Object[]{reason}).getString(), tv.getStartCount(), tv.getVideoPath().trim()
         );
      }
   }

   private static TvPlayback.Session start(Minecraft mc, TelevisionBlockEntity tv) {
      String path = tv.getVideoPath().trim();
      int token = tv.getStartCount();
      BlockPos pos = tv.m_58899_();
      ResourceKey<Level> dim = mc.f_91073_.m_46472_();
      HsVideoPlayer video = HsVideoPlayer.create();
      video.audio().setRange(6.0, 32.0);
      if (isWeb(path)) {
         video.play(path, null, nameOf(path), pos, dim);
         return new TvPlayback.Session(video, null, token, path);
      } else {
         Path file = localFile(path);
         if (file != null) {
            video.play(null, file, String.valueOf(file.getFileName()), pos, dim);
            return new TvPlayback.Session(video, null, token, path);
         } else {
            return new TvPlayback.Session(null, Component.m_237115_("gui.beautifuldecor.tv.not_found").getString(), token, path);
         }
      }
   }

   private static void release(TvPlayback.Session s) {
      if (s != null && s.video != null) {
         try {
            s.video.stop();
            s.video.update();
         } catch (Throwable var2) {
            LOGGER.error("[BeautifulDecor] televisor: error al soltar el reproductor", var2);
         }
      }
   }

   private static boolean isWeb(String path) {
      return path.regionMatches(true, 0, "http://", 0, 7) || path.regionMatches(true, 0, "https://", 0, 8);
   }

   private static Path localFile(String text) {
      String p = text;
      if (text.regionMatches(true, 0, "file://", 0, 7)) {
         p = text.substring(7);
         if (p.matches("/[A-Za-z]:.*")) {
            p = p.substring(1);
         }
      }

      try {
         Path path = Paths.get(p);
         return Files.isRegularFile(path) ? path : null;
      } catch (SecurityException | InvalidPathException var3) {
         return null;
      }
   }

   private static String nameOf(String url) {
      String u = url;
      int cut = url.indexOf(63);
      if (cut >= 0) {
         u = url.substring(0, cut);
      }

      cut = u.indexOf(35);
      if (cut >= 0) {
         u = u.substring(0, cut);
      }

      int slash = u.lastIndexOf(47);
      String name = slash >= 0 ? u.substring(slash + 1) : u;
      return name.isEmpty() ? "TV" : name;
   }

   private record Candidate(TelevisionBlockEntity tv, double distance) {
   }

   public static final class Session {
      public final HsVideoPlayer video;
      public final String error;
      final int token;
      final String path;
      final boolean crashed;

      Session(HsVideoPlayer video, String error, int token, String path) {
         this(video, error, token, path, false);
      }

      Session(HsVideoPlayer video, String error, int token, String path, boolean crashed) {
         this.video = video;
         this.error = error;
         this.token = token;
         this.path = path;
         this.crashed = crashed;
      }
   }
}
