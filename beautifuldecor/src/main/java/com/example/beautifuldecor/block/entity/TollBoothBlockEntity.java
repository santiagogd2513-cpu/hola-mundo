package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.TollBoothBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class TollBoothBlockEntity extends BlockEntity {
   private int openTicksLeft;

   public TollBoothBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.TOLL_BOOTH.get(), pos, state);
   }

   public void pay(int ticks) {
      this.openTicksLeft = Math.max(this.openTicksLeft, ticks);
      this.setChanged();
      if (this.level != null && !(Boolean)this.getBlockState().getValue(TollBoothBlock.OPEN)) {
         this.level.setBlock(this.worldPosition, (BlockState)this.getBlockState().setValue(TollBoothBlock.OPEN, true), 3);
      }
   }

   public static void tick(Level level, BlockPos pos, BlockState state, TollBoothBlockEntity be) {
      if (!level.isClientSide && be.openTicksLeft > 0) {
         be.openTicksLeft--;
         if (be.openTicksLeft <= 0 && (Boolean)state.getValue(TollBoothBlock.OPEN)) {
            level.setBlock(pos, (BlockState)state.setValue(TollBoothBlock.OPEN, false), 3);
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("OpenTicksLeft", this.openTicksLeft);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.openTicksLeft = tag.getInt("OpenTicksLeft");
   }
}
