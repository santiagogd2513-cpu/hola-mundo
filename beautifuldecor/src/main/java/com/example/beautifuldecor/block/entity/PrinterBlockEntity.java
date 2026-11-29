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
      this.ownerUuid = player.getUUID();
      this.setChanged();
      if (this.level != null && !this.level.isClientSide) {
         this.level.setBlock(this.worldPosition, (BlockState)this.getBlockState().setValue(PrinterBlock.PRINTING, true), 3);
      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, PrinterBlockEntity be) {
      if (be.ticksLeft > 0) {
         be.ticksLeft--;
         if (be.ticksLeft <= 0) {
            be.finishPrint(level, pos);
         }

         be.setChanged();
      }
   }

   private void finishPrint(Level level, BlockPos pos) {
      this.ticksLeft = 0;
      if (level instanceof ServerLevel serverLevel) {
         level.setBlock(pos, (BlockState)this.getBlockState().setValue(PrinterBlock.PRINTING, false), 3);
         ItemStack paper = new ItemStack(Items.PAPER, 1);
         Player player = this.ownerUuid != null ? serverLevel.getPlayerByUUID(this.ownerUuid) : null;
         if (player == null || !player.isAlive() || !(player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 64.0)) {
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.3;
            double z = pos.getZ() + 0.5;
            ItemEntity item = new ItemEntity(level, x, y, z, paper);
            level.addFreshEntity(item);
         } else if (!player.getInventory().add(paper)) {
            player.drop(paper, false);
         }
      }

      this.ownerUuid = null;
      this.setChanged();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("TicksLeft", this.ticksLeft);
      if (this.ownerUuid != null) {
         tag.putUUID("Owner", this.ownerUuid);
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.ticksLeft = tag.getInt("TicksLeft");
      if (tag.hasUUID("Owner")) {
         this.ownerUuid = tag.getUUID("Owner");
      }
   }

   public CompoundTag getUpdateTag() {
      return this.saveWithoutMetadata();
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
