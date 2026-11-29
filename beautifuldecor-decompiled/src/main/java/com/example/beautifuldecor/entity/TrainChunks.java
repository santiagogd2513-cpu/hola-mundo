package com.example.beautifuldecor.entity;

import java.util.Comparator;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

public final class TrainChunks {
   public static final TicketType<ChunkPos> TYPE = TicketType.m_9465_("beautifuldecor_train", Comparator.comparingLong(ChunkPos::m_45588_), 40);

   private TrainChunks() {
   }

   public static void keep(ServerLevel level, Set<Long> near, Set<Long> far) {
      for (long key : far) {
         ChunkPos pos = new ChunkPos(key);
         level.m_7726_().m_8387_(TYPE, pos, 0, pos);
      }

      for (long key : near) {
         ChunkPos pos = new ChunkPos(key);
         level.m_7726_().m_8387_(TYPE, pos, 2, pos);
      }
   }
}
