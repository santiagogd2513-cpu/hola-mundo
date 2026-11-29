package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.CarWashButtonBlock;
import com.example.beautifuldecor.block.CarWashMotorBlock;
import com.example.beautifuldecor.block.CarWashSpongeBlock;
import com.example.beautifuldecor.block.CarWashSprayerBlock;
import com.example.beautifuldecor.entity.VehicleEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class CarWashButtonBlockEntity extends BlockEntity {
   private int ticksLeft;
   private boolean cleanedThisRun;

   public CarWashButtonBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.CARWASH_BUTTON.get(), pos, state);
   }

   public void start() {
      this.ticksLeft = 160;
      this.cleanedThisRun = false;
      this.m_6596_();
   }

   public static void tick(Level level, BlockPos pos, BlockState state, CarWashButtonBlockEntity be) {
      if (!level.f_46443_ && be.ticksLeft > 0) {
         be.ticksLeft--;
         int r = 5;
         AABB box = new AABB(pos).m_82377_(r, 3.0, r);
         if (be.ticksLeft % 4 == 0) {
            List<BlockPos> pieces = new ArrayList<>();

            for (BlockPos p : BlockPos.m_121940_(pos.m_7918_(-r, -2, -r), pos.m_7918_(r, 2, r))) {
               Block b = level.m_8055_(p).m_60734_();
               if (b instanceof CarWashMotorBlock || b instanceof CarWashSpongeBlock || b instanceof CarWashSprayerBlock) {
                  pieces.add(p.m_7949_());
               }
            }

            for (BlockPos px : pieces) {
               int stagger = (px.m_123341_() * 73856093 ^ px.m_123342_() * 19349663 ^ px.m_123343_() * 83492791) & 7;
               if ((be.ticksLeft / 4 + stagger) % 6 == 0) {
                  Block b = level.m_8055_(px).m_60734_();
                  double x = px.m_123341_() + 0.5;
                  double y = px.m_123342_() + 0.6;
                  double z = px.m_123343_() + 0.5;
                  if (b instanceof CarWashSprayerBlock) {
                     if (level instanceof ServerLevel sl) {
                        sl.m_8767_(ParticleTypes.f_123769_, x, y, z, 14, 0.3, 0.2, 0.3, 0.05);
                        sl.m_8767_(ParticleTypes.f_123772_, x, y, z, 6, 0.3, 0.2, 0.3, 0.02);
                     }

                     level.m_5594_(null, px, SoundEvents.f_11917_, SoundSource.BLOCKS, 0.5F, 1.2F);
                  } else if (b instanceof CarWashSpongeBlock) {
                     if (level instanceof ServerLevel sl) {
                        sl.m_8767_(ParticleTypes.f_123753_, x, y, z, 8, 0.25, 0.2, 0.25, 0.02);
                     }

                     level.m_5594_(null, px, SoundEvents.f_12392_, SoundSource.BLOCKS, 0.4F, 1.6F);
                  } else {
                     if (level instanceof ServerLevel sl) {
                        sl.m_8767_(ParticleTypes.f_123774_, x, y, z, 4, 0.2, 0.15, 0.2, 0.01);
                     }

                     level.m_5594_(null, px, SoundEvents.f_11670_, SoundSource.BLOCKS, 0.25F, 1.8F);
                  }
               }
            }
         }

         if (!be.cleanedThisRun && be.ticksLeft < 80) {
            int cleaned = 0;

            for (VehicleEntity v : level.m_45976_(VehicleEntity.class, box)) {
               if (v.getPaintHp() < 100) {
                  v.washPaint();
               }

               cleaned++;
            }

            if (cleaned > 0) {
               be.cleanedThisRun = true;
            }
         }

         if (be.ticksLeft <= 0) {
            level.m_7731_(pos, (BlockState)state.m_61124_(CarWashButtonBlock.RUNNING, false), 3);
            level.m_5594_(null, pos, (SoundEvent)SoundEvents.f_12211_.m_203334_(), SoundSource.BLOCKS, 0.5F, 1.0F);
         }
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("TicksLeft", this.ticksLeft);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.ticksLeft = tag.m_128451_("TicksLeft");
   }
}
