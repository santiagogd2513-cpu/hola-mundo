package com.example.beautifuldecor.block;

import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DoorbellBlock extends ShapedFacingBlock {
   public DoorbellBlock(Properties properties, VoxelShape northShape) {
      super(properties, northShape);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_) {
         level.m_5594_(null, pos, (SoundEvent)ModSounds.DOORBELL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }
}
