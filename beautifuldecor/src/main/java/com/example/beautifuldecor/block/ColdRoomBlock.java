package com.example.beautifuldecor.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ColdRoomBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 26);
   public static final int LIGHT_PART = 16;
   private static final int DOOR_LOWER = 1;
   private static final int DOOR_UPPER = 4;
   private static final double T = 2.0;
   private static final VoxelShape[][][] SHAPES = buildAllShapes();

   public ColdRoomBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(OPEN, Boolean.FALSE))
            .setValue(PART, 0)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, OPEN, PART});
   }

   private static VoxelShape px(double x1, double y1, double z1, double x2, double y2, double z2) {
      return Shapes.box(x1 / 16.0, y1 / 16.0, z1 / 16.0, x2 / 16.0, y2 / 16.0, z2 / 16.0);
   }

   private static VoxelShape northShape(int part, boolean doorOpen) {
      int colX = part % 3;
      int row = part / 3 % 3;
      int depth = part / 9;
      boolean floor = row == 0;
      boolean ceiling = row == 2;
      boolean left = colX == 0;
      boolean right = colX == 2;
      boolean front = depth == 0;
      boolean back = depth == 2;
      boolean door = colX == 1 && depth == 0 && row <= 1;
      double y0 = floor ? 2.0 : 0.0;
      double y1 = ceiling ? 14.0 : 16.0;
      double zf = front ? 2.0 : 0.0;
      double zb = back ? 14.0 : 16.0;
      VoxelShape shape = Shapes.empty();
      if (floor) {
         shape = Shapes.or(shape, px(0.0, 0.0, 0.0, 16.0, 2.0, 16.0));
      }

      if (ceiling) {
         shape = Shapes.or(shape, px(0.0, 14.0, 0.0, 16.0, 16.0, 16.0));
      }

      if (left) {
         shape = Shapes.or(shape, px(14.0, y0, zf, 16.0, y1, zb));
      }

      if (right) {
         shape = Shapes.or(shape, px(0.0, y0, zf, 2.0, y1, zb));
      }

      if (back) {
         shape = Shapes.or(shape, px(0.0, y0, 14.0, 16.0, y1, 16.0));
      }

      if (front && !door) {
         shape = Shapes.or(shape, px(0.0, y0, 0.0, 16.0, y1, 2.0));
      }

      if (door) {
         shape = Shapes.or(shape, px(0.0, y0, 0.0, 1.5, 16.0, 2.0));
         shape = Shapes.or(shape, px(14.5, y0, 0.0, 16.0, 16.0, 2.0));
         if (row == 1) {
            shape = Shapes.or(shape, px(1.5, 15.0, 0.0, 14.5, 16.0, 2.0));
         }

         if (!doorOpen) {
            if (row == 0) {
               shape = Shapes.or(shape, px(1.5, 2.0, 0.0, 14.5, 16.0, 3.0));
            } else {
               shape = Shapes.or(shape, px(1.5, 0.0, 0.0, 14.5, 15.0, 3.0));
            }
         }
      }

      return shape;
   }

   private static VoxelShape[][][] buildAllShapes() {
      VoxelShape[][][] all = new VoxelShape[4][27][2];

      for (int part = 0; part < 27; part++) {
         for (int open = 0; open < 2; open++) {
            VoxelShape north = northShape(part, open == 1);

            for (Direction facing : Plane.HORIZONTAL) {
               all[facing.get2DDataValue()][part][open] = ShapeRotator.rotate(north, facing);
            }
         }
      }

      return all;
   }

   private static VoxelShape shapeFor(BlockState state, boolean collision) {
      int open = collision && state.getValue(OPEN) ? 1 : 0;
      return SHAPES[((Direction)state.getValue(FACING)).get2DDataValue()][state.getValue(PART)][open];
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state, false);
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state, true);
   }

   public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
      return shapeFor(state, true);
   }

   public boolean useShapeForLightOcclusion(BlockState state) {
      return true;
   }

   private static BlockPos partPos(BlockPos origin, Direction facing, int colX, int row, int depth) {
      return origin.relative(facing.getCounterClockWise(), colX).above(row).relative(facing.getOpposite(), depth);
   }

   private static BlockPos originOf(BlockPos pos, BlockState state) {
      int part = (Integer)state.getValue(PART);
      Direction facing = (Direction)state.getValue(FACING);
      return pos.relative(facing.getClockWise(), part % 3).below(part / 3 % 3).relative(facing, part / 9);
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getHorizontalDirection().getOpposite();
      BlockPos origin = context.getClickedPos();
      Level level = context.getLevel();

      for (int part = 0; part < 27; part++) {
         BlockPos p = partPos(origin, facing, part % 3, part / 3 % 3, part / 9);
         if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced(context)) {
            return null;
         }
      }

      return (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(OPEN, Boolean.FALSE)).setValue(PART, 0);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         Direction facing = (Direction)state.getValue(FACING);

         for (int part = 1; part < 27; part++) {
            BlockPos p = partPos(pos, facing, part % 3, part / 3 % 3, part / 9);
            level.setBlock(p, (BlockState)((BlockState)state.setValue(PART, part)).setValue(OPEN, Boolean.FALSE), 3);
         }
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && !player.isCreative() && (Integer)state.getValue(PART) != 0) {
         BlockPos origin = originOf(pos, state);
         BlockState originState = level.getBlockState(origin);
         if (originState.is(this)) {
            Block.dropResources(originState, level, origin, null, player, player.getMainHandItem());
         }
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.is(newState.getBlock())) {
         Direction facing = (Direction)state.getValue(FACING);
         BlockPos origin = originOf(pos, state);

         for (int part = 0; part < 27; part++) {
            BlockPos p = partPos(origin, facing, part % 3, part / 3 % 3, part / 9);
            if (!p.equals(pos)) {
               BlockState s = level.getBlockState(p);
               if (s.is(this) && s.getValue(FACING) == facing && (Integer)s.getValue(PART) == part) {
                  level.removeBlock(p, false);
               }
            }
         }
      }

      super.onRemove(state, level, pos, newState, isMoving);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      int part = (Integer)state.getValue(PART);
      if (part != 1 && part != 4) {
         return InteractionResult.PASS;
      } else {
         if (!level.isClientSide) {
            boolean open = !(Boolean)state.getValue(OPEN);
            Direction facing = (Direction)state.getValue(FACING);
            BlockPos origin = originOf(pos, state);

            for (int doorPart : new int[]{1, 4}) {
               BlockPos p = partPos(origin, facing, doorPart % 3, doorPart / 3 % 3, doorPart / 9);
               BlockState s = level.getBlockState(p);
               if (s.is(this)) {
                  level.setBlock(p, (BlockState)s.setValue(OPEN, open), 3);
               }
            }

            level.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.8F);
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }
}
