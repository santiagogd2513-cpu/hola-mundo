package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.MicrophoneBlock;
import com.example.beautifuldecor.block.PaSpeakerBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.megaphone.PaServer;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class MicrophoneBlockEntity extends BlockEntity {
   public static final int MAX_SPEAKERS = 16;
   private final List<BlockPos> speakers = new ArrayList<>();
   @Nullable
   private UUID talker;

   public MicrophoneBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.MICROPHONE.get(), pos, state);
   }

   public List<BlockPos> getSpeakers() {
      return this.speakers;
   }

   public int getSpeakerCount() {
      return this.speakers.size();
   }

   public boolean isFull() {
      return this.speakers.size() >= 16;
   }

   public boolean addSpeaker(BlockPos pos) {
      BlockPos p = pos.m_7949_();
      if (this.speakers.contains(p)) {
         return true;
      } else if (this.isFull()) {
         return false;
      } else {
         this.speakers.add(p);
         this.changed();
         return true;
      }
   }

   public void removeSpeaker(BlockPos pos) {
      if (this.speakers.remove(pos)) {
         this.changed();
      }
   }

   public void clearSpeakers() {
      if (!this.speakers.isEmpty()) {
         this.speakers.clear();
         this.changed();
      }
   }

   private void changed() {
      this.m_6596_();
      if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
         this.f_58857_.m_7260_(this.f_58858_, this.m_58900_(), this.m_58900_(), 3);
      }
   }

   @Nullable
   public UUID getTalker() {
      return this.talker;
   }

   public void setTalker(@Nullable UUID talker) {
      this.talker = talker;
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, MicrophoneBlockEntity be) {
      if (level.m_46467_() % 10L == 0L) {
         PaServer.tickMicrophone(level, pos, state, be);
      }
   }

   public void dropMissingSpeakers(Level level) {
      boolean any = this.speakers.removeIf(p -> level.m_46749_(p) && !(level.m_8055_(p).m_60734_() instanceof PaSpeakerBlock));
      if (any) {
         this.changed();
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      long[] longs = new long[this.speakers.size()];

      for (int i = 0; i < longs.length; i++) {
         longs[i] = this.speakers.get(i).m_121878_();
      }

      tag.m_128365_("Speakers", new LongArrayTag(longs));
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.speakers.clear();
      if (tag.m_128425_("Speakers", 12)) {
         for (long l : tag.m_128467_("Speakers")) {
            if (this.speakers.size() < 16) {
               this.speakers.add(BlockPos.m_122022_(l));
            }
         }
      }
   }

   public CompoundTag m_5995_() {
      CompoundTag tag = new CompoundTag();
      this.m_183515_(tag);
      return tag;
   }

   @Nullable
   public Packet<ClientGamePacketListener> m_58483_() {
      return ClientboundBlockEntityDataPacket.m_195640_(this);
   }

   public static BlockState withTalking(BlockState state, boolean talking) {
      return state.m_61138_(MicrophoneBlock.TALKING) ? (BlockState)state.m_61124_(MicrophoneBlock.TALKING, talking) : state;
   }
}
