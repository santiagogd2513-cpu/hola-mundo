package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RcCarBlock extends ModBlock {
   private static final VoxelShape NORTH_SOUTH = m_49796_(4.2, 0.0, 0.0, 11.8, 4.6, 16.0);
   private static final VoxelShape EAST_WEST = m_49796_(0.0, 0.0, 4.2, 16.0, 4.6, 11.8);

   public RcCarBlock() {
      super(Properties.m_284310_().m_284180_(MapColor.f_283916_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60955_(), NORTH_SOUTH);
   }

   @Override
   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return ((Direction)state.m_61143_(FACING)).m_122434_() == Axis.X ? EAST_WEST : NORTH_SOUTH;
   }

   @Override
   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.m_5940_(state, level, pos, context);
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return InteractionResult.PASS;
   }
}
