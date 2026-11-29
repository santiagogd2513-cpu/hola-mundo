package com.example.beautifuldecor.block;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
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

public class PipeBlock extends Block {
   public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
   public static final BooleanProperty EAST = BlockStateProperties.EAST;
   public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
   public static final BooleanProperty WEST = BlockStateProperties.WEST;
   public static final BooleanProperty UP = BlockStateProperties.UP;
   public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
   private static final Map<Direction, BooleanProperty> PROPERTIES = new EnumMap<>(Direction.class);
   private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Direction.class);
   private static final VoxelShape CORE = Block.box(4.0, 4.0, 4.0, 12.0, 12.0, 12.0);

   public PipeBlock(Properties properties) {
      super(properties);
      BlockState state = (BlockState)this.stateDefinition.any();

      for (BooleanProperty property : PROPERTIES.values()) {
         state = (BlockState)state.setValue(property, false);
      }

      this.registerDefaultState(state);
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{NORTH, EAST, SOUTH, WEST, UP, DOWN});
   }

   private static boolean canConnect(BlockState neighbor) {
      return neighbor.getBlock() instanceof PipeBlock;
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockGetter level = context.getLevel();
      BlockPos pos = context.getClickedPos();
      BlockState state = this.defaultBlockState();

      for (Direction direction : Direction.values()) {
         state = (BlockState)state.setValue((Property)PROPERTIES.get(direction), canConnect(level.getBlockState(pos.relative(direction))));
      }

      return state;
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return (BlockState)state.setValue((Property)PROPERTIES.get(direction), canConnect(neighborState));
   }

   private VoxelShape shapeFor(BlockState state) {
      VoxelShape shape = CORE;

      for (Direction direction : Direction.values()) {
         if ((Boolean)state.getValue((Property)PROPERTIES.get(direction))) {
            shape = Shapes.or(shape, ARMS.get(direction));
         }
      }

      return shape;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeFor(state);
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeFor(state);
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   static {
      PROPERTIES.put(Direction.NORTH, NORTH);
      PROPERTIES.put(Direction.EAST, EAST);
      PROPERTIES.put(Direction.SOUTH, SOUTH);
      PROPERTIES.put(Direction.WEST, WEST);
      PROPERTIES.put(Direction.UP, UP);
      PROPERTIES.put(Direction.DOWN, DOWN);
      ARMS.put(Direction.NORTH, Block.box(4.0, 4.0, 0.0, 12.0, 12.0, 4.0));
      ARMS.put(Direction.SOUTH, Block.box(4.0, 4.0, 12.0, 12.0, 12.0, 16.0));
      ARMS.put(Direction.WEST, Block.box(0.0, 4.0, 4.0, 4.0, 12.0, 12.0));
      ARMS.put(Direction.EAST, Block.box(12.0, 4.0, 4.0, 16.0, 12.0, 12.0));
      ARMS.put(Direction.UP, Block.box(4.0, 12.0, 4.0, 12.0, 16.0, 12.0));
      ARMS.put(Direction.DOWN, Block.box(4.0, 0.0, 4.0, 12.0, 4.0, 12.0));
   }
}
