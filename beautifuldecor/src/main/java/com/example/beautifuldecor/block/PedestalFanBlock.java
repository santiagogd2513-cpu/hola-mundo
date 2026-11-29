package com.example.beautifuldecor.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PedestalFanBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty ON = BooleanProperty.create("on");
   private static final VoxelShape[] LOWER = ShapeRotator.all(
      Shapes.or(ModBlock.box(3.0, 0.0, 3.0, 13.0, 1.8, 13.0), ModBlock.box(7.0, 0.0, 7.0, 9.0, 16.0, 9.0))
   );
   private static final VoxelShape[] UPPER = ShapeRotator.all(
      Shapes.or(ModBlock.box(7.0, 0.0, 7.0, 9.0, 6.2, 9.0), ModBlock.box(2.0, 2.5, 6.2, 14.0, 14.5, 10.0))
   );

   public PedestalFanBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(ON, false))
            .setValue(TallHalves.HALF, DoubleBlockHalf.LOWER)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, TallHalves.HALF, ON});
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return !TallHalves.canPlace(context) ? null : (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      TallHalves.placeUpper(level, pos, state);
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (TallHalves.towardsPartner(state, direction)) {
         return TallHalves.isPartner(state, neighborState)
            ? (BlockState)((BlockState)state.setValue(FACING, (Direction)neighborState.getValue(FACING))).setValue(ON, (Boolean)neighborState.getValue(ON))
            : Blocks.AIR.defaultBlockState();
      } else {
         return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      TallHalves.preventCreativeDrop(level, pos, state, player);
      super.playerWillDestroy(level, pos, state, player);
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int index = ((Direction)state.getValue(FACING)).get2DDataValue();
      return state.getValue(TallHalves.HALF) == DoubleBlockHalf.LOWER ? LOWER[index] : UPPER[index];
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      boolean on = !(Boolean)state.getValue(ON);
      if (!level.isClientSide) {
         level.setBlock(pos, (BlockState)state.setValue(ON, on), 3);
         level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, on ? 1.2F : 1.0F);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
