package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.AdScreenBlock;
import com.example.beautifuldecor.client.AdPlayback;
import com.example.beautifuldecor.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class AdScreenBlockEntity extends BlockEntity {
   private boolean on = true;

   public AdScreenBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.AD_SCREEN.get(), pos, state);
   }

   public boolean isOn() {
      return this.on;
   }

   public boolean toggle() {
      this.on = !this.on;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide) {
         BlockState state = this.getBlockState();
         this.level.sendBlockUpdated(this.worldPosition, state, state, 3);
      }

      return this.on;
   }

   public int sizeBlocks() {
      return this.getBlockState().getBlock() instanceof AdScreenBlock b ? b.sizeBlocks() : 4;
   }

   public Vec3 center() {
      BlockState state = this.getBlockState();
      if (state.getBlock() instanceof AdScreenBlock b) {
         double halfW = (b.width() - 1) / 2.0;
         double halfH = (b.height() - 1) / 2.0;
         Direction right = ((Direction)state.getValue(AdScreenBlock.FACING)).getCounterClockWise();
         return new Vec3(
            this.worldPosition.getX() + 0.5 + right.getStepX() * halfW,
            this.worldPosition.getY() + 0.5 + halfH,
            this.worldPosition.getZ() + 0.5 + right.getStepZ() * halfW
         );
      } else {
         return Vec3.atCenterOf(this.worldPosition);
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putBoolean("On", this.on);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.on = !tag.contains("On") || tag.getBoolean("On");
   }

   public CompoundTag getUpdateTag() {
      CompoundTag tag = super.getUpdateTag();
      tag.putBoolean("On", this.on);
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

   public void onLoad() {
      super.onLoad();
      if (this.level != null && this.level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AdPlayback.register(this));
      }
   }

   public void setRemoved() {
      super.setRemoved();
      if (this.level != null && this.level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AdPlayback.unregister(this));
      }
   }

   public void onChunkUnloaded() {
      super.onChunkUnloaded();
      if (this.level != null && this.level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AdPlayback.unregister(this));
      }
   }

   public AABB getRenderBoundingBox() {
      BlockState state = this.getBlockState();
      if (state.getBlock() instanceof AdScreenBlock b) {
         BlockPos far = this.worldPosition.relative(((Direction)state.getValue(AdScreenBlock.FACING)).getCounterClockWise(), b.width() - 1).above(b.height() - 1);
         return new AABB(
            Math.min(this.worldPosition.getX(), far.getX()),
            this.worldPosition.getY(),
            Math.min(this.worldPosition.getZ(), far.getZ()),
            Math.max(this.worldPosition.getX(), far.getX()) + 1,
            far.getY() + 1,
            Math.max(this.worldPosition.getZ(), far.getZ()) + 1
         );
      } else {
         return new AABB(this.worldPosition);
      }
   }
}
