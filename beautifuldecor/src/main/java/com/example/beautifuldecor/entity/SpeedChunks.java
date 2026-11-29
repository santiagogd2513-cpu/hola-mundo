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
   public static final TicketType<ChunkPos> TYPE = TicketType.create("beautifuldecor_fast", Comparator.comparingLong(ChunkPos::toLong), 40);
   public static final double MIN_SPEED = 1.2;
   private static final int INTERVAL = 5;
   private static final int MAX_CHUNKS = 96;

   private SpeedChunks() {
   }

   public static void tick(SpeedChunks.Tracker t, Entity e) {
      if (e.level() instanceof ServerLevel sl && e.tickCount % 5 == 0) {
         if (t.init && e.isVehicle()) {
            double vx = (e.getX() - t.lastX) / 5.0;
            double vz = (e.getZ() - t.lastZ) / 5.0;
            t.lastX = e.getX();
            t.lastZ = e.getZ();
            double speed = Math.hypot(vx, vz);
            if (speed >= 1.2 && speed < 40.0) {
               keepAhead(sl, e.getX(), e.getZ(), vx / speed, vz / speed, speed);
            }
         } else {
            t.lastX = e.getX();
            t.lastZ = e.getZ();
            t.init = e.isVehicle();
         }
      }
   }

   public static void keepAhead(ServerLevel level, double x, double z, double ux, double uz, double speed) {
      double reach = Mth.clamp(speed * 20.0 * 5.0, 80.0, 384.0);
      double px = -uz;
      double pz = ux;
      Set<Long> keys = new LinkedHashSet<>();

      for (double d = 16.0; d <= reach && keys.size() < 96; d += 16.0) {
         double cx = x + ux * d;
         double cz = z + uz * d;
         keys.add(ChunkPos.asLong(Mth.floor(cx) >> 4, Mth.floor(cz) >> 4));
         if (d <= 192.0) {
            keys.add(ChunkPos.asLong(Mth.floor(cx + px * 16.0) >> 4, Mth.floor(cz + pz * 16.0) >> 4));
            keys.add(ChunkPos.asLong(Mth.floor(cx - px * 16.0) >> 4, Mth.floor(cz - pz * 16.0) >> 4));
         }
      }

      for (long key : keys) {
         ChunkPos pos = new ChunkPos(key);
         level.getChunkSource().addRegionTicket(TYPE, pos, 0, pos);
      }
   }

   public static final class Tracker {
      private double lastX;
      private double lastZ;
      private boolean init;
   }
}
