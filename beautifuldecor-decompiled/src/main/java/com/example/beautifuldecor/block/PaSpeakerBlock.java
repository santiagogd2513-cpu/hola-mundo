package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.MicrophoneBlockEntity;
import com.example.beautifuldecor.block.entity.PaSpeakerBlockEntity;
import com.example.beautifuldecor.item.PaSpeakerItem;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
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

public class PaSpeakerBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty WALL = BooleanProperty.m_61465_("wall");
   private static final VoxelShape[] WALL_SHAPES = ShapeRotator.all(ModBlock.m_49796_(2.6, 0.0, 7.6, 13.4, 16.0, 16.0));
   private static final VoxelShape SHAPE_NS = Shapes.m_83048_(0.1625, 0.0, 0.225, 0.8375, 1.0, 0.775);
   private static final VoxelShape SHAPE_EW = Shapes.m_83048_(0.225, 0.0, 0.1625, 0.775, 1.0, 0.8375);

   public PaSpeakerBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(WALL, Boolean.FALSE));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, WALL});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      Direction face = context.m_43719_();
      return face.m_122434_().m_122479_()
         ? (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, face)).m_61124_(WALL, Boolean.TRUE)
         : (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_())).m_61124_(WALL, Boolean.FALSE);
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if ((Boolean)state.m_61143_(WALL)) {
         return WALL_SHAPES[((Direction)state.m_61143_(FACING)).m_122416_()];
      } else {
         return ((Direction)state.m_61143_(FACING)).m_122434_() == Axis.Z ? SHAPE_NS : SHAPE_EW;
      }
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new PaSpeakerBlockEntity(pos, state);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.m_6402_(level, pos, state, placer, stack);
      if (!level.f_46443_) {
         Player player = placer instanceof Player p ? p : null;
         BlockPos mic = PaSpeakerItem.getLink(stack);
         if (mic == null) {
            tell(player, Component.m_237115_("message.beautifuldecor.pa.speaker_unlinked"));
         } else if (!(level.m_46749_(mic) && level.m_7702_(mic) instanceof MicrophoneBlockEntity micBe)) {
            tell(player, Component.m_237115_("message.beautifuldecor.pa.mic_missing"));
         } else if (!micBe.addSpeaker(pos)) {
            tell(player, Component.m_237110_("message.beautifuldecor.pa.mic_full", new Object[]{16}));
         } else {
            if (level.m_7702_(pos) instanceof PaSpeakerBlockEntity be) {
               be.setMicrophone(mic);
            }

            tell(player, Component.m_237110_("message.beautifuldecor.pa.speaker_linked", new Object[]{micBe.getSpeakerCount(), 16}));
         }
      }
   }

   private static void tell(@Nullable Player player, Component message) {
      if (player != null) {
         player.m_5661_(message, true);
      }
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (player.m_21120_(hand).m_41720_() instanceof PaSpeakerItem) {
         return InteractionResult.PASS;
      } else {
         if (!level.f_46443_ && level.m_7702_(pos) instanceof PaSpeakerBlockEntity be) {
            BlockPos mic = be.getMicrophone();
            if (mic != null) {
               player.m_5661_(
                  Component.m_237110_("message.beautifuldecor.pa.speaker_status", new Object[]{mic.m_123341_(), mic.m_123342_(), mic.m_123343_()}), true
               );
            } else {
               player.m_5661_(Component.m_237115_("message.beautifuldecor.pa.speaker_unlinked"), true);
            }
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.m_60713_(newState.m_60734_()) && !level.f_46443_ && level.m_7702_(pos) instanceof PaSpeakerBlockEntity be) {
         BlockPos mic = be.getMicrophone();
         if (mic != null && level.m_46749_(mic) && level.m_7702_(mic) instanceof MicrophoneBlockEntity micBe) {
            micBe.removeSpeaker(pos);
         }
      }

      super.m_6810_(state, level, pos, newState, moving);
   }
}
