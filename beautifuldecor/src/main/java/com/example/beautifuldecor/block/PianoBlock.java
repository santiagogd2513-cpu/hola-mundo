package com.example.beautifuldecor.block;

import com.example.beautifuldecor.init.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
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

public class PianoBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PX = IntegerProperty.create("px", 0, 1);
   public static final IntegerProperty NOTE = IntegerProperty.create("note", 0, 6);
   private static final VoxelShape[] SHAPES = ShapeRotator.all(ModBlock.box(0.0, 0.0, 2.0, 16.0, 10.0, 16.0));

   public PianoBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PX, 0)).setValue(NOTE, 0)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PX, NOTE});
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   private static BlockPos rightPos(BlockPos origin, Direction facing) {
      return origin.relative(facing.getCounterClockWise());
   }

   private static BlockPos originOf(BlockPos pos, BlockState state) {
      return state.getValue(PX) == 0 ? pos : pos.relative(((Direction)state.getValue(FACING)).getClockWise());
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getHorizontalDirection().getOpposite();
      Level level = context.getLevel();
      BlockPos right = rightPos(context.getClickedPos(), facing);
      return !level.isOutsideBuildHeight(right) && level.getBlockState(right).canBeReplaced(context)
         ? (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(PX, 0)).setValue(NOTE, 0)
         : null;
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         level.setBlock(rightPos(pos, (Direction)state.getValue(FACING)), (BlockState)((BlockState)state.setValue(PX, 1)).setValue(NOTE, 0), 3);
      }
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide) {
         BlockPos origin = originOf(pos, state);
         BlockState originState = level.getBlockState(origin);
         if (!originState.is(this)) {
            return InteractionResult.PASS;
         }

         int note = (Integer)originState.getValue(NOTE);
         level.playSound(null, pos, (SoundEvent)ModSounds.PIANO_NOTES.get(note).get(), SoundSource.BLOCKS, 2.0F, 1.0F);
         if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 0, note / 6.0, 0.0, 0.0, 1.0);
         }

         level.setBlock(origin, (BlockState)originState.setValue(NOTE, (note + 1) % 7), 18);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && !player.isCreative() && (Integer)state.getValue(PX) == 1) {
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
         BlockPos other = state.getValue(PX) == 0 ? rightPos(origin, facing) : origin;
         BlockState s = level.getBlockState(other);
         if (s.is(this) && s.getValue(FACING) == facing && s.getValue(PX) != state.getValue(PX)) {
            level.removeBlock(other, false);
         }
      }

      super.onRemove(state, level, pos, newState, isMoving);
   }
}
