package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CeilingShowerBlock extends Block {
   private static final VoxelShape SHAPE = Shapes.m_83124_(
      Shapes.m_83048_(0.3125, 0.9375, 0.3125, 0.6875, 1.0, 0.6875),
      new VoxelShape[]{Shapes.m_83048_(0.4375, 0.8125, 0.4375, 0.5625, 0.953125, 0.5625), Shapes.m_83048_(0.125, 0.75, 0.125, 0.875, 0.828125, 0.875)}
   );

   public CeilingShowerBlock(Properties properties) {
      super(properties);
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      BlockState state = this.m_49966_();
      return context.m_43719_() == Direction.DOWN && this.m_7898_(state, context.m_43725_(), context.m_8083_()) ? state : null;
   }

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos ceiling = pos.m_7494_();
      return level.m_8055_(ceiling).m_60783_(level, ceiling, Direction.DOWN);
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return this.m_7898_(state, level, pos) ? state : Blocks.f_50016_.m_49966_();
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }
}
