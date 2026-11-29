package com.example.beautifuldecor.entity;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

public final class SpeedChunks {
   public static final TicketType<ChunkPos> TYPE = TicketType.m_9465_("beautifuldecor_fast", Comparator.comparingLong(ChunkPos::m_45588_), 40);
   public static final double MIN_SPEED = 1.2;
   private static final int INTERVAL = 5;
   private static final int MAX_CHUNKS = 96;

   private SpeedChunks() {
   }

   public static void tick(SpeedChunks.Tracker t, Entity e) {
      if (e.m_9236_() instanceof ServerLevel sl && e.f_19797_ % 5 == 0) {
         if (t.init && e.m_20160_()) {
            double vx = (e.m_20185_() - t.lastX) / 5.0;
            double vz = (e.m_20189_() - t.lastZ) / 5.0;
            t.lastX = e.m_20185_();
            t.lastZ = e.m_20189_();
            double speed = Math.hypot(vx, vz);
            if (speed >= 1.2 && speed < 40.0) {
               keepAhead(sl, e.m_20185_(), e.m_20189_(), vx / speed, vz / speed, speed);
            }
         } else {
            t.lastX = e.m_20185_();
            t.lastZ = e.m_20189_();
            t.init = e.m_20160_();
         }
      }
   }

   public static void keepAhead(ServerLevel level, double x, double z, double ux, double uz, double speed) {
      double reach = Mth.m_14008_(speed * 20.0 * 5.0, 80.0, 384.0);
      double px = -uz;
      double pz = ux;
      Set<Long> keys = new LinkedHashSet<>();

      for (double d = 16.0; d <= reach && keys.size() < 96; d += 16.0) {
         double cx = x + ux * d;
         double cz = z + uz * d;
         keys.add(ChunkPos.m_45589_(Mth.m_14107_(cx) >> 4, Mth.m_14107_(cz) >> 4));
         if (d <= 192.0) {
            keys.add(ChunkPos.m_45589_(Mth.m_14107_(cx + px * 16.0) >> 4, Mth.m_14107_(cz + pz * 16.0) >> 4));
            keys.add(ChunkPos.m_45589_(Mth.m_14107_(cx - px * 16.0) >> 4, Mth.m_14107_(cz - pz * 16.0) >> 4));
         }
      }

      for (long key : keys) {
         ChunkPos pos = new ChunkPos(key);
         level.m_7726_().m_8387_(TYPE, pos, 0, pos);
      }
   }

   public static final class Tracker {
      private double lastX;
      private double lastZ;
      private boolean init;
   }
}
