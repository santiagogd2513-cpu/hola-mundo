package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class DogBedBlockEntity extends BlockEntity {
   @Nullable
   private UUID sittingWolfId = null;

   public DogBedBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.DOG_BED.get(), pos, state);
   }

   @Nullable
   public UUID getSittingWolfId() {
      return this.sittingWolfId;
   }

   public void setSittingWolfId(@Nullable UUID id) {
      this.sittingWolfId = id;
      this.m_6596_();
   }

   @Nullable
   public Wolf findSittingWolf() {
      if (this.sittingWolfId != null && this.f_58857_ != null && !this.f_58857_.f_46443_) {
         if (!(this.f_58857_ instanceof ServerLevel server)) {
            return null;
         } else {
            return server.m_8791_(this.sittingWolfId) instanceof Wolf w && w.m_6084_() ? w : null;
         }
      } else {
         return null;
      }
   }

   public void releaseWolf() {
      Wolf wolf = this.findSittingWolf();
      if (wolf != null) {
         wolf.m_21839_(false);
         wolf.m_20242_(false);
         if (wolf.m_20159_()) {
            wolf.m_8127_();
         }

         wolf.m_6034_(this.f_58858_.m_123341_() + 0.5, this.f_58858_.m_123342_() + 0.5, this.f_58858_.m_123343_() + 0.5);
         wolf.m_20334_(0.0, 0.0, 0.0);
      }

      this.sittingWolfId = null;
      this.m_6596_();
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      if (this.sittingWolfId != null) {
         tag.m_128362_("SittingWolf", this.sittingWolfId);
      }
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      if (tag.m_128403_("SittingWolf")) {
         this.sittingWolfId = tag.m_128342_("SittingWolf");
      } else {
         this.sittingWolfId = null;
      }
   }
}
