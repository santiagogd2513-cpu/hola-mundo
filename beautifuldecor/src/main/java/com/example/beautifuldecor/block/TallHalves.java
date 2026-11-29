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
   public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

   private TallHalves() {
   }

   public static boolean canPlace(BlockPlaceContext context) {
      BlockPos pos = context.getClickedPos();
      Level level = context.getLevel();
      return pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(context);
   }

   public static boolean towardsPartner(BlockState state, Direction direction) {
      return direction.getAxis() == Axis.Y && state.getValue(HALF) == DoubleBlockHalf.LOWER == (direction == Direction.UP);
   }

   public static boolean isPartner(BlockState state, BlockState neighbor) {
      return neighbor.is(state.getBlock()) && neighbor.getValue(HALF) != state.getValue(HALF);
   }

   public static void placeUpper(Level level, BlockPos lowerPos, BlockState lower) {
      level.setBlock(lowerPos.above(), (BlockState)lower.setValue(HALF, DoubleBlockHalf.UPPER), 3);
   }

   public static void preventCreativeDrop(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
         BlockPos below = pos.below();
         BlockState lower = level.getBlockState(below);
         if (lower.is(state.getBlock()) && lower.getValue(HALF) == DoubleBlockHalf.LOWER) {
            level.setBlock(below, Blocks.AIR.defaultBlockState(), 35);
            level.levelEvent(player, 2001, below, Block.getId(lower));
         }
      }
   }
}
