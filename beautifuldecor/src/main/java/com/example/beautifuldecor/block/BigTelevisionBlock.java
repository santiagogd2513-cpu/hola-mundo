package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.TelevisionBlockEntity;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class BigTelevisionBlock extends TelevisionBlock {
   public static final IntegerProperty PX = IntegerProperty.create("px", 0, 3);
   public static final IntegerProperty PY = IntegerProperty.create("py", 0, 1);
   private static final VoxelShape[] LOWER = ShapeRotator.all(
      Shapes.or(ModBlock.box(0.0, 0.0, 5.0, 16.0, 4.0, 10.0), ModBlock.box(0.0, 4.0, 7.0, 16.0, 16.0, 8.4))
   );
   private static final VoxelShape[] UPPER = ShapeRotator.all(ModBlock.box(0.0, 0.0, 7.0, 16.0, 16.0, 8.4));
   private final int width;
   private final int height;

   public BigTelevisionBlock(Properties properties, int width, int height) {
      super(properties, Shapes.block());
      this.width = width;
      this.height = height;
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{PX, PY});
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      VoxelShape[] set = state.getValue(PY) == 0 ? LOWER : UPPER;
      return set[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   @Nullable
   @Override
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getHorizontalDirection().getOpposite();
      Direction right = facing.getCounterClockWise();
      BlockPos origin = context.getClickedPos();
      Level level = context.getLevel();

      for (int px = 0; px < this.width; px++) {
         for (int py = 0; py < this.height; py++) {
            BlockPos p = origin.relative(right, px).above(py);
            if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced(context)) {
               return null;
            }
         }
      }

      return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(ON, false);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         Direction right = ((Direction)state.getValue(FACING)).getCounterClockWise();

         for (int px = 0; px < this.width; px++) {
            for (int py = 0; py < this.height; py++) {
               if (px != 0 || py != 0) {
                  level.setBlock(pos.relative(right, px).above(py), (BlockState)((BlockState)state.setValue(PX, px)).setValue(PY, py), 3);
               }
            }
         }
      }
   }

   public int widthBlocks() {
      return this.width;
   }

   public int heightBlocks() {
      return this.height;
   }

   public BlockPos originOf(BlockPos pos, BlockState state) {
      return pos.relative(((Direction)state.getValue(FACING)).getClockWise(), (Integer)state.getValue(PX)).below((Integer)state.getValue(PY));
   }

   @Nullable
   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(PX) == 0 && state.getValue(PY) == 0 ? new TelevisionBlockEntity(pos, state) : null;
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         BlockPos origin = this.originOf(pos, state);
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openTelevisionScreen(origin));
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public void setOnAllParts(Level level, BlockPos originPos, BlockState originState, boolean on) {
      Direction right = ((Direction)originState.getValue(FACING)).getCounterClockWise();

      for (int px = 0; px < this.width; px++) {
         for (int py = 0; py < this.height; py++) {
            BlockPos p = originPos.relative(right, px).above(py);
            BlockState s = level.getBlockState(p);
            if (s.is(this)) {
               level.setBlock(p, (BlockState)s.setValue(ON, on), 3);
            }
         }
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && !player.isCreative() && ((Integer)state.getValue(PX) != 0 || (Integer)state.getValue(PY) != 0)) {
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

         for (int px = 0; px < this.width; px++) {
            for (int py = 0; py < this.height; py++) {
               BlockPos p = origin.relative(right, px).above(py);
               if (!p.equals(pos)) {
                  BlockState s = level.getBlockState(p);
                  if (s.is(this) && s.getValue(FACING) == state.getValue(FACING) && (Integer)s.getValue(PX) == px && (Integer)s.getValue(PY) == py) {
                     level.removeBlock(p, false);
                  }
               }
            }
         }
      }

      super.onRemove(state, level, pos, newState, isMoving);
   }
}
