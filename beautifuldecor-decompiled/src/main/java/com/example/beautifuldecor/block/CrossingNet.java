package com.example.beautifuldecor.block;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class CrossingNet {
   public static final int LINK_RANGE = 14;
   private static final Map<Level, Set<BlockPos>> DETECTORS = Collections.synchronizedMap(new WeakHashMap<>());

   private CrossingNet() {
   }

   public static void add(Level level, BlockPos pos) {
      DETECTORS.computeIfAbsent(level, k -> ConcurrentHashMap.newKeySet()).add(pos.m_7949_());
   }

   public static void remove(Level level, BlockPos pos) {
      Set<BlockPos> set = DETECTORS.get(level);
      if (set != null) {
         set.remove(pos);
      }
   }

   public static boolean active(Level level, BlockPos at, int range) {
      Set<BlockPos> set = DETECTORS.get(level);
      if (set != null && !set.isEmpty()) {
         for (BlockPos p : set) {
            if (Math.abs(p.m_123341_() - at.m_123341_()) <= range
               && Math.abs(p.m_123342_() - at.m_123342_()) <= range
               && Math.abs(p.m_123343_() - at.m_123343_()) <= range
               && level.m_46805_(p)) {
               BlockState st = level.m_8055_(p);
               if (st.m_60734_() instanceof CrossingDetectorBlock && (Boolean)st.m_61143_(CrossingDetectorBlock.POWERED)) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static int nearest(Level level, BlockPos at, boolean[] powered) {
      Set<BlockPos> set = DETECTORS.get(level);
      int best = -1;
      if (set != null) {
         for (BlockPos p : set) {
            int d = Math.max(
               Math.abs(p.m_123341_() - at.m_123341_()), Math.max(Math.abs(p.m_123342_() - at.m_123342_()), Math.abs(p.m_123343_() - at.m_123343_()))
            );
            if (best < 0 || d < best) {
               best = d;
               BlockState st = level.m_46805_(p) ? level.m_8055_(p) : null;
               powered[0] = st != null && st.m_60734_() instanceof CrossingDetectorBlock && (Boolean)st.m_61143_(CrossingDetectorBlock.POWERED);
            }
         }
      }

      return best;
   }
}
