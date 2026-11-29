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
      this.m_6596_();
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

      this.m_6596_();
      this.sync();
   }

   public void setPlaying(boolean playing) {
      this.playing = playing;
      this.m_6596_();
      this.sync();
   }

   private void sync() {
      if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
         BlockState state = this.m_58900_();
         this.f_58857_.m_7260_(this.f_58858_, state, state, 3);
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128359_("VideoPath", this.videoPath);
      tag.m_128379_("Playing", this.playing);
      tag.m_128405_("StartCount", this.startCount);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.videoPath = tag.m_128461_("VideoPath");
      this.playing = tag.m_128471_("Playing");
      this.startCount = tag.m_128451_("StartCount");
   }

   public CompoundTag m_5995_() {
      CompoundTag tag = super.m_5995_();
      tag.m_128359_("VideoPath", this.videoPath);
      tag.m_128379_("Playing", this.playing);
      tag.m_128405_("StartCount", this.startCount);
      return tag;
   }

   public void handleUpdateTag(CompoundTag tag) {
      this.m_142466_(tag);
   }

   public void onLoad() {
      super.onLoad();
      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TvPlayback.register(this));
      }
   }

   public void m_7651_() {
      super.m_7651_();
      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TvPlayback.unregister(this));
      }
   }

   public void onChunkUnloaded() {
      super.onChunkUnloaded();
      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TvPlayback.unregister(this));
      }
   }

   public AABB getRenderBoundingBox() {
      BlockState state = this.m_58900_();
      if (state.m_60734_() instanceof BigTelevisionBlock big) {
         BlockPos far = this.f_58858_
            .m_5484_(((Direction)state.m_61143_(BigTelevisionBlock.FACING)).m_122428_(), big.widthBlocks() - 1)
            .m_6630_(big.heightBlocks() - 1);
         return new AABB(
            Math.min(this.f_58858_.m_123341_(), far.m_123341_()),
            this.f_58858_.m_123342_(),
            Math.min(this.f_58858_.m_123343_(), far.m_123343_()),
            Math.max(this.f_58858_.m_123341_(), far.m_123341_()) + 1,
            far.m_123342_() + 1,
            Math.max(this.f_58858_.m_123343_(), far.m_123343_()) + 1
         );
      } else {
         return new AABB(this.f_58858_);
      }
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.m_195640_(this);
   }

   public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
      CompoundTag tag = pkt.m_131708_();
      if (tag != null) {
         this.m_142466_(tag);
      }
   }
}
