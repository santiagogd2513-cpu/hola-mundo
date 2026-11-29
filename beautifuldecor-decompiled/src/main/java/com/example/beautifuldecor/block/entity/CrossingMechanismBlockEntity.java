package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.CrossingBarrierBlock;
import com.example.beautifuldecor.block.CrossingMechanismBlock;
import com.example.beautifuldecor.block.CrossingNet;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModBlocks;
import com.example.beautifuldecor.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class CrossingMechanismBlockEntity extends BlockEntity {
   private static final int WARN_TICKS = 20;
   private int warn;
   private int clock;
   private int arm;

   public CrossingMechanismBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.CROSSING_MECHANISM.get(), pos, state);
   }

   public static void tick(Level level, BlockPos pos, BlockState state, CrossingMechanismBlockEntity be) {
      if (!level.f_46443_ && ++be.clock % 2 == 0) {
         Direction f = (Direction)state.m_61143_(CrossingMechanismBlock.FACING);
         if (!CrossingMechanismBlock.hasArm(level, pos, f)) {
            Direction real = CrossingMechanismBlock.findArm(level, pos);
            if (real == null) {
               be.warn = 0;
               be.arm = 0;
               return;
            }

            level.m_7731_(pos, (BlockState)state.m_61124_(CrossingMechanismBlock.FACING, real), 3);
            f = real;
         }

         if (be.clock % 40 == 0) {
            CrossingMechanismBlock.ensureTower(level, pos, f, be.arm);
         }

         boolean active = CrossingNet.active(level, pos, 14);
         int target = be.arm;
         if (active) {
            if (be.warn < 1000) {
               be.warn += 2;
            }

            if (be.warn >= 20 && be.warn % 4 == 0 && be.arm < 3) {
               target = be.arm + 1;
            }
         } else {
            be.warn = 0;
            if (be.arm > 0 && be.clock % 4 == 0) {
               target = be.arm - 1;
            }
         }

         if (target != be.arm) {
            be.arm = target;
            CrossingMechanismBlock.setArm(level, pos, target);
         } else {
            BlockState first = level.m_8055_(pos.m_5484_(f, 1));
            if ((Integer)first.m_61143_(CrossingBarrierBlock.ARM) != be.arm) {
               CrossingMechanismBlock.setArm(level, pos, be.arm);
            }
         }

         if (be.arm >= 1) {
            be.breakIfTrain(level, pos, f);
         }
      }
   }

   public int armPosition() {
      return this.arm;
   }

   public void resetArm() {
      this.arm = 0;
      this.warn = 0;
   }

   private void breakIfTrain(Level level, BlockPos pos, Direction f) {
      BlockPos a = pos.m_5484_(f, 1);
      BlockPos b = pos.m_5484_(f, 3);
      AABB box = new AABB(a).m_82367_(new AABB(b)).m_165897_(0.2, 0.0, 0.2);

      for (TrainCarEntity car : level.m_45976_(TrainCarEntity.class, box)) {
         if (car.isMovingNow()) {
            for (int i = 1; i <= 3; i++) {
               BlockPos p = pos.m_5484_(f, i);
               BlockState s = level.m_8055_(p);
               if (s.m_60713_((Block)ModBlocks.CROSSING_BARRIER.get())) {
                  level.m_46961_(p, false);
               }
            }

            Block.m_49840_(level, a, new ItemStack((ItemLike)ModItems.CROSSING_BARRIER.get()));
            level.m_5594_(null, pos, SoundEvents.f_11668_, SoundSource.BLOCKS, 0.8F, 0.7F);
            this.arm = 0;
            return;
         }
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("Arm", this.arm);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.arm = tag.m_128451_("Arm");
   }
}
