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
      this.microphone = microphone == null ? null : microphone.immutable();
      this.setChanged();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      if (this.microphone != null) {
         tag.putLong("Microphone", this.microphone.asLong());
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.microphone = tag.contains("Microphone", 4) ? BlockPos.of(tag.getLong("Microphone")) : null;
   }
}
