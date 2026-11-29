package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.init.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class ElevatorDisplayBlockEntity extends BlockEntity {
   @Nullable
   private BlockPos controller;

   public ElevatorDisplayBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.ELEVATOR_DISPLAY.get(), pos, state);
   }

   @Nullable
   public BlockPos getController() {
      return this.controller;
   }

   public void setController(@Nullable BlockPos controller) {
      this.controller = controller;
      this.setChanged();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      if (this.controller != null) {
         tag.putLong("Controller", this.controller.asLong());
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.controller = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
   }
}
