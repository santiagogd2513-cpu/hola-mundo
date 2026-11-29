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
      this.camera = camera == null ? null : camera.m_7949_();
      this.m_6596_();
      if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
         this.f_58857_.m_7260_(this.f_58858_, this.m_58900_(), this.m_58900_(), 3);
      }
   }

   public void onLoad() {
      super.onLoad();
      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         CLIENT.add(this);
      }
   }

   public void m_7651_() {
      CLIENT.remove(this);
      super.m_7651_();
   }

   public void onChunkUnloaded() {
      CLIENT.remove(this);
      super.onChunkUnloaded();
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      if (this.camera != null) {
         tag.m_128356_("Camera", this.camera.m_121878_());
      }
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.camera = tag.m_128425_("Camera", 4) ? BlockPos.m_122022_(tag.m_128454_("Camera")) : null;
   }

   public CompoundTag m_5995_() {
      CompoundTag tag = super.m_5995_();
      this.m_183515_(tag);
      return tag;
   }

   public void handleUpdateTag(CompoundTag tag) {
      this.m_142466_(tag);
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

   public AABB getRenderBoundingBox() {
      BlockState state = this.m_58900_();
      if (state.m_60734_() instanceof SecurityMonitorBlock) {
         BlockPos far = this.f_58858_.m_5484_(((Direction)state.m_61143_(SecurityMonitorBlock.FACING)).m_122428_(), 1);
         return new AABB(
            Math.min(this.f_58858_.m_123341_(), far.m_123341_()),
            this.f_58858_.m_123342_(),
            Math.min(this.f_58858_.m_123343_(), far.m_123343_()),
            Math.max(this.f_58858_.m_123341_(), far.m_123341_()) + 1,
            this.f_58858_.m_123342_() + 1,
            Math.max(this.f_58858_.m_123343_(), far.m_123343_()) + 1
         );
      } else {
         return new AABB(this.f_58858_);
      }
   }

   public Direction facing() {
      return (Direction)this.m_58900_().m_61143_(SecurityMonitorBlock.FACING);
   }
}
