package com.example.beautifuldecor.block;

import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class RadiolaBlock extends ModBlock {
   public static final IntegerProperty SONG = IntegerProperty.m_61631_("song", 0, 3);

   public RadiolaBlock(Properties properties) {
      super(properties, m_49796_(1.0, 0.0, 4.0, 15.0, 11.0, 12.0));
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(SONG, 0));
   }

   @Override
   protected void m_7926_(Builder<Block, BlockState> builder) {
      super.m_7926_(builder);
      builder.m_61104_(new Property[]{SONG});
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level instanceof ServerLevel sl) {
         stop(sl, pos);
         int next = ((Integer)state.m_61143_(SONG) + 1) % 4;
         sl.m_7731_(pos, (BlockState)state.m_61124_(SONG, next), 3);
         if (next > 0) {
            sl.m_5594_(null, pos, ModSounds.song(next), SoundSource.RECORDS, 3.0F, 1.0F);
            sl.m_8767_(ParticleTypes.f_123758_, pos.m_123341_() + 0.5, pos.m_123342_() + 1.2, pos.m_123343_() + 0.5, 3, 0.3, 0.1, 0.3, 1.0);
            player.m_5661_(Component.m_237110_("message.beautifuldecor.radiola_song", new Object[]{next}), true);
         } else {
            player.m_5661_(Component.m_237115_("message.beautifuldecor.radiola_off"), true);
         }
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (level instanceof ServerLevel sl && !state.m_60713_(newState.m_60734_())) {
         stop(sl, pos);
      }

      super.m_6810_(state, level, pos, newState, moving);
   }

   private static void stop(ServerLevel level, BlockPos pos) {
      for (ServerPlayer sp : level.m_6907_()) {
         if (sp.m_20275_(pos.m_123341_() + 0.5, pos.m_123342_() + 0.5, pos.m_123343_() + 0.5) < 9216.0) {
            for (int i = 1; i <= 3; i++) {
               sp.f_8906_.m_9829_(new ClientboundStopSoundPacket(ModSounds.song(i).m_11660_(), SoundSource.RECORDS));
            }
         }
      }
   }
}
