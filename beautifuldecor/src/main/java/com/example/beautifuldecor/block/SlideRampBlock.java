package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SlideRampBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<SlideRampBlock.SlideShape> SHAPE = EnumProperty.create("shape", SlideRampBlock.SlideShape.class);
   private static final VoxelShape[][] SHAPES = new VoxelShape[3][4];

   public SlideRampBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(SHAPE, SlideRampBlock.SlideShape.STRAIGHT)
      );
   }

   private static VoxelShape buildShape(SlideRampBlock.SlideShape shape, Direction facing) {
      VoxelShape result = Shapes.empty();
      int turns = (facing.get2DDataValue() - Direction.NORTH.get2DDataValue() + 4) % 4;

      for (int j = 0; j < 8; j++) {
         for (int i = 0; i < 8; i++) {
            double cx = (i + 0.5) * 2.0;
            double cz = (j + 0.5) * 2.0;
            double height;
            if (shape == SlideRampBlock.SlideShape.STRAIGHT) {
               double h = 16.0 - j * 2.0;
               boolean rail = cx < 2.0 || cx > 14.0;
               height = rail ? Math.min(16.0, h + 3.0) : h;
            } else {
               double x = shape == SlideRampBlock.SlideShape.RIGHT ? cx : 16.0 - cx;
               double u = 16.0 - x;
               double w = 16.0 - cz;
               double r = Math.hypot(u, w);
               if (r >= 17.0) {
                  continue;
               }

               double h = Math.min(16.0, 1.0 + 15.0 * Math.toDegrees(Math.atan2(w, u)) / 90.0);
               boolean floor = r >= 2.0 && r < 14.0;
               height = floor ? h : Math.min(16.0, h + 3.0);
            }

            double x0 = i * 2.0 / 16.0;
            double x1 = (i + 1) * 2.0 / 16.0;
            double z0 = j * 2.0 / 16.0;
            double z1 = (j + 1) * 2.0 / 16.0;

            for (int t = 0; t < turns; t++) {
               double nx0 = 1.0 - z1;
               double nx1 = 1.0 - z0;
               double nz0 = x0;
               double nz1 = x1;
               x0 = nx0;
               x1 = nx1;
               z0 = nz0;
               z1 = nz1;
            }

            result = Shapes.or(result, Shapes.box(x0, 0.0, z0, x1, height / 16.0, z1));
         }
      }

      return result;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, SHAPE});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockState state = (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
      return computeShape(state, context.getLevel(), context.getClickedPos());
   }

   private static boolean isSlideFacing(LevelAccessor level, BlockPos pos, Direction facing) {
      BlockState other = level.getBlockState(pos);
      return other.getBlock() instanceof SlideRampBlock && other.getValue(FACING) == facing;
   }

   private static BlockState computeShape(BlockState state, LevelAccessor level, BlockPos pos) {
      Direction facing = (Direction)state.getValue(FACING);
      if (isSlideFacing(level, pos.relative(facing).above(), facing)) {
         return (BlockState)state.setValue(SHAPE, SlideRampBlock.SlideShape.STRAIGHT);
      } else {
         Direction right = facing.getClockWise();
         Direction left = facing.getCounterClockWise();
         if (isSlideFacing(level, pos.relative(right).above(), right)) {
            return (BlockState)state.setValue(SHAPE, SlideRampBlock.SlideShape.RIGHT);
         } else {
            return isSlideFacing(level, pos.relative(left).above(), left)
               ? (BlockState)state.setValue(SHAPE, SlideRampBlock.SlideShape.LEFT)
               : (BlockState)state.setValue(SHAPE, SlideRampBlock.SlideShape.STRAIGHT);
         }
      }
   }

   private static void refreshPrevious(Level level, BlockPos pos, BlockState state) {
      if (!level.isClientSide) {
         BlockPos previous = pos.relative(((Direction)state.getValue(FACING)).getOpposite()).below();
         BlockState previousState = level.getBlockState(previous);
         if (previousState.getBlock() instanceof SlideRampBlock) {
            BlockState updated = computeShape(previousState, level, previous);
            if (updated != previousState) {
               level.setBlock(previous, updated, 3);
            }
         }
      }
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
      super.onPlace(state, level, pos, oldState, moving);
      refreshPrevious(level, pos, state);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      super.onRemove(state, level, pos, newState, moving);
      if (!state.is(newState.getBlock())) {
         refreshPrevious(level, pos, state);
      }
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[((SlideRampBlock.SlideShape)state.getValue(SHAPE)).ordinal()][((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.getShape(state, level, pos, context);
   }

   static {
      for (SlideRampBlock.SlideShape shape : SlideRampBlock.SlideShape.values()) {
         for (Direction direction : Plane.HORIZONTAL) {
            SHAPES[shape.ordinal()][direction.get2DDataValue()] = buildShape(shape, direction);
         }
      }
   }

   public static enum SlideShape implements StringRepresentable {
      STRAIGHT("straight"),
      LEFT("left"),
      RIGHT("right");

      private final String name;

      private SlideShape(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
