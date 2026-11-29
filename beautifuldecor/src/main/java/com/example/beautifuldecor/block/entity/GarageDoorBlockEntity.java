package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.GarageColors;
import com.example.beautifuldecor.block.GarageDoorBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class GarageDoorBlockEntity extends BlockEntity {
   private final int[] colors = GarageColors.defaults();

   public GarageDoorBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.GARAGE_DOOR.get(), pos, state);
   }

   public int[] getColors() {
      return (int[])this.colors.clone();
   }

   public void setColors(int[] newColors) {
      for (int i = 0; i < 8; i++) {
         this.colors[i] = newColors[i] & 16777215;
      }

      this.setChanged();
      if (this.level != null) {
         BlockState state = this.getBlockState();
         this.level.sendBlockUpdated(this.worldPosition, state, state, 3);
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putIntArray("Colors", this.colors);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      int[] defaults = GarageColors.defaults();
      int[] saved = tag.contains("Colors", 11) ? tag.getIntArray("Colors") : defaults;

      for (int i = 0; i < 8; i++) {
         this.colors[i] = (i < saved.length ? saved[i] : defaults[i]) & 16777215;
      }

      if (this.level != null && this.level.isClientSide) {
         this.refreshRender();
      }
   }

   public CompoundTag getUpdateTag() {
      return this.saveWithoutMetadata();
   }

   @Nullable
   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   private void refreshRender() {
      BlockState state = this.getBlockState();
      Level level = this.level;
      if (level != null && state.getBlock() instanceof GarageDoorBlock) {
         Direction facing = (Direction)state.getValue(GarageDoorBlock.FACING);

         for (int part = 0; part < 9; part++) {
            BlockPos p = GarageDoorBlock.partPos(this.worldPosition, facing, part);
            BlockState s = level.getBlockState(p);
            level.sendBlockUpdated(p, s, s, 8);
         }
      }
   }
}
