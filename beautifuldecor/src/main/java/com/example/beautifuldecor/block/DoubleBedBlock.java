package com.example.beautifuldecor.block;

import com.example.beautifuldecor.entity.SeatEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DoubleBedBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PX = IntegerProperty.create("px", 0, 1);
   public static final IntegerProperty PZ = IntegerProperty.create("pz", 0, 1);
   private static final VoxelShape[] FOOT_SELECT = ShapeRotator.all(ModBlock.box(0.0, 0.0, 0.0, 16.0, 10.0, 16.0));
   private static final VoxelShape[] HEAD_SELECT = ShapeRotator.all(
      Shapes.or(ModBlock.box(0.0, 0.0, 0.0, 16.0, 10.0, 16.0), ModBlock.box(0.0, 10.0, 0.0, 16.0, 16.0, 2.0))
   );
   private static final VoxelShape[] FOOT_COLLIDE = ShapeRotator.all(ModBlock.box(0.0, 0.0, 0.0, 16.0, 9.0, 16.0));
   private static final VoxelShape[] HEAD_COLLIDE = ShapeRotator.all(
      Shapes.or(ModBlock.box(0.0, 0.0, 0.0, 16.0, 9.0, 16.0), ModBlock.box(0.0, 9.0, 0.0, 16.0, 15.0, 2.0))
   );

   public DoubleBedBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PX, 0)).setValue(PZ, 0)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PX, PZ});
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      VoxelShape[] set = state.getValue(PZ) == 0 ? FOOT_SELECT : HEAD_SELECT;
      return set[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      VoxelShape[] set = state.getValue(PZ) == 0 ? FOOT_COLLIDE : HEAD_COLLIDE;
      return set[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   private static BlockPos partPos(BlockPos origin, Direction facing, int px, int pz) {
      return origin.relative(facing.getClockWise(), px).relative(facing, pz);
   }

   public BlockPos originOf(BlockPos pos, BlockState state) {
      Direction facing = (Direction)state.getValue(FACING);
      return pos.relative(facing.getCounterClockWise(), (Integer)state.getValue(PX)).relative(facing.getOpposite(), (Integer)state.getValue(PZ));
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getHorizontalDirection();
      BlockPos origin = context.getClickedPos();
      Level level = context.getLevel();

      for (int px = 0; px < 2; px++) {
         for (int pz = 0; pz < 2; pz++) {
            BlockPos p = partPos(origin, facing, px, pz);
            if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced(context)) {
               return null;
            }
         }
      }

      return (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(PX, 0)).setValue(PZ, 0);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         Direction facing = (Direction)state.getValue(FACING);

         for (int px = 0; px < 2; px++) {
            for (int pz = 0; pz < 2; pz++) {
               if (px != 0 || pz != 0) {
                  level.setBlock(partPos(pos, facing, px, pz), (BlockState)((BlockState)state.setValue(PX, px)).setValue(PZ, pz), 3);
               }
            }
         }
      }
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (player.isShiftKeyDown()) {
         return InteractionResult.PASS;
      } else {
         if (!level.isClientSide && level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) {
            SeatEntity seat = new SeatEntity(level, pos, 0.5);
            level.addFreshEntity(seat);
            player.startRiding(seat);
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && !player.isCreative() && ((Integer)state.getValue(PX) != 0 || (Integer)state.getValue(PZ) != 0)) {
         BlockPos origin = this.originOf(pos, state);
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
         BlockPos origin = this.originOf(pos, state);

         for (int px = 0; px < 2; px++) {
            for (int pz = 0; pz < 2; pz++) {
               BlockPos p = partPos(origin, facing, px, pz);
               if (!p.equals(pos)) {
                  BlockState s = level.getBlockState(p);
                  if (s.is(this) && s.getValue(FACING) == facing && (Integer)s.getValue(PX) == px && (Integer)s.getValue(PZ) == pz) {
                     level.removeBlock(p, false);
                  }
               }
            }
         }
      }

      super.onRemove(state, level, pos, newState, isMoving);
   }
}
