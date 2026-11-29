package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PictureBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   private static final VoxelShape NORTH_SHAPE = Shapes.m_83048_(0.0, 0.125, 0.875, 1.0, 0.875, 1.0);
   private static final VoxelShape SOUTH_SHAPE = Shapes.m_83048_(0.0, 0.125, 0.0, 1.0, 0.875, 0.125);
   private static final VoxelShape EAST_SHAPE = Shapes.m_83048_(0.0, 0.125, 0.0, 0.125, 0.875, 1.0);
   private static final VoxelShape WEST_SHAPE = Shapes.m_83048_(0.875, 0.125, 0.0, 1.0, 0.875, 1.0);

   public PictureBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      Direction clicked = context.m_43719_();
      Direction facing = clicked.m_122434_().m_122479_() ? clicked : context.m_8125_().m_122424_();
      BlockState state = (BlockState)this.m_49966_().m_61124_(FACING, facing);
      return this.m_7898_(state, context.m_43725_(), context.m_8083_()) ? state : null;
   }

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      Direction facing = (Direction)state.m_61143_(FACING);
      BlockPos wall = pos.m_121945_(facing.m_122424_());
      return level.m_8055_(wall).m_60783_(level, wall, facing);
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return this.m_7898_(state, level, pos) ? state : Blocks.f_50016_.m_49966_();
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return switch ((Direction)state.m_61143_(FACING)) {
         case NORTH -> NORTH_SHAPE;
         case SOUTH -> SOUTH_SHAPE;
         case EAST -> EAST_SHAPE;
         case WEST -> WEST_SHAPE;
         default -> Shapes.m_83040_();
      };
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.m_83040_();
   }
}
