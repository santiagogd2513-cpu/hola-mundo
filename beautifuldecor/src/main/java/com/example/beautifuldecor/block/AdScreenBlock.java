package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.AdScreenBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.shapes.VoxelShape;

public class AdScreenBlock extends BaseEntityBlock {
   public static final int MAX_SIZE = 12;
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PX = IntegerProperty.create("px", 0, 11);
   public static final IntegerProperty PY = IntegerProperty.create("py", 0, 11);
   private static final VoxelShape[] SHAPES = ShapeRotator.all(ModBlock.box(0.0, 0.0, 13.0, 16.0, 16.0, 16.0));
   private final int size;

   public AdScreenBlock(Properties properties, int size) {
      super(properties);
      this.size = size;
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PX, 0)).setValue(PY, 0)
      );
   }

   public int sizeBlocks() {
      return this.size;
   }

   public int width() {
      return this.size;
   }

   public int height() {
      return this.size;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PX, PY});
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getHorizontalDirection().getOpposite();
      Direction right = facing.getCounterClockWise();
      BlockPos origin = context.getClickedPos();
      Level level = context.getLevel();

      for (int px = 0; px < this.width(); px++) {
         for (int py = 0; py < this.height(); py++) {
            BlockPos p = origin.relative(right, px).above(py);
            if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced(context)) {
               return null;
            }
         }
      }

      return (BlockState)this.defaultBlockState().setValue(FACING, facing);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         Direction right = ((Direction)state.getValue(FACING)).getCounterClockWise();

         for (int px = 0; px < this.width(); px++) {
            for (int py = 0; py < this.height(); py++) {
               if (px != 0 || py != 0) {
                  level.setBlock(pos.relative(right, px).above(py), (BlockState)((BlockState)state.setValue(PX, px)).setValue(PY, py), 3);
               }
            }
         }
      }
   }

   public BlockPos originOf(BlockPos pos, BlockState state) {
      return pos.relative(((Direction)state.getValue(FACING)).getClockWise(), (Integer)state.getValue(PX)).below((Integer)state.getValue(PY));
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(PX) == 0 && state.getValue(PY) == 0 ? new AdScreenBlockEntity(pos, state) : null;
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide && level.getBlockEntity(this.originOf(pos, state)) instanceof AdScreenBlockEntity screen) {
         boolean on = screen.toggle();
         player.displayClientMessage(Component.translatable(on ? "message.beautifuldecor.ad_screen.on" : "message.beautifuldecor.ad_screen.off"), true);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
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

         for (int px = 0; px < this.width(); px++) {
            for (int py = 0; py < this.height(); py++) {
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
