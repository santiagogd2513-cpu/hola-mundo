package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TableBlock extends Block {
   public static final BooleanProperty NORTH = BlockStateProperties.f_61368_;
   public static final BooleanProperty EAST = BlockStateProperties.f_61369_;
   public static final BooleanProperty SOUTH = BlockStateProperties.f_61370_;
   public static final BooleanProperty WEST = BlockStateProperties.f_61371_;
   private static final VoxelShape TOP = ModBlock.m_49796_(0.0, 13.0, 0.0, 16.0, 16.0, 16.0);
   private static final VoxelShape LEG_NW = ModBlock.m_49796_(1.0, 0.0, 1.0, 3.5, 13.0, 3.5);
   private static final VoxelShape LEG_NE = ModBlock.m_49796_(12.5, 0.0, 1.0, 15.0, 13.0, 3.5);
   private static final VoxelShape LEG_SW = ModBlock.m_49796_(1.0, 0.0, 12.5, 3.5, 13.0, 15.0);
   private static final VoxelShape LEG_SE = ModBlock.m_49796_(12.5, 0.0, 12.5, 15.0, 13.0, 15.0);
   private static final VoxelShape[] SHAPES = new VoxelShape[16];

   public TableBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(NORTH, false)).m_61124_(EAST, false))
               .m_61124_(SOUTH, false))
            .m_61124_(WEST, false)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{NORTH, EAST, SOUTH, WEST});
   }

   private static BooleanProperty property(Direction direction) {
      return switch (direction) {
         case NORTH -> NORTH;
         case EAST -> EAST;
         case SOUTH -> SOUTH;
         default -> WEST;
      };
   }

   private static boolean connectsTo(BlockState neighbor) {
      return neighbor.m_60734_() instanceof TableBlock;
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      LevelReader level = context.m_43725_();
      BlockPos pos = context.m_8083_();
      BlockState state = this.m_49966_();

      for (Direction direction : Plane.HORIZONTAL) {
         state = (BlockState)state.m_61124_(property(direction), connectsTo(level.m_8055_(pos.m_121945_(direction))));
      }

      return state;
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction.m_122434_().m_122479_() ? (BlockState)state.m_61124_(property(direction), connectsTo(neighborState)) : state;
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int index = (state.m_61143_(NORTH) ? 1 : 0) | (state.m_61143_(EAST) ? 2 : 0) | (state.m_61143_(SOUTH) ? 4 : 0) | (state.m_61143_(WEST) ? 8 : 0);
      return SHAPES[index];
   }

   static {
      for (int i = 0; i < 16; i++) {
         boolean n = (i & 1) != 0;
         boolean e = (i & 2) != 0;
         boolean s = (i & 4) != 0;
         boolean w = (i & 8) != 0;
         VoxelShape shape = TOP;
         if (!n && !w) {
            shape = Shapes.m_83110_(shape, LEG_NW);
         }

         if (!n && !e) {
            shape = Shapes.m_83110_(shape, LEG_NE);
         }

         if (!s && !w) {
            shape = Shapes.m_83110_(shape, LEG_SW);
         }

         if (!s && !e) {
            shape = Shapes.m_83110_(shape, LEG_SE);
         }

         SHAPES[i] = shape;
      }
   }
}
