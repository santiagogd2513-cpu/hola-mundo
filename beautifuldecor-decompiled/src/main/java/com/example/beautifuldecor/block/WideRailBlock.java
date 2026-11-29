package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.WideRailBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WideRailBlock extends BaseEntityBlock {
   private static final VoxelShape SHAPE = Block.m_49796_(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);
   private final int family;

   public WideRailBlock(Properties properties, int family) {
      super(properties);
      this.family = family;
   }

   public int family() {
      return this.family;
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos below = pos.m_7495_();
      return level.m_8055_(below).m_60783_(level, below, Direction.UP);
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction == Direction.DOWN && !this.m_7898_(state, level, pos) ? Blocks.f_50016_.m_49966_() : state;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new WideRailBlockEntity(pos, state);
   }
}
