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
   public static final BooleanProperty ON = BooleanProperty.create("on");
   private static final VoxelShape SHAPE = Shapes.or(
      ModBlock.box(0.5, 11.0, 0.5, 15.5, 11.8, 15.5),
      new VoxelShape[]{ModBlock.box(5.5, 9.5, 5.5, 10.5, 12.4, 10.5), ModBlock.box(7.0, 12.4, 7.0, 9.0, 16.0, 9.0)}
   );

   public CeilingFanBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(ON, false));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{ON});
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      boolean on = !(Boolean)state.getValue(ON);
      if (!level.isClientSide) {
         level.setBlock(pos, (BlockState)state.setValue(ON, on), 3);
         level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, on ? 1.2F : 1.0F);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
