package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class TallHalves {
   public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.f_61401_;

   private TallHalves() {
   }

   public static boolean canPlace(BlockPlaceContext context) {
      BlockPos pos = context.m_8083_();
      Level level = context.m_43725_();
      return pos.m_123342_() < level.m_151558_() - 1 && level.m_8055_(pos.m_7494_()).m_60629_(context);
   }

   public static boolean towardsPartner(BlockState state, Direction direction) {
      return direction.m_122434_() == Axis.Y && state.m_61143_(HALF) == DoubleBlockHalf.LOWER == (direction == Direction.UP);
   }

   public static boolean isPartner(BlockState state, BlockState neighbor) {
      return neighbor.m_60713_(state.m_60734_()) && neighbor.m_61143_(HALF) != state.m_61143_(HALF);
   }

   public static void placeUpper(Level level, BlockPos lowerPos, BlockState lower) {
      level.m_7731_(lowerPos.m_7494_(), (BlockState)lower.m_61124_(HALF, DoubleBlockHalf.UPPER), 3);
   }

   public static void preventCreativeDrop(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && player.m_7500_() && state.m_61143_(HALF) == DoubleBlockHalf.UPPER) {
         BlockPos below = pos.m_7495_();
         BlockState lower = level.m_8055_(below);
         if (lower.m_60713_(state.m_60734_()) && lower.m_61143_(HALF) == DoubleBlockHalf.LOWER) {
            level.m_7731_(below, Blocks.f_50016_.m_49966_(), 35);
            level.m_5898_(player, 2001, below, Block.m_49956_(lower));
         }
      }
   }
}
