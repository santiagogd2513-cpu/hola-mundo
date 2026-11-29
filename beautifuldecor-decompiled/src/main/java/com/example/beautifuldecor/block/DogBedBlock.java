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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.03125, 0.0, 0.03125, 0.96875, 0.4375, 0.96875);
   private static final double PLAYER_SIT_Y = 0.38;
   private static final double WOLF_Y = 0.4375;

   public DogBedBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new DogBedBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return level.f_46443_ ? null : m_152132_(type, (BlockEntityType)ModBlockEntities.DOG_BED.get(), DogBedBlock::serverTick);
   }

   private static void serverTick(Level level, BlockPos pos, BlockState state, DogBedBlockEntity be) {
      Wolf wolf = be.findSittingWolf();
      if (wolf == null) {
         if (be.getSittingWolfId() != null) {
            be.setSittingWolfId(null);
         }
      } else {
         double x = pos.m_123341_() + 0.5;
         double y = pos.m_123342_() + 0.4375;
         double z = pos.m_123343_() + 0.5;
         if (wolf.m_20275_(x, y, z) > 0.05) {
            wolf.m_6034_(x, y, z);
         }

         wolf.m_20334_(0.0, 0.0, 0.0);
         wolf.m_21573_().m_26573_();
         if (!wolf.m_21827_()) {
            wolf.m_21839_(true);
         }

         if (!wolf.m_20068_()) {
            wolf.m_20242_(true);
         }
      }
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.m_60713_(newState.m_60734_())) {
         if (level.m_7702_(pos) instanceof DogBedBlockEntity dogBed) {
            dogBed.releaseWolf();
         }

         if (!level.f_46443_) {
            AABB box = new AABB(pos).m_82377_(0.6, 1.0, 0.6);

            for (SeatEntity seat : level.m_45976_(SeatEntity.class, box)) {
               seat.releasePassengers();
               seat.m_146870_();
            }
         }
      }

      super.m_6810_(state, level, pos, newState, isMoving);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else if (level.m_7702_(pos) instanceof DogBedBlockEntity be) {
         Wolf sitting = be.findSittingWolf();
         if (sitting != null) {
            be.releaseWolf();
            level.m_5594_(null, pos, SoundEvents.f_12639_, SoundSource.BLOCKS, 0.5F, 1.2F);
            return InteractionResult.CONSUME;
         } else {
            AABB bedBox = new AABB(pos).m_82377_(0.75, 1.0, 0.75);
            List<Wolf> wolves = level.m_6443_(Wolf.class, bedBox, w -> w.m_6084_() && w.m_21824_() && w.m_21830_(player) && !w.m_20159_());
            if (!wolves.isEmpty()) {
               Wolf wolf = wolves.get(0);
               if (wolf.m_20159_()) {
                  wolf.m_8127_();
               }

               wolf.m_21573_().m_26573_();
               wolf.m_20334_(0.0, 0.0, 0.0);
               wolf.m_6034_(pos.m_123341_() + 0.5, pos.m_123342_() + 0.4375, pos.m_123343_() + 0.5);
               wolf.m_21839_(true);
               wolf.m_20242_(true);
               float yaw = ((Direction)state.m_61143_(FACING)).m_122435_();
               wolf.m_146922_(yaw);
               wolf.m_5618_(yaw);
               wolf.m_5616_(yaw);
               be.setSittingWolfId(wolf.m_20148_());
               level.m_5594_(null, pos, SoundEvents.f_12642_, SoundSource.BLOCKS, 0.7F, 1.1F);
               return InteractionResult.CONSUME;
            } else if (!player.m_6144_()) {
               SeatEntity seat = new SeatEntity(level, pos, 0.38);
               level.m_7967_(seat);
               player.m_20329_(seat);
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
