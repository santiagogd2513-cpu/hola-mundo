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
      this.m_6596_();
      if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
         BlockState state = this.m_58900_();
         this.f_58857_.m_7260_(this.f_58858_, state, state, 3);
      }

      return this.on;
   }

   public int sizeBlocks() {
      return this.m_58900_().m_60734_() instanceof AdScreenBlock b ? b.sizeBlocks() : 4;
   }

   public Vec3 center() {
      BlockState state = this.m_58900_();
      if (state.m_60734_() instanceof AdScreenBlock b) {
         double halfW = (b.width() - 1) / 2.0;
         double halfH = (b.height() - 1) / 2.0;
         Direction right = ((Direction)state.m_61143_(AdScreenBlock.FACING)).m_122428_();
         return new Vec3(
            this.f_58858_.m_123341_() + 0.5 + right.m_122429_() * halfW,
            this.f_58858_.m_123342_() + 0.5 + halfH,
            this.f_58858_.m_123343_() + 0.5 + right.m_122431_() * halfW
         );
      } else {
         return Vec3.m_82512_(this.f_58858_);
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128379_("On", this.on);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.on = !tag.m_128441_("On") || tag.m_128471_("On");
   }

   public CompoundTag m_5995_() {
      CompoundTag tag = super.m_5995_();
      tag.m_128379_("On", this.on);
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

   public void onLoad() {
      super.onLoad();
      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AdPlayback.register(this));
      }
   }

   public void m_7651_() {
      super.m_7651_();
      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AdPlayback.unregister(this));
      }
   }

   public void onChunkUnloaded() {
      super.onChunkUnloaded();
      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AdPlayback.unregister(this));
      }
   }

   public AABB getRenderBoundingBox() {
      BlockState state = this.m_58900_();
      if (state.m_60734_() instanceof AdScreenBlock b) {
         BlockPos far = this.f_58858_.m_5484_(((Direction)state.m_61143_(AdScreenBlock.FACING)).m_122428_(), b.width() - 1).m_6630_(b.height() - 1);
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
}
