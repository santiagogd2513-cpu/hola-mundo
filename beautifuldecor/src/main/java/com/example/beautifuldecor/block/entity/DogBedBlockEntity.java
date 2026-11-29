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
      this.setChanged();
   }

   @Nullable
   public Wolf findSittingWolf() {
      if (this.sittingWolfId != null && this.level != null && !this.level.isClientSide) {
         if (!(this.level instanceof ServerLevel server)) {
            return null;
         } else {
            return server.getEntity(this.sittingWolfId) instanceof Wolf w && w.isAlive() ? w : null;
         }
      } else {
         return null;
      }
   }

   public void releaseWolf() {
      Wolf wolf = this.findSittingWolf();
      if (wolf != null) {
         wolf.setOrderedToSit(false);
         wolf.setNoGravity(false);
         if (wolf.isPassenger()) {
            wolf.stopRiding();
         }

         wolf.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5);
         wolf.setDeltaMovement(0.0, 0.0, 0.0);
      }

      this.sittingWolfId = null;
      this.setChanged();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      if (this.sittingWolfId != null) {
         tag.putUUID("SittingWolf", this.sittingWolfId);
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.hasUUID("SittingWolf")) {
         this.sittingWolfId = tag.getUUID("SittingWolf");
      } else {
         this.sittingWolfId = null;
      }
   }
}
