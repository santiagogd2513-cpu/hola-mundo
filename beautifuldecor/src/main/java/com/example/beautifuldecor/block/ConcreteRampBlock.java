package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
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

public class ConcreteRampBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   private static final VoxelShape SHAPE_NORTH = makeRampShape(Direction.NORTH);
   private static final VoxelShape SHAPE_SOUTH = makeRampShape(Direction.SOUTH);
   private static final VoxelShape SHAPE_EAST = makeRampShape(Direction.EAST);
   private static final VoxelShape SHAPE_WEST = makeRampShape(Direction.WEST);

   public ConcreteRampBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   private static VoxelShape makeRampShape(Direction facing) {
      VoxelShape shape = Shapes.empty();

      for (int i = 0; i < 8; i++) {
         double h = (i + 1) / 8.0;
         double a = i / 8.0;
         double b = (i + 1) / 8.0;

         shape = Shapes.or(shape, switch (facing) {
            case NORTH -> Shapes.box(0.0, 0.0, 1.0 - b, 1.0, h, 1.0 - a);
            case SOUTH -> Shapes.box(0.0, 0.0, a, 1.0, h, b);
            case WEST -> Shapes.box(1.0 - b, 0.0, 0.0, 1.0 - a, h, 1.0);
            default -> Shapes.box(a, 0.0, 0.0, b, h, 1.0);
         });
      }

      return shape;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor((Direction)state.getValue(FACING));
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor((Direction)state.getValue(FACING));
   }

   private static VoxelShape shapeFor(Direction facing) {
      switch (facing) {
         case NORTH:
         default:
            return SHAPE_NORTH;
         case SOUTH:
            return SHAPE_SOUTH;
         case WEST:
            return SHAPE_WEST;
         case EAST:
            return SHAPE_EAST;
      }
   }
}
