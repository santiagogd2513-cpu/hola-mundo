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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final IntegerProperty PHASE = IntegerProperty.m_61631_("phase", 0, 2);
   private static final VoxelShape NORTH_SOUTH_SHAPE = Shapes.m_83124_(
      Shapes.m_83048_(0.0625, 0.0625, 0.1875, 0.9375, 0.328125, 0.8125),
      new VoxelShape[]{
         Shapes.m_83048_(0.125, 0.0, 0.21875, 0.25, 0.0625, 0.3125),
         Shapes.m_83048_(0.75, 0.0, 0.21875, 0.875, 0.0625, 0.3125),
         Shapes.m_83048_(0.125, 0.0, 0.6875, 0.25, 0.0625, 0.78125),
         Shapes.m_83048_(0.75, 0.0, 0.6875, 0.875, 0.0625, 0.78125)
      }
   );
   private static final VoxelShape EAST_WEST_SHAPE = Shapes.m_83124_(
      Shapes.m_83048_(0.1875, 0.0625, 0.0625, 0.8125, 0.328125, 0.9375),
      new VoxelShape[]{
         Shapes.m_83048_(0.21875, 0.0, 0.125, 0.3125, 0.0625, 0.25),
         Shapes.m_83048_(0.21875, 0.0, 0.75, 0.3125, 0.0625, 0.875),
         Shapes.m_83048_(0.6875, 0.0, 0.125, 0.78125, 0.0625, 0.25),
         Shapes.m_83048_(0.6875, 0.0, 0.75, 0.78125, 0.0625, 0.875)
      }
   );

   public WiiConsoleBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(PHASE, 0));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, PHASE});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return ((Direction)state.m_61143_(FACING)).m_122434_() == Axis.Z ? NORTH_SOUTH_SHAPE : EAST_WEST_SHAPE;
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_) {
         level.m_7731_(pos, (BlockState)state.m_61124_(PHASE, 2), 3);
         level.m_186460_(pos, this, 12);
         level.m_5594_(null, pos, SoundEvents.f_12013_, SoundSource.BLOCKS, 0.55F, 0.85F);
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   public void m_213897_(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      int phase = (Integer)state.m_61143_(PHASE);
      if (phase == 2) {
         level.m_7731_(pos, (BlockState)state.m_61124_(PHASE, 1), 3);
         level.m_186460_(pos, this, 10);
      } else if (phase == 1) {
         level.m_7731_(pos, (BlockState)state.m_61124_(PHASE, 0), 3);
         level.m_5594_(null, pos, SoundEvents.f_12088_, SoundSource.BLOCKS, 0.25F, 1.35F);
      }
   }
}
