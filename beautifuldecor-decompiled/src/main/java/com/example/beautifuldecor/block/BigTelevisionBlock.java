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
   public static final IntegerProperty PX = IntegerProperty.m_61631_("px", 0, 3);
   public static final IntegerProperty PY = IntegerProperty.m_61631_("py", 0, 1);
   private static final VoxelShape[] LOWER = ShapeRotator.all(
      Shapes.m_83110_(ModBlock.m_49796_(0.0, 0.0, 5.0, 16.0, 4.0, 10.0), ModBlock.m_49796_(0.0, 4.0, 7.0, 16.0, 16.0, 8.4))
   );
   private static final VoxelShape[] UPPER = ShapeRotator.all(ModBlock.m_49796_(0.0, 0.0, 7.0, 16.0, 16.0, 8.4));
   private final int width;
   private final int height;

   public BigTelevisionBlock(Properties properties, int width, int height) {
      super(properties, Shapes.m_83144_());
      this.width = width;
      this.height = height;
   }

   @Override
   protected void m_7926_(Builder<Block, BlockState> builder) {
      super.m_7926_(builder);
      builder.m_61104_(new Property[]{PX, PY});
   }

   @Override
   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      VoxelShape[] set = state.m_61143_(PY) == 0 ? LOWER : UPPER;
      return set[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   @Nullable
   @Override
   public BlockState m_5573_(BlockPlaceContext context) {
      Direction facing = context.m_8125_().m_122424_();
      Direction right = facing.m_122428_();
      BlockPos origin = context.m_8083_();
      Level level = context.m_43725_();

      for (int px = 0; px < this.width; px++) {
         for (int py = 0; py < this.height; py++) {
            BlockPos p = origin.m_5484_(right, px).m_6630_(py);
            if (level.m_151570_(p) || !level.m_8055_(p).m_60629_(context)) {
               return null;
            }
         }
      }

      return (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, facing)).m_61124_(ON, false);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.f_46443_) {
         Direction right = ((Direction)state.m_61143_(FACING)).m_122428_();

         for (int px = 0; px < this.width; px++) {
            for (int py = 0; py < this.height; py++) {
               if (px != 0 || py != 0) {
                  level.m_7731_(pos.m_5484_(right, px).m_6630_(py), (BlockState)((BlockState)state.m_61124_(PX, px)).m_61124_(PY, py), 3);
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
      return pos.m_5484_(((Direction)state.m_61143_(FACING)).m_122427_(), (Integer)state.m_61143_(PX)).m_6625_((Integer)state.m_61143_(PY));
   }

   @Nullable
   @Override
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return state.m_61143_(PX) == 0 && state.m_61143_(PY) == 0 ? new TelevisionBlockEntity(pos, state) : null;
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         BlockPos origin = this.originOf(pos, state);
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openTelevisionScreen(origin));
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   public void setOnAllParts(Level level, BlockPos originPos, BlockState originState, boolean on) {
      Direction right = ((Direction)originState.m_61143_(FACING)).m_122428_();

      for (int px = 0; px < this.width; px++) {
         for (int py = 0; py < this.height; py++) {
            BlockPos p = originPos.m_5484_(right, px).m_6630_(py);
            BlockState s = level.m_8055_(p);
            if (s.m_60713_(this)) {
               level.m_7731_(p, (BlockState)s.m_61124_(ON, on), 3);
            }
         }
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && !player.m_7500_() && ((Integer)state.m_61143_(PX) != 0 || (Integer)state.m_61143_(PY) != 0)) {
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

         for (int px = 0; px < this.width; px++) {
            for (int py = 0; py < this.height; py++) {
               BlockPos p = origin.m_5484_(right, px).m_6630_(py);
               if (!p.equals(pos)) {
                  BlockState s = level.m_8055_(p);
                  if (s.m_60713_(this) && s.m_61143_(FACING) == state.m_61143_(FACING) && (Integer)s.m_61143_(PX) == px && (Integer)s.m_61143_(PY) == py) {
                     level.m_7471_(p, false);
                  }
               }
            }
         }
      }

      super.m_6810_(state, level, pos, newState, isMoving);
   }
}
