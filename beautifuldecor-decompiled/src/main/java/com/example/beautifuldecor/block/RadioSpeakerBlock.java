package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.RadioSpeakerBlockEntity;
import com.example.beautifuldecor.item.RadioSpeakerItem;
import com.example.beautifuldecor.radio.RadioEntry;
import com.example.beautifuldecor.radio.RadioHub;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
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

public class RadioSpeakerBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty WALL = BooleanProperty.m_61465_("wall");
   private static final VoxelShape[] WALL_SHAPES = ShapeRotator.all(ModBlock.m_49796_(3.0, 0.0, 8.0, 13.0, 13.0, 16.0));
   private static final VoxelShape SHAPE_NS = Shapes.m_83048_(0.1875, 0.0, 0.25, 0.8125, 0.8125, 0.75);
   private static final VoxelShape SHAPE_EW = Shapes.m_83048_(0.25, 0.0, 0.1875, 0.75, 0.8125, 0.8125);

   public RadioSpeakerBlock(Properties properties) {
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
      return new RadioSpeakerBlockEntity(pos, state);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.m_6402_(level, pos, state, placer, stack);
      if (!level.f_46443_) {
         Player player = placer instanceof Player p ? p : null;
         BlockPos radio = RadioSpeakerItem.getLink(stack);
         if (radio == null) {
            tell(player, Component.m_237115_("message.beautifuldecor.radio.speaker_unlinked"));
         } else {
            ResourceLocation dim = RadioSpeakerItem.getLinkDimension(stack);
            if (dim != null && !dim.equals(level.m_46472_().m_135782_())) {
               tell(player, Component.m_237115_("message.beautifuldecor.radio.other_dimension"));
            } else {
               if (level.m_7702_(pos) instanceof RadioSpeakerBlockEntity be) {
                  be.setRadio(radio);
               }

               tell(
                  player,
                  Component.m_237110_("message.beautifuldecor.radio.speaker_ready", new Object[]{radio.m_123341_(), radio.m_123342_(), radio.m_123343_()})
               );
            }
         }
      }
   }

   private static void tell(@Nullable Player player, Component message) {
      if (player != null) {
         player.m_5661_(message, true);
      }
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (player.m_21120_(hand).m_41720_() instanceof RadioSpeakerItem) {
         return InteractionResult.PASS;
      } else {
         if (!level.f_46443_ && level.m_7702_(pos) instanceof RadioSpeakerBlockEntity be) {
            BlockPos radio = be.getRadio();
            if (radio == null) {
               player.m_5661_(Component.m_237115_("message.beautifuldecor.radio.speaker_unlinked"), true);
            } else {
               RadioEntry entry = level instanceof ServerLevel sl ? RadioHub.get(sl).find(radio) : null;
               String now = entry != null && !entry.url().isEmpty() ? entry.name() + (entry.on() ? "" : " (off)") : "-";
               player.m_5661_(
                  Component.m_237110_("message.beautifuldecor.radio.speaker_status", new Object[]{radio.m_123341_(), radio.m_123342_(), radio.m_123343_(), now}),
                  true
               );
            }
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }
}
