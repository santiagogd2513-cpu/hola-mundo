package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.SecurityMonitorBlockEntity;
import com.example.beautifuldecor.client.ClientHooks;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class SecurityMonitorBlock extends BaseEntityBlock {
   public static final int WIDTH = 2;
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PX = IntegerProperty.create("px", 0, 1);
   private static final VoxelShape[] DESK_LEFT = ShapeRotator.all(
      Shapes.or(
         ModBlock.box(0.0, 2.0, 6.0, 16.0, 16.0, 10.0),
         new VoxelShape[]{ModBlock.box(0.0, 0.0, 4.0, 6.0, 2.0, 12.0), ModBlock.box(0.0, 2.0, 6.5, 2.0, 4.0, 9.5)}
      )
   );
   private static final VoxelShape[] DESK_RIGHT = ShapeRotator.all(
      Shapes.or(
         ModBlock.box(0.0, 2.0, 6.0, 16.0, 16.0, 10.0),
         new VoxelShape[]{ModBlock.box(10.0, 0.0, 4.0, 16.0, 2.0, 12.0), ModBlock.box(14.0, 2.0, 6.5, 16.0, 4.0, 9.5)}
      )
   );
   private static final VoxelShape[] WALL = ShapeRotator.all(ModBlock.box(0.0, 0.0, 14.0, 16.0, 16.0, 16.0));
   private final boolean wall;

   public SecurityMonitorBlock(Properties properties, boolean wall) {
      super(properties);
      this.wall = wall;
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PX, 0));
   }

   public boolean isWall() {
      return this.wall;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PX});
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int d = ((Direction)state.getValue(FACING)).get2DDataValue();
      if (this.wall) {
         return WALL[d];
      } else {
         return state.getValue(PX) == 0 ? DESK_LEFT[d] : DESK_RIGHT[d];
      }
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction clicked = context.getClickedFace();
      Direction facing;
      if (this.wall && clicked.getAxis().isHorizontal()) {
         facing = clicked;
      } else {
         facing = context.getHorizontalDirection().getOpposite();
      }

      BlockPos origin = context.getClickedPos();
      Direction right = facing.getCounterClockWise();
      Level level = context.getLevel();

      for (int px = 0; px < 2; px++) {
         BlockPos p = origin.relative(right, px);
         if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced(context)) {
            return null;
         }
      }

      return (BlockState)this.defaultBlockState().setValue(FACING, facing);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         Direction right = ((Direction)state.getValue(FACING)).getCounterClockWise();
         level.setBlock(pos.relative(right), (BlockState)state.setValue(PX, 1), 3);
      }
   }

   public BlockPos originOf(BlockPos pos, BlockState state) {
      return pos.relative(((Direction)state.getValue(FACING)).getClockWise(), (Integer)state.getValue(PX));
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(PX) == 0 ? new SecurityMonitorBlockEntity(pos, state) : null;
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         BlockPos origin = this.originOf(pos, state);
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openCameraListScreen(origin));
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && !player.isCreative() && (Integer)state.getValue(PX) != 0) {
         BlockPos origin = this.originOf(pos, state);
         BlockState originState = level.getBlockState(origin);
         if (originState.is(this)) {
            Block.dropResources(originState, level, origin, level.getBlockEntity(origin), player, player.getMainHandItem());
         }
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.is(newState.getBlock())) {
         BlockPos origin = this.originOf(pos, state);
         Direction right = ((Direction)state.getValue(FACING)).getCounterClockWise();

         for (int px = 0; px < 2; px++) {
            BlockPos p = origin.relative(right, px);
            if (!p.equals(pos)) {
               BlockState s = level.getBlockState(p);
               if (s.is(this) && s.getValue(FACING) == state.getValue(FACING) && (Integer)s.getValue(PX) == px) {
                  level.removeBlock(p, false);
               }
            }
         }
      }

      super.onRemove(state, level, pos, newState, isMoving);
   }
}
