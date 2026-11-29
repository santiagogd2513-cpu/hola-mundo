package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.CrossingLightBlock;
import com.example.beautifuldecor.block.CrossingNet;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CrossingLightBlockEntity extends BlockEntity {
   private int timer;

   public CrossingLightBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.CROSSING_LIGHT.get(), pos, state);
   }

   public static void tick(Level level, BlockPos pos, BlockState state, CrossingLightBlockEntity be) {
      if (!level.isClientSide) {
         int lamp = (Integer)state.getValue(CrossingLightBlock.LAMP);
         if (CrossingNet.active(level, pos, 14)) {
            if (be.timer++ % 10 == 0) {
               int next = lamp == 1 ? 2 : 1;
               level.setBlock(pos, (BlockState)state.setValue(CrossingLightBlock.LAMP, next), 3);
               level.playSound(null, pos, (SoundEvent)ModSounds.CROSSING_BELL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
         } else {
            be.timer = 0;
            if (lamp != 0) {
               level.setBlock(pos, (BlockState)state.setValue(CrossingLightBlock.LAMP, 0), 3);
            }
         }
      }
   }
}
