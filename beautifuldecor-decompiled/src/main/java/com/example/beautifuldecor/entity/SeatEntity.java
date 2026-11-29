package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.DogBedBlock;
import com.example.beautifuldecor.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class SeatEntity extends Entity {
   private BlockPos anchorPos;

   public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
      super(type, level);
      this.f_19794_ = true;
   }

   public SeatEntity(Level level, BlockPos pos, double yOffset) {
      this((EntityType<? extends SeatEntity>)ModEntities.SEAT.get(), level);
      this.anchorPos = pos.m_7949_();
      this.m_6034_(pos.m_123341_() + 0.5, pos.m_123342_() + yOffset, pos.m_123343_() + 0.5);
   }

   public BlockPos getAnchorPos() {
      return this.anchorPos;
   }

   public void m_8119_() {
      super.m_8119_();
      if (!this.m_9236_().f_46443_) {
         if (this.m_20197_().isEmpty()) {
            this.m_146870_();
         } else {
            if (this.anchorPos != null) {
               BlockState state = this.m_9236_().m_8055_(this.anchorPos);
               if (state.m_60795_() || this.m_146895_() instanceof Wolf && !(state.m_60734_() instanceof DogBedBlock)) {
                  this.releasePassengers();
                  this.m_146870_();
               }
            }
         }
      }
   }

   public void releasePassengers() {
      for (Entity passenger : this.m_20197_()) {
         passenger.m_8127_();
         if (passenger instanceof Wolf wolf) {
            wolf.m_21839_(false);
            wolf.m_20334_(0.0, 0.1, 0.0);
         }
      }
   }

   public void m_142687_(RemovalReason reason) {
      if (!this.m_9236_().f_46443_) {
         this.releasePassengers();
      }

      super.m_142687_(reason);
   }

   public boolean m_6087_() {
      return false;
   }

   public boolean m_6094_() {
      return false;
   }

   protected void m_8097_() {
   }

   protected void m_7378_(CompoundTag tag) {
      if (tag.m_128441_("AnchorX")) {
         this.anchorPos = new BlockPos(tag.m_128451_("AnchorX"), tag.m_128451_("AnchorY"), tag.m_128451_("AnchorZ"));
      }
   }

   protected void m_7380_(CompoundTag tag) {
      if (this.anchorPos != null) {
         tag.m_128405_("AnchorX", this.anchorPos.m_123341_());
         tag.m_128405_("AnchorY", this.anchorPos.m_123342_());
         tag.m_128405_("AnchorZ", this.anchorPos.m_123343_());
      }
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }

   public double m_6048_() {
      return 0.0;
   }

   public Vec3 m_7688_(LivingEntity passenger) {
      double y = this.m_20186_() + 0.2;
      if (this.anchorPos != null) {
         y = this.anchorPos.m_123342_() + 0.5;
      }

      return new Vec3(this.m_20185_(), y, this.m_20189_());
   }
}
