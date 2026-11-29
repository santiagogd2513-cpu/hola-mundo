package com.example.beautifuldecor.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AdTvBlock extends AdScreenBlock {
   public static final BooleanProperty CEILING = BooleanProperty.m_61465_("ceiling");
   private static final VoxelShape[] CEILING_SHAPES = ShapeRotator.all(
      Shapes.m_83124_(
         ModBlock.m_49796_(0.0, 2.0, 6.5, 16.0, 14.0, 9.5),
         new VoxelShape[]{ModBlock.m_49796_(2.0, 14.0, 7.0, 4.0, 16.0, 9.0), ModBlock.m_49796_(12.0, 14.0, 7.0, 14.0, 16.0, 9.0)}
      )
   );
   private final int tvWidth;
   private final int tvHeight;

   public AdTvBlock(Properties properties) {
      this(properties, 2, 1);
   }

   public AdTvBlock(Properties properties, int width, int height) {
      super(properties, Math.max(width, height));
      this.tvWidth = width;
      this.tvHeight = height;
      this.m_49959_((BlockState)this.m_49966_().m_61124_(CEILING, false));
   }

   @Override
   public int width() {
      return this.tvWidth;
   }

   @Override
   public int height() {
      return this.tvHeight;
   }

   @Override
   protected void m_7926_(Builder<Block, BlockState> builder) {
      super.m_7926_(builder);
      builder.m_61104_(new Property[]{CEILING});
   }

   @Override
   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return state.m_61143_(CEILING) ? CEILING_SHAPES[((Direction)state.m_61143_(FACING)).m_122416_()] : super.m_5940_(state, level, pos, context);
   }

   @Nullable
   @Override
   public BlockState m_5573_(BlockPlaceContext context) {
      BlockState base = super.m_5573_(context);
      if (base == null) {
         return null;
      } else if (context.m_43719_() == Direction.DOWN && this.tvHeight <= 1) {
         Direction right = ((Direction)base.m_61143_(FACING)).m_122428_();
         Level level = context.m_43725_();

         for (int px = 0; px < this.width(); px++) {
            BlockPos up = context.m_8083_().m_5484_(right, px).m_7494_();
            if (!level.m_8055_(up).m_60783_(level, up, Direction.DOWN)) {
               return null;
            }
         }

         return (BlockState)base.m_61124_(CEILING, true);
      } else {
         return (BlockState)base.m_61124_(CEILING, false);
      }
   }
}
