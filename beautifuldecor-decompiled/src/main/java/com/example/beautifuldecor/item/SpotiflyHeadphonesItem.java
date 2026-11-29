package com.example.beautifuldecor.item;

import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class SpotiflyHeadphonesItem extends Item {
   public SpotiflyHeadphonesItem() {
      super(new Properties().m_41487_(1));
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (!level.f_46443_ && player instanceof ServerPlayer sp) {
         for (int i = 1; i <= 3; i++) {
            sp.f_8906_.m_9829_(new ClientboundStopSoundPacket(ModSounds.song(i).m_11660_(), SoundSource.RECORDS));
         }

         int cur = stack.m_41784_().m_128451_("Song");
         int next = player.m_6144_() ? 0 : (cur + 1) % 4;
         stack.m_41784_().m_128405_("Song", next);
         if (next > 0) {
            sp.f_8906_
               .m_9829_(
                  new ClientboundSoundEntityPacket(
                     BuiltInRegistries.f_256894_.m_263177_(ModSounds.song(next)), SoundSource.RECORDS, sp, 1.0F, 1.0F, level.f_46441_.m_188505_()
                  )
               );
            player.m_5661_(Component.m_237110_("message.beautifuldecor.phones_song", new Object[]{next}), true);
         } else {
            player.m_5661_(Component.m_237115_("message.beautifuldecor.phones_off"), true);
         }
      }

      return InteractionResultHolder.m_19092_(stack, level.f_46443_);
   }
}
