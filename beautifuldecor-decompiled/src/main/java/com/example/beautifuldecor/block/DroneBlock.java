package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

public class DroneBlock extends ModBlock {
   public DroneBlock() {
      super(
         Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60955_(), m_49796_(2.0, 0.0, 2.0, 14.0, 6.0, 14.0)
      );
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return InteractionResult.PASS;
   }
}
