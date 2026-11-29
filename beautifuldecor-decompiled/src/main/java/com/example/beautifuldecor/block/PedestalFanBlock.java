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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty ON = BooleanProperty.m_61465_("on");
   private static final VoxelShape[] LOWER = ShapeRotator.all(
      Shapes.m_83110_(ModBlock.m_49796_(3.0, 0.0, 3.0, 13.0, 1.8, 13.0), ModBlock.m_49796_(7.0, 0.0, 7.0, 9.0, 16.0, 9.0))
   );
   private static final VoxelShape[] UPPER = ShapeRotator.all(
      Shapes.m_83110_(ModBlock.m_49796_(7.0, 0.0, 7.0, 9.0, 6.2, 9.0), ModBlock.m_49796_(2.0, 2.5, 6.2, 14.0, 14.5, 10.0))
   );

   public PedestalFanBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(ON, false))
            .m_61124_(TallHalves.HALF, DoubleBlockHalf.LOWER)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, TallHalves.HALF, ON});
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      return !TallHalves.canPlace(context) ? null : (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      TallHalves.placeUpper(level, pos, state);
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (TallHalves.towardsPartner(state, direction)) {
         return TallHalves.isPartner(state, neighborState)
            ? (BlockState)((BlockState)state.m_61124_(FACING, (Direction)neighborState.m_61143_(FACING))).m_61124_(ON, (Boolean)neighborState.m_61143_(ON))
            : Blocks.f_50016_.m_49966_();
      } else {
         return super.m_7417_(state, direction, neighborState, level, pos, neighborPos);
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      TallHalves.preventCreativeDrop(level, pos, state, player);
      super.m_5707_(level, pos, state, player);
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int index = ((Direction)state.m_61143_(FACING)).m_122416_();
      return state.m_61143_(TallHalves.HALF) == DoubleBlockHalf.LOWER ? LOWER[index] : UPPER[index];
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      boolean on = !(Boolean)state.m_61143_(ON);
      if (!level.f_46443_) {
         level.m_7731_(pos, (BlockState)state.m_61124_(ON, on), 3);
         level.m_5594_(null, pos, SoundEvents.f_12088_, SoundSource.BLOCKS, 0.6F, on ? 1.2F : 1.0F);
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }
}
