package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.MicrophoneBlockEntity;
import com.example.beautifuldecor.block.entity.PaSpeakerBlockEntity;
import com.example.beautifuldecor.client.ClientHooks;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.item.PaSpeakerItem;
import com.example.beautifuldecor.megaphone.PaServer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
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

public class MicrophoneBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty TALKING = BooleanProperty.m_61465_("talking");
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.25, 0.0, 0.25, 0.75, 0.6875, 0.75);

   public MicrophoneBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(TALKING, Boolean.FALSE));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, TALKING});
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

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      return Block.m_49863_(level, pos.m_7495_(), Direction.UP);
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction == Direction.DOWN && !this.m_7898_(state, level, pos)
         ? Blocks.f_50016_.m_49966_()
         : super.m_7417_(state, direction, neighbor, level, pos, neighborPos);
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new MicrophoneBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return level.f_46443_ ? null : m_152132_(type, (BlockEntityType)ModBlockEntities.MICROPHONE.get(), MicrophoneBlockEntity::serverTick);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      ItemStack held = player.m_21120_(hand);
      if (held.m_41720_() instanceof PaSpeakerItem) {
         if (!level.f_46443_) {
            PaSpeakerItem.setLink(held, pos);
            player.m_5661_(Component.m_237110_("message.beautifuldecor.pa.item_linked", new Object[]{pos.m_123341_(), pos.m_123342_(), pos.m_123343_()}), true);
            level.m_5594_(null, pos, SoundEvents.f_144243_, SoundSource.BLOCKS, 0.8F, 1.4F);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      } else {
         if (level.f_46443_) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openMicrophoneScreen(pos));
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.m_60713_(newState.m_60734_()) && !level.f_46443_ && level.m_7702_(pos) instanceof MicrophoneBlockEntity mic) {
         PaServer.microphoneRemoved(level, pos, mic);

         for (BlockPos speaker : mic.getSpeakers()) {
            if (level.m_46749_(speaker) && level.m_7702_(speaker) instanceof PaSpeakerBlockEntity be && pos.equals(be.getMicrophone())) {
               be.setMicrophone(null);
            }
         }
      }

      super.m_6810_(state, level, pos, newState, moving);
   }
}
