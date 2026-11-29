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
   public static final BooleanProperty NORTH = BlockStateProperties.f_61368_;
   public static final BooleanProperty EAST = BlockStateProperties.f_61369_;
   public static final BooleanProperty SOUTH = BlockStateProperties.f_61370_;
   public static final BooleanProperty WEST = BlockStateProperties.f_61371_;
   public static final BooleanProperty UP = BlockStateProperties.f_61366_;
   public static final BooleanProperty DOWN = BlockStateProperties.f_61367_;
   private static final Map<Direction, BooleanProperty> PROPERTIES = new EnumMap<>(Direction.class);
   private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Direction.class);
   private static final VoxelShape CORE = Block.m_49796_(4.0, 4.0, 4.0, 12.0, 12.0, 12.0);

   public PipeBlock(Properties properties) {
      super(properties);
      BlockState state = (BlockState)this.f_49792_.m_61090_();

      for (BooleanProperty property : PROPERTIES.values()) {
         state = (BlockState)state.m_61124_(property, false);
      }

      this.m_49959_(state);
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{NORTH, EAST, SOUTH, WEST, UP, DOWN});
   }

   private static boolean canConnect(BlockState neighbor) {
      return neighbor.m_60734_() instanceof PipeBlock;
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      BlockGetter level = context.m_43725_();
      BlockPos pos = context.m_8083_();
      BlockState state = this.m_49966_();

      for (Direction direction : Direction.values()) {
         state = (BlockState)state.m_61124_((Property)PROPERTIES.get(direction), canConnect(level.m_8055_(pos.m_121945_(direction))));
      }

      return state;
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return (BlockState)state.m_61124_((Property)PROPERTIES.get(direction), canConnect(neighborState));
   }

   private VoxelShape shapeFor(BlockState state) {
      VoxelShape shape = CORE;

      for (Direction direction : Direction.values()) {
         if ((Boolean)state.m_61143_((Property)PROPERTIES.get(direction))) {
            shape = Shapes.m_83110_(shape, ARMS.get(direction));
         }
      }

      return shape;
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeFor(state);
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeFor(state);
   }

   public boolean m_7420_(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   static {
      PROPERTIES.put(Direction.NORTH, NORTH);
      PROPERTIES.put(Direction.EAST, EAST);
      PROPERTIES.put(Direction.SOUTH, SOUTH);
      PROPERTIES.put(Direction.WEST, WEST);
      PROPERTIES.put(Direction.UP, UP);
      PROPERTIES.put(Direction.DOWN, DOWN);
      ARMS.put(Direction.NORTH, Block.m_49796_(4.0, 4.0, 0.0, 12.0, 12.0, 4.0));
      ARMS.put(Direction.SOUTH, Block.m_49796_(4.0, 4.0, 12.0, 12.0, 12.0, 16.0));
      ARMS.put(Direction.WEST, Block.m_49796_(0.0, 4.0, 4.0, 4.0, 12.0, 12.0));
      ARMS.put(Direction.EAST, Block.m_49796_(12.0, 4.0, 4.0, 16.0, 12.0, 12.0));
      ARMS.put(Direction.UP, Block.m_49796_(4.0, 12.0, 4.0, 12.0, 16.0, 12.0));
      ARMS.put(Direction.DOWN, Block.m_49796_(4.0, 0.0, 4.0, 12.0, 4.0, 12.0));
   }
}
