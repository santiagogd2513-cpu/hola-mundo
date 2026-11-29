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
      long now = this.level != null ? this.level.getGameTime() : 0L;
      this.openUntilTick = now + Math.max(1, ticks);
      this.setChanged();
   }

   public void resetClosed() {
      this.arm = 3;
      this.openUntilTick = -1L;
      this.setChanged();
   }

   public static void tick(Level level, BlockPos pos, BlockState state, TollMechanismBlockEntity be) {
      if (!level.isClientSide && ++be.clock % 2 == 0) {
         Direction f = (Direction)state.getValue(TollMechanismBlock.FACING);
         if (!TollMechanismBlock.hasArm(level, pos, f)) {
            Direction real = TollMechanismBlock.findArm(level, pos);
            if (real == null) {
               be.arm = 3;
               return;
            }

            level.setBlock(pos, (BlockState)state.setValue(TollMechanismBlock.FACING, real), 3);
            f = real;
         }

         if (be.clock % 40 == 0) {
            TollMechanismBlock.ensureTower(level, pos, f, be.arm);
         }

         boolean held = be.openUntilTick >= 0L && level.getGameTime() < be.openUntilTick;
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
               BlockPos p = pos.relative(f, i);
               BlockState b = level.getBlockState(p);
               if (b.is((Block)ModBlocks.CROSSING_BARRIER.get())
                  && b.getValue(CrossingBarrierBlock.FACING) == f
                  && (Integer)b.getValue(CrossingBarrierBlock.ARM) != be.arm) {
                  level.setBlock(p, (BlockState)b.setValue(CrossingBarrierBlock.ARM, be.arm), 3);
               }
            }

            for (int lv = 1; lv <= 2; lv++) {
               BlockPos p = pos.relative(f, 1).above(lv);
               BlockState b = level.getBlockState(p);
               if (b.is((Block)ModBlocks.CROSSING_BARRIER.get())
                  && b.getValue(CrossingBarrierBlock.FACING) == f
                  && (Integer)b.getValue(CrossingBarrierBlock.ARM) != be.arm) {
                  level.setBlock(p, (BlockState)b.setValue(CrossingBarrierBlock.ARM, be.arm), 3);
               }
            }

            level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.25F, 1.6F);
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("Arm", this.arm);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.arm = tag.contains("Arm") ? tag.getInt("Arm") : 3;
   }
}
