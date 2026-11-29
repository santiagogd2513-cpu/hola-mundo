package com.example.beautifuldecor.block;

import java.util.List;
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
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class NeonLightBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final List<String> COLORS = List.of(
      "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
   );

   public NeonLightBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      Direction clickedFace = context.m_43719_();
      Direction facing = clickedFace.m_122434_().m_122479_() ? clickedFace : context.m_8125_().m_122424_();
      BlockState state = (BlockState)this.m_49966_().m_61124_(FACING, facing);
      return this.m_7898_(state, context.m_43725_(), context.m_8083_()) ? state : null;
   }

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      Direction facing = (Direction)state.m_61143_(FACING);
      BlockPos supportPos = pos.m_121945_(facing.m_122424_());
      return level.m_8055_(supportPos).m_60783_(level, supportPos, facing);
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return this.m_7898_(state, level, pos) ? state : Blocks.f_50016_.m_49966_();
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return switch ((Direction)state.m_61143_(FACING)) {
         case NORTH -> Shapes.m_83048_(0.25, 0.0, 0.875, 0.75, 1.0, 1.0);
         case SOUTH -> Shapes.m_83048_(0.25, 0.0, 0.0, 0.75, 1.0, 0.125);
         case EAST -> Shapes.m_83048_(0.0, 0.0, 0.25, 0.125, 1.0, 0.75);
         case WEST -> Shapes.m_83048_(0.875, 0.0, 0.25, 1.0, 1.0, 0.75);
         default -> Shapes.m_83040_();
      };
   }
}
