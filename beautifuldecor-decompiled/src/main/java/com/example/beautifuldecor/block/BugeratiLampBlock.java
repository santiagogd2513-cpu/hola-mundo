package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BugeratiLampBlock extends ToggleBlock {
   private final VoxelShape[] shapes;

   public BugeratiLampBlock(Properties properties, VoxelShape northShape) {
      super(properties, northShape, true);
      this.shapes = ShapeRotator.all(northShape);
   }

   @Override
   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapes[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   @Override
   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapes[((Direction)state.m_61143_(FACING)).m_122416_()];
   }
}
