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
   public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
   public static final BooleanProperty EAST = BlockStateProperties.EAST;
   public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
   public static final BooleanProperty WEST = BlockStateProperties.WEST;
   private static final VoxelShape TOP = ModBlock.box(0.0, 13.0, 0.0, 16.0, 16.0, 16.0);
   private static final VoxelShape LEG_NW = ModBlock.box(1.0, 0.0, 1.0, 3.5, 13.0, 3.5);
   private static final VoxelShape LEG_NE = ModBlock.box(12.5, 0.0, 1.0, 15.0, 13.0, 3.5);
   private static final VoxelShape LEG_SW = ModBlock.box(1.0, 0.0, 12.5, 3.5, 13.0, 15.0);
   private static final VoxelShape LEG_SE = ModBlock.box(12.5, 0.0, 12.5, 15.0, 13.0, 15.0);
   private static final VoxelShape[] SHAPES = new VoxelShape[16];

   public TableBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(NORTH, false)).setValue(EAST, false))
               .setValue(SOUTH, false))
            .setValue(WEST, false)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{NORTH, EAST, SOUTH, WEST});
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
      return neighbor.getBlock() instanceof TableBlock;
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      LevelReader level = context.getLevel();
      BlockPos pos = context.getClickedPos();
      BlockState state = this.defaultBlockState();

      for (Direction direction : Plane.HORIZONTAL) {
         state = (BlockState)state.setValue(property(direction), connectsTo(level.getBlockState(pos.relative(direction))));
      }

      return state;
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction.getAxis().isHorizontal() ? (BlockState)state.setValue(property(direction), connectsTo(neighborState)) : state;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int index = (state.getValue(NORTH) ? 1 : 0) | (state.getValue(EAST) ? 2 : 0) | (state.getValue(SOUTH) ? 4 : 0) | (state.getValue(WEST) ? 8 : 0);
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
            shape = Shapes.or(shape, LEG_NW);
         }

         if (!n && !e) {
            shape = Shapes.or(shape, LEG_NE);
         }

         if (!s && !w) {
            shape = Shapes.or(shape, LEG_SW);
         }

         if (!s && !e) {
            shape = Shapes.or(shape, LEG_SE);
         }

         SHAPES[i] = shape;
      }
   }
}
