package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.PrinterBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class PrinterBlockEntity extends BlockEntity {
   public static final int PRINT_TICKS = 580;
   private int ticksLeft = 0;
   @Nullable
   private UUID ownerUuid = null;

   public PrinterBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.PRINTER.get(), pos, state);
   }

   public boolean isPrinting() {
      return this.ticksLeft > 0;
   }

   public void startPrint(Player player) {
      this.ticksLeft = 580;
      this.ownerUuid = player.m_20148_();
      this.m_6596_();
      if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
         this.f_58857_.m_7731_(this.f_58858_, (BlockState)this.m_58900_().m_61124_(PrinterBlock.PRINTING, true), 3);
      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, PrinterBlockEntity be) {
      if (be.ticksLeft > 0) {
         be.ticksLeft--;
         if (be.ticksLeft <= 0) {
            be.finishPrint(level, pos);
         }

         be.m_6596_();
      }
   }

   private void finishPrint(Level level, BlockPos pos) {
      this.ticksLeft = 0;
      if (level instanceof ServerLevel serverLevel) {
         level.m_7731_(pos, (BlockState)this.m_58900_().m_61124_(PrinterBlock.PRINTING, false), 3);
         ItemStack paper = new ItemStack(Items.f_42516_, 1);
         Player player = this.ownerUuid != null ? serverLevel.m_46003_(this.ownerUuid) : null;
         if (player == null || !player.m_6084_() || !(player.m_20275_(pos.m_123341_() + 0.5, pos.m_123342_() + 0.5, pos.m_123343_() + 0.5) < 64.0)) {
            double x = pos.m_123341_() + 0.5;
            double y = pos.m_123342_() + 0.3;
            double z = pos.m_123343_() + 0.5;
            ItemEntity item = new ItemEntity(level, x, y, z, paper);
            level.m_7967_(item);
         } else if (!player.m_150109_().m_36054_(paper)) {
            player.m_36176_(paper, false);
         }
      }

      this.ownerUuid = null;
      this.m_6596_();
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("TicksLeft", this.ticksLeft);
      if (this.ownerUuid != null) {
         tag.m_128362_("Owner", this.ownerUuid);
      }
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.ticksLeft = tag.m_128451_("TicksLeft");
      if (tag.m_128403_("Owner")) {
         this.ownerUuid = tag.m_128342_("Owner");
      }
   }

   public CompoundTag m_5995_() {
      return this.m_187482_();
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.m_195640_(this);
   }
}
