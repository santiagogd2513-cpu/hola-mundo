package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LaptopBlock extends ModBlock {
   public static final BooleanProperty OPEN = BooleanProperty.m_61465_("open");
   private static final VoxelShape CLOSED_SHAPE = Shapes.m_83048_(0.0625, 0.0, 0.0625, 0.9375, 0.25, 0.9375);
   private static final VoxelShape OPEN_SHAPE = Shapes.m_83048_(0.0625, 0.0, 0.0625, 0.9375, 0.9375, 0.9375);

   public LaptopBlock(Properties properties) {
      super(properties, CLOSED_SHAPE);
      this.m_49959_((BlockState)this.m_49966_().m_61124_(OPEN, false));
   }

   @Override
   protected void m_7926_(Builder<Block, BlockState> builder) {
      super.m_7926_(builder);
      builder.m_61104_(new Property[]{OPEN});
   }

   @Override
   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return state.m_61143_(OPEN) ? OPEN_SHAPE : CLOSED_SHAPE;
   }

   @Override
   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.m_5940_(state, level, pos, context);
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else {
         if (!level.f_46443_) {
            level.m_7731_(pos, (BlockState)state.m_61122_(OPEN), 3);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }
}
