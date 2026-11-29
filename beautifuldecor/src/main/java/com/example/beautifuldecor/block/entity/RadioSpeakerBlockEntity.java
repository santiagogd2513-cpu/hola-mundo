package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class RadioSpeakerBlockEntity extends BlockEntity {
   public static final Set<RadioSpeakerBlockEntity> CLIENT = new HashSet<>();
   @Nullable
   private BlockPos radio;

   public RadioSpeakerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.RADIO_SPEAKER.get(), pos, state);
   }

   @Nullable
   public BlockPos getRadio() {
      return this.radio;
   }

   public void setRadio(@Nullable BlockPos radio) {
      this.radio = radio == null ? null : radio.immutable();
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
      if (this.radio != null) {
         tag.putLong("Radio", this.radio.asLong());
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.radio = tag.contains("Radio", 4) ? BlockPos.of(tag.getLong("Radio")) : null;
   }

   public CompoundTag getUpdateTag() {
      return this.saveWithoutMetadata();
   }

   @Nullable
   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
