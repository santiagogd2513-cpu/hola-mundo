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
      if (this.level != null && !this.level.isClientSide) {
         CrossingNet.add(this.level, this.worldPosition);
      }
   }

   public void setRemoved() {
      if (this.level != null && !this.level.isClientSide) {
         CrossingNet.remove(this.level, this.worldPosition);
      }

      super.setRemoved();
   }

   public static void tick(Level level, BlockPos pos, BlockState state, CrossingDetectorBlockEntity be) {
      if (!level.isClientSide && ++be.clock % 5 == 0) {
         AABB box = new AABB(pos).inflate(110.0, 12.0, 110.0);
         boolean seen = false;
         Map<Integer, Vec3> now = new HashMap<>();
         int cars = 0;
         int moving = 0;

         for (TrainCarEntity car : level.getEntitiesOfClass(TrainCarEntity.class, box)) {
            cars++;
            Vec3 p = car.position();
            Vec3 before = be.last.get(car.getId());
            now.put(car.getId(), p);
            double travelled = before == null ? 0.0 : p.distanceTo(before) / 5.0;
            double v = Math.max(car.movingSpeed(), travelled);
            if (v > 0.01) {
               moving++;
               double reach = Math.min(105.0, Math.max(18.0, v * 20.0 * 4.5));
               double dx = car.getX() - (pos.getX() + 0.5);
               double dz = car.getZ() - (pos.getZ() + 0.5);
               if (dx * dx + dz * dz <= reach * reach && Math.abs(car.getY() - pos.getY()) <= 12.0) {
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
         if (on != (Boolean)state.getValue(CrossingDetectorBlock.POWERED)) {
            level.setBlock(pos, (BlockState)state.setValue(CrossingDetectorBlock.POWERED, on), 3);
            level.updateNeighborsAt(pos, state.getBlock());
            level.updateNeighborsAt(pos.below(), state.getBlock());
         }
      }
   }

   public int seenCars() {
      return this.seenCars;
   }

   public int movingCars() {
      return this.movingCars;
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("Hold", this.hold);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.hold = tag.getInt("Hold");
   }
}
