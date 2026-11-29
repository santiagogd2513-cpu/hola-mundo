package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CrossingPostBlock extends Block {
   private static final VoxelShape SHAPE = Shapes.m_83110_(
      Shapes.m_83048_(0.375, 0.0, 0.375, 0.625, 1.0, 0.625), Shapes.m_83048_(0.25, 0.0, 0.25, 0.75, 0.125, 0.75)
   );

   public CrossingPostBlock(Properties properties) {
      super(properties);
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }
}
