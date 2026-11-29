package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class NightstandBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty TOP_OPEN = BooleanProperty.m_61465_("top_open");
   public static final BooleanProperty BOTTOM_OPEN = BooleanProperty.m_61465_("bottom_open");
   private static final VoxelShape[] SHAPES = ShapeRotator.all(Shapes.m_83048_(0.03125, 0.0, 0.03125, 0.96875, 0.84375, 0.96875));

   public NightstandBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(TOP_OPEN, false))
            .m_61124_(BOTTOM_OPEN, false)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, TOP_OPEN, BOTTOM_OPEN});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      double localY = hit.m_82450_().f_82480_ - pos.m_123342_();
      BooleanProperty drawer = localY >= 0.5 ? TOP_OPEN : BOTTOM_OPEN;
      boolean open = !(Boolean)state.m_61143_(drawer);
      if (!level.f_46443_) {
         level.m_7731_(pos, (BlockState)state.m_61124_(drawer, open), 3);
         level.m_5594_(null, pos, open ? SoundEvents.f_11725_ : SoundEvents.f_11724_, SoundSource.BLOCKS, 0.6F, 1.5F);
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }
}
