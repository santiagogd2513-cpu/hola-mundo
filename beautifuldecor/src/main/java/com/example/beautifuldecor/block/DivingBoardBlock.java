package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DivingBoardBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   private static final VoxelShape NORTH_SHAPE = Shapes.or(
      Shapes.box(0.1875, 0.6875, 0.0625, 0.8125, 0.8125, 0.9375),
      new VoxelShape[]{
         Shapes.box(0.25, 0.0, 0.6875, 0.375, 0.6875, 0.9375),
         Shapes.box(0.625, 0.0, 0.6875, 0.75, 0.6875, 0.9375),
         Shapes.box(0.25, 0.3125, 0.6875, 0.75, 0.4375, 0.9375)
      }
   );
   private static final VoxelShape SOUTH_SHAPE = Shapes.or(
      Shapes.box(0.1875, 0.6875, 0.0625, 0.8125, 0.8125, 0.9375),
      new VoxelShape[]{
         Shapes.box(0.25, 0.0, 0.0625, 0.375, 0.6875, 0.3125),
         Shapes.box(0.625, 0.0, 0.0625, 0.75, 0.6875, 0.3125),
         Shapes.box(0.25, 0.3125, 0.0625, 0.75, 0.4375, 0.3125)
      }
   );
   private static final VoxelShape EAST_SHAPE = Shapes.or(
      Shapes.box(0.0625, 0.6875, 0.1875, 0.9375, 0.8125, 0.8125),
      new VoxelShape[]{
         Shapes.box(0.0625, 0.0, 0.25, 0.3125, 0.6875, 0.375),
         Shapes.box(0.0625, 0.0, 0.625, 0.3125, 0.6875, 0.75),
         Shapes.box(0.0625, 0.3125, 0.25, 0.3125, 0.4375, 0.75)
      }
   );
   private static final VoxelShape WEST_SHAPE = Shapes.or(
      Shapes.box(0.0625, 0.6875, 0.1875, 0.9375, 0.8125, 0.8125),
      new VoxelShape[]{
         Shapes.box(0.6875, 0.0, 0.25, 0.9375, 0.6875, 0.375),
         Shapes.box(0.6875, 0.0, 0.625, 0.9375, 0.6875, 0.75),
         Shapes.box(0.6875, 0.3125, 0.25, 0.9375, 0.4375, 0.75)
      }
   );

   public DivingBoardBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return switch ((Direction)state.getValue(FACING)) {
         case NORTH -> NORTH_SHAPE;
         case SOUTH -> SOUTH_SHAPE;
         case EAST -> EAST_SHAPE;
         case WEST -> WEST_SHAPE;
         default -> Shapes.block();
      };
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.getShape(state, level, pos, context);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide) {
         Vec3 motion = player.getDeltaMovement();
         player.setDeltaMovement(motion.x, 0.95, motion.z);
         player.hurtMarked = true;
         player.displayClientMessage(Component.translatable("message.beautifuldecor.diving_board.bounce"), true);
         level.playSound(null, pos, SoundEvents.SLIME_BLOCK_HIT, SoundSource.BLOCKS, 0.7F, 1.15F);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
