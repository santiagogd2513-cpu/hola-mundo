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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final IntegerProperty PX = IntegerProperty.m_61631_("px", 0, 1);
   public static final IntegerProperty PZ = IntegerProperty.m_61631_("pz", 0, 1);
   private static final VoxelShape[] FOOT_SELECT = ShapeRotator.all(ModBlock.m_49796_(0.0, 0.0, 0.0, 16.0, 10.0, 16.0));
   private static final VoxelShape[] HEAD_SELECT = ShapeRotator.all(
      Shapes.m_83110_(ModBlock.m_49796_(0.0, 0.0, 0.0, 16.0, 10.0, 16.0), ModBlock.m_49796_(0.0, 10.0, 0.0, 16.0, 16.0, 2.0))
   );
   private static final VoxelShape[] FOOT_COLLIDE = ShapeRotator.all(ModBlock.m_49796_(0.0, 0.0, 0.0, 16.0, 9.0, 16.0));
   private static final VoxelShape[] HEAD_COLLIDE = ShapeRotator.all(
      Shapes.m_83110_(ModBlock.m_49796_(0.0, 0.0, 0.0, 16.0, 9.0, 16.0), ModBlock.m_49796_(0.0, 9.0, 0.0, 16.0, 15.0, 2.0))
   );

   public DoubleBedBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(PX, 0)).m_61124_(PZ, 0)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, PX, PZ});
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      VoxelShape[] set = state.m_61143_(PZ) == 0 ? FOOT_SELECT : HEAD_SELECT;
      return set[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      VoxelShape[] set = state.m_61143_(PZ) == 0 ? FOOT_COLLIDE : HEAD_COLLIDE;
      return set[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   private static BlockPos partPos(BlockPos origin, Direction facing, int px, int pz) {
      return origin.m_5484_(facing.m_122427_(), px).m_5484_(facing, pz);
   }

   public BlockPos originOf(BlockPos pos, BlockState state) {
      Direction facing = (Direction)state.m_61143_(FACING);
      return pos.m_5484_(facing.m_122428_(), (Integer)state.m_61143_(PX)).m_5484_(facing.m_122424_(), (Integer)state.m_61143_(PZ));
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      Direction facing = context.m_8125_();
      BlockPos origin = context.m_8083_();
      Level level = context.m_43725_();

      for (int px = 0; px < 2; px++) {
         for (int pz = 0; pz < 2; pz++) {
            BlockPos p = partPos(origin, facing, px, pz);
            if (level.m_151570_(p) || !level.m_8055_(p).m_60629_(context)) {
               return null;
            }
         }
      }

      return (BlockState)((BlockState)((BlockState)this.m_49966_().m_61124_(FACING, facing)).m_61124_(PX, 0)).m_61124_(PZ, 0);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.f_46443_) {
         Direction facing = (Direction)state.m_61143_(FACING);

         for (int px = 0; px < 2; px++) {
            for (int pz = 0; pz < 2; pz++) {
               if (px != 0 || pz != 0) {
                  level.m_7731_(partPos(pos, facing, px, pz), (BlockState)((BlockState)state.m_61124_(PX, px)).m_61124_(PZ, pz), 3);
               }
            }
         }
      }
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (player.m_6144_()) {
         return InteractionResult.PASS;
      } else {
         if (!level.f_46443_ && level.m_45976_(SeatEntity.class, new AABB(pos)).isEmpty()) {
            SeatEntity seat = new SeatEntity(level, pos, 0.5);
            level.m_7967_(seat);
            player.m_20329_(seat);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && !player.m_7500_() && ((Integer)state.m_61143_(PX) != 0 || (Integer)state.m_61143_(PZ) != 0)) {
         BlockPos origin = this.originOf(pos, state);
         BlockState originState = level.m_8055_(origin);
         if (originState.m_60713_(this)) {
            Block.m_49881_(originState, level, origin, null, player, player.m_21205_());
         }
      }

      super.m_5707_(level, pos, state, player);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.m_60713_(newState.m_60734_())) {
         Direction facing = (Direction)state.m_61143_(FACING);
         BlockPos origin = this.originOf(pos, state);

         for (int px = 0; px < 2; px++) {
            for (int pz = 0; pz < 2; pz++) {
               BlockPos p = partPos(origin, facing, px, pz);
               if (!p.equals(pos)) {
                  BlockState s = level.m_8055_(p);
                  if (s.m_60713_(this) && s.m_61143_(FACING) == facing && (Integer)s.m_61143_(PX) == px && (Integer)s.m_61143_(PZ) == pz) {
                     level.m_7471_(p, false);
                  }
               }
            }
         }
      }

      super.m_6810_(state, level, pos, newState, isMoving);
   }
}
