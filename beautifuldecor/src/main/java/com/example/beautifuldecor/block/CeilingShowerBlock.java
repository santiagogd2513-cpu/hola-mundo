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
   private static final VoxelShape SHAPE = Shapes.or(
      Shapes.box(0.3125, 0.9375, 0.3125, 0.6875, 1.0, 0.6875),
      new VoxelShape[]{Shapes.box(0.4375, 0.8125, 0.4375, 0.5625, 0.953125, 0.5625), Shapes.box(0.125, 0.75, 0.125, 0.875, 0.828125, 0.875)}
   );

   public CeilingShowerBlock(Properties properties) {
      super(properties);
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockState state = this.defaultBlockState();
      return context.getClickedFace() == Direction.DOWN && this.canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos ceiling = pos.above();
      return level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN);
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return this.canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }
}
