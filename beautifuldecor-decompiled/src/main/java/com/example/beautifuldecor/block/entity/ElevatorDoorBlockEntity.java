package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.ElevatorDoorBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class ElevatorDoorBlockEntity extends BlockEntity {
   @Nullable
   private BlockPos controller;

   public ElevatorDoorBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.ELEVATOR_DOOR.get(), pos, state);
   }

   @Nullable
   public BlockPos getController() {
      return this.controller;
   }

   public void setController(@Nullable BlockPos controller) {
      this.controller = controller;
      this.m_6596_();
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, ElevatorDoorBlockEntity door) {
      if (door.controller != null && level.m_46467_() % 4L == 0L) {
         if (level.m_46749_(door.controller)) {
            boolean shouldOpen = level.m_7702_(door.controller) instanceof ElevatorControllerBlockEntity ctrl && ctrl.isCabinHere();
            if ((Boolean)state.m_61143_(ElevatorDoorBlock.OPEN) != shouldOpen) {
               level.m_7731_(pos, (BlockState)state.m_61124_(ElevatorDoorBlock.OPEN, shouldOpen), 3);
            }
         }
      }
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
