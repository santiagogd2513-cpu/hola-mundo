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
   public static final IntegerProperty SONG = IntegerProperty.create("song", 0, 3);

   public RadiolaBlock(Properties properties) {
      super(properties, box(1.0, 0.0, 4.0, 15.0, 11.0, 12.0));
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(SONG, 0));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{SONG});
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level instanceof ServerLevel sl) {
         stop(sl, pos);
         int next = ((Integer)state.getValue(SONG) + 1) % 4;
         sl.setBlock(pos, (BlockState)state.setValue(SONG, next), 3);
         if (next > 0) {
            sl.playSound(null, pos, ModSounds.song(next), SoundSource.RECORDS, 3.0F, 1.0F);
            sl.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 3, 0.3, 0.1, 0.3, 1.0);
            player.displayClientMessage(Component.translatable("message.beautifuldecor.radiola_song", new Object[]{next}), true);
         } else {
            player.displayClientMessage(Component.translatable("message.beautifuldecor.radiola_off"), true);
         }
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (level instanceof ServerLevel sl && !state.is(newState.getBlock())) {
         stop(sl, pos);
      }

      super.onRemove(state, level, pos, newState, moving);
   }

   private static void stop(ServerLevel level, BlockPos pos) {
      for (ServerPlayer sp : level.players()) {
         if (sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 9216.0) {
            for (int i = 1; i <= 3; i++) {
               sp.connection.send(new ClientboundStopSoundPacket(ModSounds.song(i).getLocation(), SoundSource.RECORDS));
            }
         }
      }
   }
}
