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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final IntegerProperty PX = IntegerProperty.m_61631_("px", 0, 1);
   private static final VoxelShape[] DESK_LEFT = ShapeRotator.all(
      Shapes.m_83124_(
         ModBlock.m_49796_(0.0, 2.0, 6.0, 16.0, 16.0, 10.0),
         new VoxelShape[]{ModBlock.m_49796_(0.0, 0.0, 4.0, 6.0, 2.0, 12.0), ModBlock.m_49796_(0.0, 2.0, 6.5, 2.0, 4.0, 9.5)}
      )
   );
   private static final VoxelShape[] DESK_RIGHT = ShapeRotator.all(
      Shapes.m_83124_(
         ModBlock.m_49796_(0.0, 2.0, 6.0, 16.0, 16.0, 10.0),
         new VoxelShape[]{ModBlock.m_49796_(10.0, 0.0, 4.0, 16.0, 2.0, 12.0), ModBlock.m_49796_(14.0, 2.0, 6.5, 16.0, 4.0, 9.5)}
      )
   );
   private static final VoxelShape[] WALL = ShapeRotator.all(ModBlock.m_49796_(0.0, 0.0, 14.0, 16.0, 16.0, 16.0));
   private final boolean wall;

   public SecurityMonitorBlock(Properties properties, boolean wall) {
      super(properties);
      this.wall = wall;
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(PX, 0));
   }

   public boolean isWall() {
      return this.wall;
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, PX});
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int d = ((Direction)state.m_61143_(FACING)).m_122416_();
      if (this.wall) {
         return WALL[d];
      } else {
         return state.m_61143_(PX) == 0 ? DESK_LEFT[d] : DESK_RIGHT[d];
      }
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      Direction clicked = context.m_43719_();
      Direction facing;
      if (this.wall && clicked.m_122434_().m_122479_()) {
         facing = clicked;
      } else {
         facing = context.m_8125_().m_122424_();
      }

      BlockPos origin = context.m_8083_();
      Direction right = facing.m_122428_();
      Level level = context.m_43725_();

      for (int px = 0; px < 2; px++) {
         BlockPos p = origin.m_5484_(right, px);
         if (level.m_151570_(p) || !level.m_8055_(p).m_60629_(context)) {
            return null;
         }
      }

      return (BlockState)this.m_49966_().m_61124_(FACING, facing);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.f_46443_) {
         Direction right = ((Direction)state.m_61143_(FACING)).m_122428_();
         level.m_7731_(pos.m_121945_(right), (BlockState)state.m_61124_(PX, 1), 3);
      }
   }

   public BlockPos originOf(BlockPos pos, BlockState state) {
      return pos.m_5484_(((Direction)state.m_61143_(FACING)).m_122427_(), (Integer)state.m_61143_(PX));
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return state.m_61143_(PX) == 0 ? new SecurityMonitorBlockEntity(pos, state) : null;
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         BlockPos origin = this.originOf(pos, state);
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openCameraListScreen(origin));
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && !player.m_7500_() && (Integer)state.m_61143_(PX) != 0) {
         BlockPos origin = this.originOf(pos, state);
         BlockState originState = level.m_8055_(origin);
         if (originState.m_60713_(this)) {
            Block.m_49881_(originState, level, origin, level.m_7702_(origin), player, player.m_21205_());
         }
      }

      super.m_5707_(level, pos, state, player);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.m_60713_(newState.m_60734_())) {
         BlockPos origin = this.originOf(pos, state);
         Direction right = ((Direction)state.m_61143_(FACING)).m_122428_();

         for (int px = 0; px < 2; px++) {
            BlockPos p = origin.m_5484_(right, px);
            if (!p.equals(pos)) {
               BlockState s = level.m_8055_(p);
               if (s.m_60713_(this) && s.m_61143_(FACING) == state.m_61143_(FACING) && (Integer)s.m_61143_(PX) == px) {
                  level.m_7471_(p, false);
               }
            }
         }
      }

      super.m_6810_(state, level, pos, newState, isMoving);
   }
}
