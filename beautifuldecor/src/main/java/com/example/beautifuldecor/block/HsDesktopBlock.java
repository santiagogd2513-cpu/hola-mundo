package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HsDesktopBlock extends ShapedFacingBlock {
   public static final BooleanProperty ON = BooleanProperty.create("on");
   private static final VoxelShape NORTH_SHAPE = Shapes.or(
      ModBlock.box(0.5, 3.0, 7.0, 11.5, 13.0, 8.6),
      new VoxelShape[]{
         ModBlock.box(3.0, 0.0, 5.5, 9.0, 3.0, 9.5),
         ModBlock.box(1.5, 0.0, 1.0, 9.5, 1.0, 5.0),
         ModBlock.box(10.0, 0.0, 2.0, 12.0, 1.0, 5.0),
         ModBlock.box(12.5, 0.0, 3.0, 15.5, 12.0, 15.0)
      }
   );

   public HsDesktopBlock(Properties properties) {
      this(properties, NORTH_SHAPE);
   }

   public HsDesktopBlock(Properties properties, VoxelShape northShape) {
      super(properties, northShape);
      this.registerDefaultState((BlockState)this.defaultBlockState().setValue(ON, Boolean.FALSE));
   }

   public static VoxelShape variantShape(String id) {
      return switch (id) {
         case "hs_desktop_retro" -> Shapes.or(
            ModBlock.box(11.5, 0.0, 2.0, 15.5, 13.0, 14.0),
            new VoxelShape[]{
               ModBlock.box(0.5, 1.5, 4.0, 10.5, 11.5, 7.0),
               ModBlock.box(2.0, 1.5, 7.0, 9.0, 10.0, 13.0),
               ModBlock.box(3.0, 0.0, 7.0, 8.0, 1.5, 12.0),
               ModBlock.box(1.0, 0.0, 0.5, 9.0, 1.0, 3.5)
            }
         );
         case "hs_desktop_compact" -> Shapes.or(
            ModBlock.box(2.5, 0.0, 4.0, 11.5, 14.0, 12.5),
            new VoxelShape[]{ModBlock.box(3.5, 8.0, 12.5, 10.5, 13.0, 14.5), ModBlock.box(1.5, 0.0, 0.5, 10.5, 1.0, 3.5)}
         );
         case "hs_desktop_amber" -> Shapes.or(
            ModBlock.box(0.5, 0.0, 3.5, 15.5, 4.0, 13.5),
            new VoxelShape[]{ModBlock.box(2.0, 4.0, 6.5, 12.0, 12.0, 13.0), ModBlock.box(2.0, 0.0, 0.3, 13.0, 1.4, 3.3)}
         );
         case "hs_desktop_slim" -> Shapes.or(
            ModBlock.box(1.0, 3.5, 6.8, 15.0, 13.5, 7.8),
            new VoxelShape[]{ModBlock.box(5.5, 0.0, 5.5, 10.5, 3.5, 9.5), ModBlock.box(3.5, 0.0, 1.5, 12.5, 0.6, 4.5)}
         );
         case "hs_desktop_gaming" -> Shapes.or(
            ModBlock.box(10.5, 0.0, 2.0, 15.5, 14.0, 14.0),
            new VoxelShape[]{
               ModBlock.box(0.0, 4.0, 7.5, 10.0, 12.5, 8.5),
               ModBlock.box(2.5, 0.0, 6.5, 7.5, 4.0, 10.0),
               ModBlock.box(0.0, 0.0, 0.0, 10.4, 1.2, 5.5)
            }
         );
         case "hs_desktop_dual" -> Shapes.or(
            ModBlock.box(0.3, 4.5, 7.5, 15.7, 12.5, 8.5),
            new VoxelShape[]{
               ModBlock.box(2.0, 0.0, 6.5, 6.0, 4.5, 9.5),
               ModBlock.box(10.0, 0.0, 6.5, 14.0, 4.5, 9.5),
               ModBlock.box(6.5, 0.0, 9.5, 9.5, 3.0, 12.5),
               ModBlock.box(3.0, 0.0, 1.2, 12.0, 0.6, 4.2)
            }
         );
         default -> NORTH_SHAPE;
      };
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{ON});
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else {
         if (!level.isClientSide) {
            boolean on = !(Boolean)state.getValue(ON);
            level.setBlock(pos, (BlockState)state.setValue(ON, on), 3);
            level.playSound(null, pos, on ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.35F, on ? 1.6F : 1.3F);
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }
}
