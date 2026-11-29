package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.BigTelevisionBlock;
import com.example.beautifuldecor.client.TvPlayback;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class TelevisionBlockEntity extends BlockEntity {
   private String videoPath = "";
   private boolean playing = false;
   private int startCount = 0;

   public TelevisionBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.TELEVISION.get(), pos, state);
   }

   public String getVideoPath() {
      return this.videoPath;
   }

   public void setVideoPath(String path) {
      this.videoPath = path == null ? "" : path;
      this.setChanged();
      this.sync();
   }

   public boolean isPlaying() {
      return this.playing;
   }

   public int getStartCount() {
      return this.startCount;
   }

   public void apply(String path, boolean play) {
      this.videoPath = path == null ? "" : path;
      this.playing = play && !this.videoPath.isEmpty();
      if (this.playing) {
         this.startCount++;
      }

      this.setChanged();
      this.sync();
   }

   public void setPlaying(boolean playing) {
      this.playing = playing;
      this.setChanged();
      this.sync();
   }

   private void sync() {
      if (this.level != null && !this.level.isClientSide) {
         BlockState state = this.getBlockState();
         this.level.sendBlockUpdated(this.worldPosition, state, state, 3);
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putString("VideoPath", this.videoPath);
      tag.putBoolean("Playing", this.playing);
      tag.putInt("StartCount", this.startCount);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.videoPath = tag.getString("VideoPath");
      this.playing = tag.getBoolean("Playing");
      this.startCount = tag.getInt("StartCount");
   }

   public CompoundTag getUpdateTag() {
      CompoundTag tag = super.getUpdateTag();
      tag.putString("VideoPath", this.videoPath);
      tag.putBoolean("Playing", this.playing);
      tag.putInt("StartCount", this.startCount);
      return tag;
   }

   public void handleUpdateTag(CompoundTag tag) {
      this.load(tag);
   }

   public void onLoad() {
      super.onLoad();
      if (this.level != null && this.level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TvPlayback.register(this));
      }
   }

   public void setRemoved() {
      super.setRemoved();
      if (this.level != null && this.level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TvPlayback.unregister(this));
      }
   }

   public void onChunkUnloaded() {
      super.onChunkUnloaded();
      if (this.level != null && this.level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TvPlayback.unregister(this));
      }
   }

   public AABB getRenderBoundingBox() {
      BlockState state = this.getBlockState();
      if (state.getBlock() instanceof BigTelevisionBlock big) {
         BlockPos far = this.worldPosition
            .relative(((Direction)state.getValue(BigTelevisionBlock.FACING)).getCounterClockWise(), big.widthBlocks() - 1)
            .above(big.heightBlocks() - 1);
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

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
      CompoundTag tag = pkt.getTag();
      if (tag != null) {
         this.load(tag);
      }
   }
}
