package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.SecurityMonitorBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class SecurityMonitorBlockEntity extends BlockEntity {
   public static final Set<SecurityMonitorBlockEntity> CLIENT = new HashSet<>();
   @Nullable
   private BlockPos camera;

   public SecurityMonitorBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.SECURITY_MONITOR.get(), pos, state);
   }

   @Nullable
   public BlockPos getCamera() {
      return this.camera;
   }

   public void setCamera(@Nullable BlockPos camera) {
      this.camera = camera == null ? null : camera.immutable();
      this.setChanged();
      if (this.level != null && !this.level.isClientSide) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public void onLoad() {
      super.onLoad();
      if (this.level != null && this.level.isClientSide) {
         CLIENT.add(this);
      }
   }

   public void setRemoved() {
      CLIENT.remove(this);
      super.setRemoved();
   }

   public void onChunkUnloaded() {
      CLIENT.remove(this);
      super.onChunkUnloaded();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      if (this.camera != null) {
         tag.putLong("Camera", this.camera.asLong());
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.camera = tag.contains("Camera", 4) ? BlockPos.of(tag.getLong("Camera")) : null;
   }

   public CompoundTag getUpdateTag() {
      CompoundTag tag = super.getUpdateTag();
      this.saveAdditional(tag);
      return tag;
   }

   public void handleUpdateTag(CompoundTag tag) {
      this.load(tag);
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
      CompoundTag tag = pkt.getTag();
      if (tag != null) {
         this.load(tag);
      }
   }

   public AABB getRenderBoundingBox() {
      BlockState state = this.getBlockState();
      if (state.getBlock() instanceof SecurityMonitorBlock) {
         BlockPos far = this.worldPosition.relative(((Direction)state.getValue(SecurityMonitorBlock.FACING)).getCounterClockWise(), 1);
         return new AABB(
            Math.min(this.worldPosition.getX(), far.getX()),
            this.worldPosition.getY(),
            Math.min(this.worldPosition.getZ(), far.getZ()),
            Math.max(this.worldPosition.getX(), far.getX()) + 1,
            this.worldPosition.getY() + 1,
            Math.max(this.worldPosition.getZ(), far.getZ()) + 1
         );
      } else {
         return new AABB(this.worldPosition);
      }
   }

   public Direction facing() {
      return (Direction)this.getBlockState().getValue(SecurityMonitorBlock.FACING);
   }
}
