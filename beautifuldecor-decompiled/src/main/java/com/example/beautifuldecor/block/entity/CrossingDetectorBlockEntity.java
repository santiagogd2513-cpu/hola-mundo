package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.CrossingDetectorBlock;
import com.example.beautifuldecor.block.CrossingNet;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CrossingDetectorBlockEntity extends BlockEntity {
   public static final double RANGE = 18.0;
   private static final double SCAN = 110.0;
   private static final double LEAD_SECONDS = 4.5;
   private static final int HOLD_CHECKS = 12;
   private int hold;
   private final Map<Integer, Vec3> last = new HashMap<>();
   private int seenCars;
   private int movingCars;
   private int clock;

   public CrossingDetectorBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.CROSSING_DETECTOR.get(), pos, state);
   }

   public void onLoad() {
      super.onLoad();
      if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
         CrossingNet.add(this.f_58857_, this.f_58858_);
      }
   }

   public void m_7651_() {
      if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
         CrossingNet.remove(this.f_58857_, this.f_58858_);
      }

      super.m_7651_();
   }

   public static void tick(Level level, BlockPos pos, BlockState state, CrossingDetectorBlockEntity be) {
      if (!level.f_46443_ && ++be.clock % 5 == 0) {
         AABB box = new AABB(pos).m_82377_(110.0, 12.0, 110.0);
         boolean seen = false;
         Map<Integer, Vec3> now = new HashMap<>();
         int cars = 0;
         int moving = 0;

         for (TrainCarEntity car : level.m_45976_(TrainCarEntity.class, box)) {
            cars++;
            Vec3 p = car.m_20182_();
            Vec3 before = be.last.get(car.m_19879_());
            now.put(car.m_19879_(), p);
            double travelled = before == null ? 0.0 : p.m_82554_(before) / 5.0;
            double v = Math.max(car.movingSpeed(), travelled);
            if (v > 0.01) {
               moving++;
               double reach = Math.min(105.0, Math.max(18.0, v * 20.0 * 4.5));
               double dx = car.m_20185_() - (pos.m_123341_() + 0.5);
               double dz = car.m_20189_() - (pos.m_123343_() + 0.5);
               if (dx * dx + dz * dz <= reach * reach && Math.abs(car.m_20186_() - pos.m_123342_()) <= 12.0) {
                  seen = true;
               }
            }
         }

         be.last.clear();
         be.last.putAll(now);
         be.seenCars = cars;
         be.movingCars = moving;
         if (seen) {
            be.hold = 12;
         } else if (be.hold > 0) {
            be.hold--;
         }

         boolean on = be.hold > 0;
         if (on != (Boolean)state.m_61143_(CrossingDetectorBlock.POWERED)) {
            level.m_7731_(pos, (BlockState)state.m_61124_(CrossingDetectorBlock.POWERED, on), 3);
            level.m_46672_(pos, state.m_60734_());
            level.m_46672_(pos.m_7495_(), state.m_60734_());
         }
      }
   }

   public int seenCars() {
      return this.seenCars;
   }

   public int movingCars() {
      return this.movingCars;
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("Hold", this.hold);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.hold = tag.m_128451_("Hold");
   }
}
