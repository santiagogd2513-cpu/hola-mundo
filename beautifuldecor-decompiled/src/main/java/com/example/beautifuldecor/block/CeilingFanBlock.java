package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

public class CeilingFanBlock extends Block {
   public static final BooleanProperty ON = BooleanProperty.m_61465_("on");
   private static final VoxelShape SHAPE = Shapes.m_83124_(
      ModBlock.m_49796_(0.5, 11.0, 0.5, 15.5, 11.8, 15.5),
      new VoxelShape[]{ModBlock.m_49796_(5.5, 9.5, 5.5, 10.5, 12.4, 10.5), ModBlock.m_49796_(7.0, 12.4, 7.0, 9.0, 16.0, 9.0)}
   );

   public CeilingFanBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(ON, false));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{ON});
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.m_83040_();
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
