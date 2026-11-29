package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.CrossingBarrierBlock;
import com.example.beautifuldecor.block.TollMechanismBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class TollMechanismBlockEntity extends BlockEntity {
   private int clock;
   private int arm = 3;
   private long openUntilTick = -1L;

   public TollMechanismBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.TOLL_MECHANISM.get(), pos, state);
   }

   public void triggerOpen(int ticks) {
      long now = this.f_58857_ != null ? this.f_58857_.m_46467_() : 0L;
      this.openUntilTick = now + Math.max(1, ticks);
      this.m_6596_();
   }

   public void resetClosed() {
      this.arm = 3;
      this.openUntilTick = -1L;
      this.m_6596_();
   }

   public static void tick(Level level, BlockPos pos, BlockState state, TollMechanismBlockEntity be) {
      if (!level.f_46443_ && ++be.clock % 2 == 0) {
         Direction f = (Direction)state.m_61143_(TollMechanismBlock.FACING);
         if (!TollMechanismBlock.hasArm(level, pos, f)) {
            Direction real = TollMechanismBlock.findArm(level, pos);
            if (real == null) {
               be.arm = 3;
               return;
            }

            level.m_7731_(pos, (BlockState)state.m_61124_(TollMechanismBlock.FACING, real), 3);
            f = real;
         }

         if (be.clock % 40 == 0) {
            TollMechanismBlock.ensureTower(level, pos, f, be.arm);
         }

         boolean held = be.openUntilTick >= 0L && level.m_46467_() < be.openUntilTick;
         int target = be.arm;
         if (held) {
            if (be.arm > 0 && be.clock % 4 == 0) {
               target = be.arm - 1;
            }
         } else {
            be.openUntilTick = -1L;
            if (be.arm < 3 && be.clock % 4 == 0) {
               target = be.arm + 1;
            }
         }

         if (target != be.arm) {
            be.arm = target;

            for (int i = 1; i <= 3; i++) {
               BlockPos p = pos.m_5484_(f, i);
               BlockState b = level.m_8055_(p);
               if (b.m_60713_((Block)ModBlocks.CROSSING_BARRIER.get())
                  && b.m_61143_(CrossingBarrierBlock.FACING) == f
                  && (Integer)b.m_61143_(CrossingBarrierBlock.ARM) != be.arm) {
                  level.m_7731_(p, (BlockState)b.m_61124_(CrossingBarrierBlock.ARM, be.arm), 3);
               }
            }

            for (int lv = 1; lv <= 2; lv++) {
               BlockPos p = pos.m_5484_(f, 1).m_6630_(lv);
               BlockState b = level.m_8055_(p);
               if (b.m_60713_((Block)ModBlocks.CROSSING_BARRIER.get())
                  && b.m_61143_(CrossingBarrierBlock.FACING) == f
                  && (Integer)b.m_61143_(CrossingBarrierBlock.ARM) != be.arm) {
                  level.m_7731_(p, (BlockState)b.m_61124_(CrossingBarrierBlock.ARM, be.arm), 3);
               }
            }

            level.m_5594_(null, pos, SoundEvents.f_12312_, SoundSource.BLOCKS, 0.25F, 1.6F);
         }
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("Arm", this.arm);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.arm = tag.m_128441_("Arm") ? tag.m_128451_("Arm") : 3;
   }
}
