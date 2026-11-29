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
      DETECTORS.computeIfAbsent(level, k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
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
            if (Math.abs(p.getX() - at.getX()) <= range
               && Math.abs(p.getY() - at.getY()) <= range
               && Math.abs(p.getZ() - at.getZ()) <= range
               && level.hasChunkAt(p)) {
               BlockState st = level.getBlockState(p);
               if (st.getBlock() instanceof CrossingDetectorBlock && (Boolean)st.getValue(CrossingDetectorBlock.POWERED)) {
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
               Math.abs(p.getX() - at.getX()), Math.max(Math.abs(p.getY() - at.getY()), Math.abs(p.getZ() - at.getZ()))
            );
            if (best < 0 || d < best) {
               best = d;
               BlockState st = level.hasChunkAt(p) ? level.getBlockState(p) : null;
               powered[0] = st != null && st.getBlock() instanceof CrossingDetectorBlock && (Boolean)st.getValue(CrossingDetectorBlock.POWERED);
            }
         }
      }

      return best;
   }
}
