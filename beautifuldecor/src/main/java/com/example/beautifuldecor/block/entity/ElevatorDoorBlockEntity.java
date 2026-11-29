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
      this.setChanged();
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, ElevatorDoorBlockEntity door) {
      if (door.controller != null && level.getGameTime() % 4L == 0L) {
         if (level.isLoaded(door.controller)) {
            boolean shouldOpen = level.getBlockEntity(door.controller) instanceof ElevatorControllerBlockEntity ctrl && ctrl.isCabinHere();
            if ((Boolean)state.getValue(ElevatorDoorBlock.OPEN) != shouldOpen) {
               level.setBlock(pos, (BlockState)state.setValue(ElevatorDoorBlock.OPEN, shouldOpen), 3);
            }
         }
      }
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
