package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.VehicleLightBlock;
import com.example.beautifuldecor.init.ModBlocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class VehicleLights {
   private static final Map<Entity, List<BlockPos>> OWN = new WeakHashMap<>();
   private static final Map<Level, Set<Long>> ACTIVE = new WeakHashMap<>();

   private VehicleLights() {
   }

   public static boolean isActive(Level level, BlockPos pos) {
      Set<Long> set = ACTIVE.get(level);
      return set != null && set.contains(pos.m_121878_());
   }

   public static void update(Entity e, boolean on, boolean aircraft) {
      Level level = e.m_9236_();
      if (!level.f_46443_) {
         if (!on) {
            clear(e);
         } else if (e.f_19797_ % 3 == 0) {
            float yaw = e.m_146908_() * 0.017453292F;
            double fx = -Mth.m_14031_(yaw);
            double fz = Mth.m_14089_(yaw);
            List<BlockPos> want = new ArrayList<>();
            List<Integer> levels = new ArrayList<>();
            if (aircraft) {
               add(want, levels, BlockPos.m_274561_(e.m_20185_(), e.m_20186_() + 1.0, e.m_20189_()), 15);
               add(want, levels, BlockPos.m_274561_(e.m_20185_() + fx * 10.0, e.m_20186_() + 1.0, e.m_20189_() + fz * 10.0), 15);
               add(want, levels, BlockPos.m_274561_(e.m_20185_() + fx * 22.0, e.m_20186_() + 1.0, e.m_20189_() + fz * 22.0), 15);
               BlockPos ground = groundBelow(level, e.m_20183_(), 48);
               if (ground != null) {
                  add(want, levels, ground.m_7494_(), 15);
               }
            } else {
               double[][] cone = new double[][]{{3.5, 15.0}, {8.0, 13.0}, {13.0, 11.0}};

               for (double[] c : cone) {
                  add(want, levels, BlockPos.m_274561_(e.m_20185_() + fx * c[0], e.m_20186_() + 1.0, e.m_20189_() + fz * c[0]), (int)c[1]);
               }
            }

            List<BlockPos> placed = new ArrayList<>();
            Set<Long> active = ACTIVE.computeIfAbsent(level, k -> new HashSet<>());

            for (int i = 0; i < want.size(); i++) {
               BlockPos p = place(level, want.get(i), levels.get(i));
               if (p == null) {
                  p = place(level, want.get(i).m_7494_(), levels.get(i));
               }

               if (p != null) {
                  placed.add(p);
                  active.add(p.m_121878_());
               }
            }

            List<BlockPos> old = OWN.put(e, placed);
            if (old != null) {
               for (BlockPos px : old) {
                  if (!placed.contains(px)) {
                     release(level, px);
                  }
               }
            }
         }
      }
   }

   public static void updateAhead(Entity e, boolean on, double lead) {
      Level level = e.m_9236_();
      if (!level.f_46443_) {
         if (!on) {
            if (OWN.containsKey(e)) {
               clear(e);
            }
         } else if (e.f_19797_ % 3 == 0) {
            float yaw = e.m_146908_() * 0.017453292F;
            double fx = -Mth.m_14031_(yaw);
            double fz = Mth.m_14089_(yaw);
            List<BlockPos> want = new ArrayList<>();
            List<Integer> levels = new ArrayList<>();
            double[][] cone = new double[][]{{1.5, 15.0}, {7.0, 14.0}, {14.0, 12.0}, {22.0, 10.0}};

            for (double[] c : cone) {
               add(want, levels, BlockPos.m_274561_(e.m_20185_() + fx * (lead + c[0]), e.m_20186_() + 1.0, e.m_20189_() + fz * (lead + c[0])), (int)c[1]);
            }

            List<BlockPos> placed = new ArrayList<>();
            Set<Long> active = ACTIVE.computeIfAbsent(level, k -> new HashSet<>());

            for (int i = 0; i < want.size(); i++) {
               BlockPos p = place(level, want.get(i), levels.get(i));
               if (p == null) {
                  p = place(level, want.get(i).m_7494_(), levels.get(i));
               }

               if (p != null) {
                  placed.add(p);
                  active.add(p.m_121878_());
               }
            }

            List<BlockPos> old = OWN.put(e, placed);
            if (old != null) {
               for (BlockPos px : old) {
                  if (!placed.contains(px)) {
                     release(level, px);
                  }
               }
            }
         }
      }
   }

   public static void clear(Entity e) {
      List<BlockPos> old = OWN.remove(e);
      if (old != null) {
         Level level = e.m_9236_();

         for (BlockPos p : old) {
            release(level, p);
         }
      }
   }

   private static void add(List<BlockPos> want, List<Integer> levels, BlockPos pos, int level) {
      want.add(pos);
      levels.add(level);
   }

   private static BlockPos place(Level level, BlockPos pos, int lvl) {
      if (!level.m_46739_(pos)) {
         return null;
      } else {
         BlockState state = level.m_8055_(pos);
         BlockState light = (BlockState)((Block)ModBlocks.VEHICLE_LIGHT.get()).m_49966_().m_61124_(VehicleLightBlock.LEVEL, lvl);
         if (state.m_60713_((Block)ModBlocks.VEHICLE_LIGHT.get())) {
            if ((Integer)state.m_61143_(VehicleLightBlock.LEVEL) != lvl) {
               level.m_7731_(pos, light, 2);
            }

            return pos;
         } else if (state.m_60795_()) {
            level.m_7731_(pos, light, 2);
            return pos;
         } else {
            return null;
         }
      }
   }

   private static void release(Level level, BlockPos pos) {
      Set<Long> active = ACTIVE.get(level);
      if (active != null) {
         active.remove(pos.m_121878_());
      }

      if (level.m_8055_(pos).m_60713_((Block)ModBlocks.VEHICLE_LIGHT.get())) {
         level.m_7731_(pos, Blocks.f_50016_.m_49966_(), 2);
      }
   }

   private static BlockPos groundBelow(Level level, BlockPos from, int max) {
      MutableBlockPos p = from.m_122032_();

      for (int i = 0; i < max; i++) {
         p.m_122184_(0, -1, 0);
         if (!level.m_46739_(p)) {
            return null;
         }

         BlockState s = level.m_8055_(p);
         if (!s.m_60795_() && !s.m_60713_((Block)ModBlocks.VEHICLE_LIGHT.get())) {
            return p.m_7949_();
         }
      }

      return null;
   }
}
