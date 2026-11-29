package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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

public class WiiConsoleBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PHASE = IntegerProperty.create("phase", 0, 2);
   private static final VoxelShape NORTH_SOUTH_SHAPE = Shapes.or(
      Shapes.box(0.0625, 0.0625, 0.1875, 0.9375, 0.328125, 0.8125),
      new VoxelShape[]{
         Shapes.box(0.125, 0.0, 0.21875, 0.25, 0.0625, 0.3125),
         Shapes.box(0.75, 0.0, 0.21875, 0.875, 0.0625, 0.3125),
         Shapes.box(0.125, 0.0, 0.6875, 0.25, 0.0625, 0.78125),
         Shapes.box(0.75, 0.0, 0.6875, 0.875, 0.0625, 0.78125)
      }
   );
   private static final VoxelShape EAST_WEST_SHAPE = Shapes.or(
      Shapes.box(0.1875, 0.0625, 0.0625, 0.8125, 0.328125, 0.9375),
      new VoxelShape[]{
         Shapes.box(0.21875, 0.0, 0.125, 0.3125, 0.0625, 0.25),
         Shapes.box(0.21875, 0.0, 0.75, 0.3125, 0.0625, 0.875),
         Shapes.box(0.6875, 0.0, 0.125, 0.78125, 0.0625, 0.25),
         Shapes.box(0.6875, 0.0, 0.75, 0.78125, 0.0625, 0.875)
      }
   );

   public WiiConsoleBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PHASE, 0));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PHASE});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return ((Direction)state.getValue(FACING)).getAxis() == Axis.Z ? NORTH_SOUTH_SHAPE : EAST_WEST_SHAPE;
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide) {
         level.setBlock(pos, (BlockState)state.setValue(PHASE, 2), 3);
         level.scheduleTick(pos, this, 12);
         level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.55F, 0.85F);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      int phase = (Integer)state.getValue(PHASE);
      if (phase == 2) {
         level.setBlock(pos, (BlockState)state.setValue(PHASE, 1), 3);
         level.scheduleTick(pos, this, 10);
      } else if (phase == 1) {
         level.setBlock(pos, (BlockState)state.setValue(PHASE, 0), 3);
         level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.25F, 1.35F);
      }
   }
}
