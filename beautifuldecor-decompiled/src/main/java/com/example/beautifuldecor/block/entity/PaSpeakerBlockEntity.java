package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.init.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class PaSpeakerBlockEntity extends BlockEntity {
   @Nullable
   private BlockPos microphone;

   public PaSpeakerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.PA_SPEAKER.get(), pos, state);
   }

   @Nullable
   public BlockPos getMicrophone() {
      return this.microphone;
   }

   public void setMicrophone(@Nullable BlockPos microphone) {
      this.microphone = microphone == null ? null : microphone.m_7949_();
      this.m_6596_();
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      if (this.microphone != null) {
         tag.m_128356_("Microphone", this.microphone.m_121878_());
      }
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.microphone = tag.m_128425_("Microphone", 4) ? BlockPos.m_122022_(tag.m_128454_("Microphone")) : null;
   }
}
