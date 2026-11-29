package com.example.beautifuldecor.block;

import com.example.beautifuldecor.client.ClientHooks;
import com.example.beautifuldecor.item.RadioSpeakerItem;
import com.example.beautifuldecor.radio.RadioHub;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class RadioTableBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty ON = BooleanProperty.m_61465_("on");
   private static final VoxelShape SHAPE_NS = Shapes.m_83048_(0.0625, 0.0, 0.25, 0.9375, 0.5625, 0.75);
   private static final VoxelShape SHAPE_EW = Shapes.m_83048_(0.25, 0.0, 0.0625, 0.75, 0.5625, 0.9375);

   public RadioTableBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(ON, false));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, ON});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return ((Direction)state.m_61143_(FACING)).m_122434_() == Axis.Z ? SHAPE_NS : SHAPE_EW;
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      ItemStack held = player.m_21120_(hand);
      if (held.m_41720_() instanceof RadioSpeakerItem) {
         if (!level.f_46443_) {
            RadioSpeakerItem.setLink(held, pos, level.m_46472_().m_135782_());
            player.m_5661_(
               Component.m_237110_("message.beautifuldecor.radio.linked_item", new Object[]{pos.m_123341_(), pos.m_123342_(), pos.m_123343_()}), true
            );
         }

         return InteractionResult.m_19078_(level.f_46443_);
      } else {
         if (level.f_46443_) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openRadioScreen(pos));
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.m_60713_(newState.m_60734_()) && level instanceof ServerLevel sl) {
         RadioHub.get(sl).remove(sl, pos);
      }

      super.m_6810_(state, level, pos, newState, moving);
   }
}
