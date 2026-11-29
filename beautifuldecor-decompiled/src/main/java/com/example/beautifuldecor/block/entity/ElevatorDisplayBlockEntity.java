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
      this.m_6596_();
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      if (this.controller != null) {
         tag.m_128356_("Controller", this.controller.m_121878_());
      }
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.controller = tag.m_128441_("Controller") ? BlockPos.m_122022_(tag.m_128454_("Controller")) : null;
   }
}
