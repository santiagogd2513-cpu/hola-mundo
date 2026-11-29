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

      this.m_6596_();
      if (this.f_58857_ != null) {
         BlockState state = this.m_58900_();
         this.f_58857_.m_7260_(this.f_58858_, state, state, 3);
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128385_("Colors", this.colors);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      int[] defaults = GarageColors.defaults();
      int[] saved = tag.m_128425_("Colors", 11) ? tag.m_128465_("Colors") : defaults;

      for (int i = 0; i < 8; i++) {
         this.colors[i] = (i < saved.length ? saved[i] : defaults[i]) & 16777215;
      }

      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         this.refreshRender();
      }
   }

   public CompoundTag m_5995_() {
      return this.m_187482_();
   }

   @Nullable
   public Packet<ClientGamePacketListener> m_58483_() {
      return ClientboundBlockEntityDataPacket.m_195640_(this);
   }

   private void refreshRender() {
      BlockState state = this.m_58900_();
      Level level = this.f_58857_;
      if (level != null && state.m_60734_() instanceof GarageDoorBlock) {
         Direction facing = (Direction)state.m_61143_(GarageDoorBlock.FACING);

         for (int part = 0; part < 9; part++) {
            BlockPos p = GarageDoorBlock.partPos(this.f_58858_, facing, part);
            BlockState s = level.m_8055_(p);
            level.m_7260_(p, s, s, 8);
         }
      }
   }
}
