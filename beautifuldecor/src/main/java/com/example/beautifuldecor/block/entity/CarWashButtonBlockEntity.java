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
      this.setChanged();
   }

   public static void tick(Level level, BlockPos pos, BlockState state, CarWashButtonBlockEntity be) {
      if (!level.isClientSide && be.ticksLeft > 0) {
         be.ticksLeft--;
         int r = 5;
         AABB box = new AABB(pos).inflate(r, 3.0, r);
         if (be.ticksLeft % 4 == 0) {
            List<BlockPos> pieces = new ArrayList<>();

            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -2, -r), pos.offset(r, 2, r))) {
               Block b = level.getBlockState(p).getBlock();
               if (b instanceof CarWashMotorBlock || b instanceof CarWashSpongeBlock || b instanceof CarWashSprayerBlock) {
                  pieces.add(p.immutable());
               }
            }

            for (BlockPos px : pieces) {
               int stagger = (px.getX() * 73856093 ^ px.getY() * 19349663 ^ px.getZ() * 83492791) & 7;
               if ((be.ticksLeft / 4 + stagger) % 6 == 0) {
                  Block b = level.getBlockState(px).getBlock();
                  double x = px.getX() + 0.5;
                  double y = px.getY() + 0.6;
                  double z = px.getZ() + 0.5;
                  if (b instanceof CarWashSprayerBlock) {
                     if (level instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SPLASH, x, y, z, 14, 0.3, 0.2, 0.3, 0.05);
                        sl.sendParticles(ParticleTypes.BUBBLE_POP, x, y, z, 6, 0.3, 0.2, 0.3, 0.02);
                     }

                     level.playSound(null, px, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.5F, 1.2F);
                  } else if (b instanceof CarWashSpongeBlock) {
                     if (level instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.ITEM_SLIME, x, y, z, 8, 0.25, 0.2, 0.25, 0.02);
                     }

                     level.playSound(null, px, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.4F, 1.6F);
                  } else {
                     if (level instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, x, y, z, 4, 0.2, 0.15, 0.2, 0.01);
                     }

                     level.playSound(null, px, SoundEvents.ANVIL_STEP, SoundSource.BLOCKS, 0.25F, 1.8F);
                  }
               }
            }
         }

         if (!be.cleanedThisRun && be.ticksLeft < 80) {
            int cleaned = 0;

            for (VehicleEntity v : level.getEntitiesOfClass(VehicleEntity.class, box)) {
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
            level.setBlock(pos, (BlockState)state.setValue(CarWashButtonBlock.RUNNING, false), 3);
            level.playSound(null, pos, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5F, 1.0F);
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("TicksLeft", this.ticksLeft);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.ticksLeft = tag.getInt("TicksLeft");
   }
}
