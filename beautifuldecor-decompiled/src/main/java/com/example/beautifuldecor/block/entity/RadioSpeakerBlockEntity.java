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
      this.radio = radio == null ? null : radio.m_7949_();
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
      if (this.radio != null) {
         tag.m_128356_("Radio", this.radio.m_121878_());
      }
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.radio = tag.m_128425_("Radio", 4) ? BlockPos.m_122022_(tag.m_128454_("Radio")) : null;
   }

   public CompoundTag m_5995_() {
      return this.m_187482_();
   }

   @Nullable
   public Packet<ClientGamePacketListener> m_58483_() {
      return ClientboundBlockEntityDataPacket.m_195640_(this);
   }
}
