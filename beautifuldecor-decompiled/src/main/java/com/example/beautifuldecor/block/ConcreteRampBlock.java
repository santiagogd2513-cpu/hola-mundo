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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   private static final VoxelShape SHAPE_NORTH = makeRampShape(Direction.NORTH);
   private static final VoxelShape SHAPE_SOUTH = makeRampShape(Direction.SOUTH);
   private static final VoxelShape SHAPE_EAST = makeRampShape(Direction.EAST);
   private static final VoxelShape SHAPE_WEST = makeRampShape(Direction.WEST);

   public ConcreteRampBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   private static VoxelShape makeRampShape(Direction facing) {
      VoxelShape shape = Shapes.m_83040_();

      for (int i = 0; i < 8; i++) {
         double h = (i + 1) / 8.0;
         double a = i / 8.0;
         double b = (i + 1) / 8.0;

         shape = Shapes.m_83110_(shape, switch (facing) {
            case NORTH -> Shapes.m_83048_(0.0, 0.0, 1.0 - b, 1.0, h, 1.0 - a);
            case SOUTH -> Shapes.m_83048_(0.0, 0.0, a, 1.0, h, b);
            case WEST -> Shapes.m_83048_(1.0 - b, 0.0, 0.0, 1.0 - a, h, 1.0);
            default -> Shapes.m_83048_(a, 0.0, 0.0, b, h, 1.0);
         });
      }

      return shape;
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_());
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor((Direction)state.m_61143_(FACING));
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor((Direction)state.m_61143_(FACING));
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
