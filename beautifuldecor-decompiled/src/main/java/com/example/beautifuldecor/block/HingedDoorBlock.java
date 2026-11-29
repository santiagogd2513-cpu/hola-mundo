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
   public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.f_61394_;
   private final boolean metal;

   public HingedDoorBlock(Properties properties, boolean metal) {
      super(properties);
      this.metal = metal;
      this.m_49959_((BlockState)this.m_49966_().m_61124_(HINGE, DoorHingeSide.RIGHT));
   }

   @Override
   protected void m_7926_(Builder<Block, BlockState> builder) {
      super.m_7926_(builder);
      builder.m_61104_(new Property[]{HINGE});
   }

   private static Direction viewerLeft(Direction facing) {
      return facing.m_122427_();
   }

   private static Direction viewerRight(Direction facing) {
      return facing.m_122428_();
   }

   private static Direction freeEdge(Direction facing, DoorHingeSide hinge) {
      return hinge == DoorHingeSide.RIGHT ? viewerLeft(facing) : viewerRight(facing);
   }

   private boolean isDoorAt(BlockGetter level, BlockPos pos, Direction facing) {
      BlockState state = level.m_8055_(pos);
      return state.m_60713_(this) && state.m_61143_(FACING) == facing;
   }

   @Override
   public BlockState m_5573_(BlockPlaceContext context) {
      BlockState state = super.m_5573_(context);
      if (state == null) {
         return null;
      } else {
         Direction facing = (Direction)state.m_61143_(FACING);
         BlockPos pos = context.m_8083_();
         Level level = context.m_43725_();
         DoorHingeSide hinge = DoorHingeSide.RIGHT;
         if (this.isDoorAt(level, pos.m_121945_(viewerLeft(facing)), facing)) {
            hinge = DoorHingeSide.RIGHT;
         } else if (this.isDoorAt(level, pos.m_121945_(viewerRight(facing)), facing)) {
            hinge = DoorHingeSide.LEFT;
         }

         return (BlockState)state.m_61124_(HINGE, hinge);
      }
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.m_6402_(level, pos, state, placer, stack);
      if (!level.f_46443_) {
         Direction facing = (Direction)state.m_61143_(FACING);
         DoorHingeSide hinge = (DoorHingeSide)state.m_61143_(HINGE);
         Direction toPartner = freeEdge(facing, hinge);
         BlockPos partnerPos = pos.m_121945_(toPartner);
         if (this.isDoorAt(level, partnerPos, facing)) {
            BlockState partner = level.m_8055_(partnerPos);
            DoorHingeSide wanted = hinge == DoorHingeSide.RIGHT ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT;
            boolean partnerAlreadyPaired = this.isDoorAt(level, partnerPos.m_121945_(toPartner), facing);
            if (!partnerAlreadyPaired && partner.m_61143_(HINGE) != wanted) {
               level.m_7731_(partnerPos, (BlockState)partner.m_61124_(HINGE, wanted), 3);
            }
         }
      }
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_) {
         boolean open = !(Boolean)state.m_61143_(OPEN);
         level.m_7731_(pos, (BlockState)state.m_61124_(OPEN, open), 3);
         this.playToggleSound(level, pos, open);
         Direction facing = (Direction)state.m_61143_(FACING);
         DoorHingeSide hinge = (DoorHingeSide)state.m_61143_(HINGE);
         BlockPos partnerPos = pos.m_121945_(freeEdge(facing, hinge));
         if (this.isDoorAt(level, partnerPos, facing)) {
            BlockState partner = level.m_8055_(partnerPos);
            if (partner.m_61143_(HINGE) != hinge && (Boolean)partner.m_61143_(OPEN) != open) {
               level.m_7731_(partnerPos, (BlockState)partner.m_61124_(OPEN, open), 3);
            }
         }
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   private void playToggleSound(Level level, BlockPos pos, boolean open) {
      SoundEvent sound = this.metal ? (open ? SoundEvents.f_12056_ : SoundEvents.f_12055_) : (open ? SoundEvents.f_12627_ : SoundEvents.f_12626_);
      level.m_5594_(null, pos, sound, SoundSource.BLOCKS, 0.8F, 1.0F);
   }
}
