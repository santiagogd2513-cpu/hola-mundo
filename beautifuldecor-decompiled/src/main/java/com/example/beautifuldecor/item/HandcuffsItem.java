package com.example.beautifuldecor.item;

import com.example.beautifuldecor.event.PoliceEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;

public class HandcuffsItem extends Item {
   public HandcuffsItem() {
      super(new Properties().m_41487_(8));
   }

   public InteractionResult m_6880_(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
      if (user.m_9236_().f_46443_) {
         return target instanceof Player ? InteractionResult.SUCCESS : InteractionResult.PASS;
      } else if (target instanceof ServerPlayer victim && user instanceof ServerPlayer cop) {
         boolean now = !PoliceEvents.isCuffed(victim);
         PoliceEvents.setCuffed(victim, now);
         victim.m_9236_().m_5594_(null, victim.m_20183_(), SoundEvents.f_11745_, SoundSource.PLAYERS, 1.0F, 1.2F);
         victim.m_5661_(Component.m_237115_(now ? "message.beautifuldecor.cuffed" : "message.beautifuldecor.uncuffed"), true);
         cop.m_5661_(
            Component.m_237110_(now ? "message.beautifuldecor.cuffed_other" : "message.beautifuldecor.uncuffed_other", new Object[]{victim.m_5446_()}), true
         );
         return InteractionResult.CONSUME;
      } else {
         return InteractionResult.PASS;
      }
   }
}
