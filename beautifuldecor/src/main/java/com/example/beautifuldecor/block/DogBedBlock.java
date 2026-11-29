package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.DogBedBlockEntity;
import com.example.beautifuldecor.entity.SeatEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DogBedBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   private static final VoxelShape SHAPE = Shapes.box(0.03125, 0.0, 0.03125, 0.96875, 0.4375, 0.96875);
   private static final double PLAYER_SIT_Y = 0.38;
   private static final double WOLF_Y = 0.4375;

   public DogBedBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new DogBedBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide ? null : createTickerHelper(type, (BlockEntityType)ModBlockEntities.DOG_BED.get(), DogBedBlock::serverTick);
   }

   private static void serverTick(Level level, BlockPos pos, BlockState state, DogBedBlockEntity be) {
      Wolf wolf = be.findSittingWolf();
      if (wolf == null) {
         if (be.getSittingWolfId() != null) {
            be.setSittingWolfId(null);
         }
      } else {
         double x = pos.getX() + 0.5;
         double y = pos.getY() + 0.4375;
         double z = pos.getZ() + 0.5;
         if (wolf.distanceToSqr(x, y, z) > 0.05) {
            wolf.setPos(x, y, z);
         }

         wolf.setDeltaMovement(0.0, 0.0, 0.0);
         wolf.getNavigation().stop();
         if (!wolf.isOrderedToSit()) {
            wolf.setOrderedToSit(true);
         }

         if (!wolf.isNoGravity()) {
            wolf.setNoGravity(true);
         }
      }
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.is(newState.getBlock())) {
         if (level.getBlockEntity(pos) instanceof DogBedBlockEntity dogBed) {
            dogBed.releaseWolf();
         }

         if (!level.isClientSide) {
            AABB box = new AABB(pos).inflate(0.6, 1.0, 0.6);

            for (SeatEntity seat : level.getEntitiesOfClass(SeatEntity.class, box)) {
               seat.releasePassengers();
               seat.discard();
            }
         }
      }

      super.onRemove(state, level, pos, newState, isMoving);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (level.getBlockEntity(pos) instanceof DogBedBlockEntity be) {
         Wolf sitting = be.findSittingWolf();
         if (sitting != null) {
            be.releaseWolf();
            level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.5F, 1.2F);
            return InteractionResult.CONSUME;
         } else {
            AABB bedBox = new AABB(pos).inflate(0.75, 1.0, 0.75);
            List<Wolf> wolves = level.getEntitiesOfClass(Wolf.class, bedBox, w -> w.isAlive() && w.isTame() && w.isOwnedBy(player) && !w.isPassenger());
            if (!wolves.isEmpty()) {
               Wolf wolf = wolves.get(0);
               if (wolf.isPassenger()) {
                  wolf.stopRiding();
               }

               wolf.getNavigation().stop();
               wolf.setDeltaMovement(0.0, 0.0, 0.0);
               wolf.setPos(pos.getX() + 0.5, pos.getY() + 0.4375, pos.getZ() + 0.5);
               wolf.setOrderedToSit(true);
               wolf.setNoGravity(true);
               float yaw = ((Direction)state.getValue(FACING)).toYRot();
               wolf.setYRot(yaw);
               wolf.setYBodyRot(yaw);
               wolf.setYHeadRot(yaw);
               be.setSittingWolfId(wolf.getUUID());
               level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1.1F);
               return InteractionResult.CONSUME;
            } else if (!player.isShiftKeyDown()) {
               SeatEntity seat = new SeatEntity(level, pos, 0.38);
               level.addFreshEntity(seat);
               player.startRiding(seat);
               return InteractionResult.CONSUME;
            } else {
               return InteractionResult.PASS;
            }
         }
      } else {
         return InteractionResult.PASS;
      }
   }
}
