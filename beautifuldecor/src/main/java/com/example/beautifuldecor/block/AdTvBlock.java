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
   public static final BooleanProperty CEILING = BooleanProperty.create("ceiling");
   private static final VoxelShape[] CEILING_SHAPES = ShapeRotator.all(
      Shapes.or(
         ModBlock.box(0.0, 2.0, 6.5, 16.0, 14.0, 9.5),
         new VoxelShape[]{ModBlock.box(2.0, 14.0, 7.0, 4.0, 16.0, 9.0), ModBlock.box(12.0, 14.0, 7.0, 14.0, 16.0, 9.0)}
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
      this.registerDefaultState((BlockState)this.defaultBlockState().setValue(CEILING, false));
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
   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{CEILING});
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return state.getValue(CEILING) ? CEILING_SHAPES[((Direction)state.getValue(FACING)).get2DDataValue()] : super.getShape(state, level, pos, context);
   }

   @Nullable
   @Override
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockState base = super.getStateForPlacement(context);
      if (base == null) {
         return null;
      } else if (context.getClickedFace() == Direction.DOWN && this.tvHeight <= 1) {
         Direction right = ((Direction)base.getValue(FACING)).getCounterClockWise();
         Level level = context.getLevel();

         for (int px = 0; px < this.width(); px++) {
            BlockPos up = context.getClickedPos().relative(right, px).above();
            if (!level.getBlockState(up).isFaceSturdy(level, up, Direction.DOWN)) {
               return null;
            }
         }

         return (BlockState)base.setValue(CEILING, true);
      } else {
         return (BlockState)base.setValue(CEILING, false);
      }
   }
}
