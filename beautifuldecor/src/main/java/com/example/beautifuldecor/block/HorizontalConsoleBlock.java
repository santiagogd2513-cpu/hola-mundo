package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HorizontalConsoleBlock extends ModBlock {
   private final VoxelShape northSouthShape;
   private final VoxelShape eastWestShape;

   public HorizontalConsoleBlock(Properties properties, VoxelShape northSouthShape, VoxelShape eastWestShape) {
      super(properties, northSouthShape);
      this.northSouthShape = northSouthShape;
      this.eastWestShape = eastWestShape;
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeFor(state);
   }

   @Override
   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeFor(state);
   }

   private VoxelShape shapeFor(BlockState state) {
      return ((Direction)state.getValue(FACING)).getAxis() == Axis.Z ? this.northSouthShape : this.eastWestShape;
   }
}
