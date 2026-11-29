package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class HingedDoorBlock extends ToggleBlock {
   public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
   private final boolean metal;

   public HingedDoorBlock(Properties properties, boolean metal) {
      super(properties);
      this.metal = metal;
      this.registerDefaultState((BlockState)this.defaultBlockState().setValue(HINGE, DoorHingeSide.RIGHT));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{HINGE});
   }

   private static Direction viewerLeft(Direction facing) {
      return facing.getClockWise();
   }

   private static Direction viewerRight(Direction facing) {
      return facing.getCounterClockWise();
   }

   private static Direction freeEdge(Direction facing, DoorHingeSide hinge) {
      return hinge == DoorHingeSide.RIGHT ? viewerLeft(facing) : viewerRight(facing);
   }

   private boolean isDoorAt(BlockGetter level, BlockPos pos, Direction facing) {
      BlockState state = level.getBlockState(pos);
      return state.is(this) && state.getValue(FACING) == facing;
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockState state = super.getStateForPlacement(context);
      if (state == null) {
         return null;
      } else {
         Direction facing = (Direction)state.getValue(FACING);
         BlockPos pos = context.getClickedPos();
         Level level = context.getLevel();
         DoorHingeSide hinge = DoorHingeSide.RIGHT;
         if (this.isDoorAt(level, pos.relative(viewerLeft(facing)), facing)) {
            hinge = DoorHingeSide.RIGHT;
         } else if (this.isDoorAt(level, pos.relative(viewerRight(facing)), facing)) {
            hinge = DoorHingeSide.LEFT;
         }

         return (BlockState)state.setValue(HINGE, hinge);
      }
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide) {
         Direction facing = (Direction)state.getValue(FACING);
         DoorHingeSide hinge = (DoorHingeSide)state.getValue(HINGE);
         Direction toPartner = freeEdge(facing, hinge);
         BlockPos partnerPos = pos.relative(toPartner);
         if (this.isDoorAt(level, partnerPos, facing)) {
            BlockState partner = level.getBlockState(partnerPos);
            DoorHingeSide wanted = hinge == DoorHingeSide.RIGHT ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT;
            boolean partnerAlreadyPaired = this.isDoorAt(level, partnerPos.relative(toPartner), facing);
            if (!partnerAlreadyPaired && partner.getValue(HINGE) != wanted) {
               level.setBlock(partnerPos, (BlockState)partner.setValue(HINGE, wanted), 3);
            }
         }
      }
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide) {
         boolean open = !(Boolean)state.getValue(OPEN);
         level.setBlock(pos, (BlockState)state.setValue(OPEN, open), 3);
         this.playToggleSound(level, pos, open);
         Direction facing = (Direction)state.getValue(FACING);
         DoorHingeSide hinge = (DoorHingeSide)state.getValue(HINGE);
         BlockPos partnerPos = pos.relative(freeEdge(facing, hinge));
         if (this.isDoorAt(level, partnerPos, facing)) {
            BlockState partner = level.getBlockState(partnerPos);
            if (partner.getValue(HINGE) != hinge && (Boolean)partner.getValue(OPEN) != open) {
               level.setBlock(partnerPos, (BlockState)partner.setValue(OPEN, open), 3);
            }
         }
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   private void playToggleSound(Level level, BlockPos pos, boolean open) {
      SoundEvent sound = this.metal ? (open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE) : (open ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE);
      level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8F, 1.0F);
   }
}
