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
      this.m_6596_();
      if (this.f_58857_ != null && !(Boolean)this.m_58900_().m_61143_(TollBoothBlock.OPEN)) {
         this.f_58857_.m_7731_(this.f_58858_, (BlockState)this.m_58900_().m_61124_(TollBoothBlock.OPEN, true), 3);
      }
   }

   public static void tick(Level level, BlockPos pos, BlockState state, TollBoothBlockEntity be) {
      if (!level.f_46443_ && be.openTicksLeft > 0) {
         be.openTicksLeft--;
         if (be.openTicksLeft <= 0 && (Boolean)state.m_61143_(TollBoothBlock.OPEN)) {
            level.m_7731_(pos, (BlockState)state.m_61124_(TollBoothBlock.OPEN, false), 3);
         }
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("OpenTicksLeft", this.openTicksLeft);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.openTicksLeft = tag.m_128451_("OpenTicksLeft");
   }
}
