package com.example.beautifuldecor.item;

import com.example.beautifuldecor.news.NewsEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;

public class HsNewsMicItem extends Item {
   private static final int QUOTES = 8;

   public HsNewsMicItem() {
      super(new Properties().m_41487_(1));
   }

   public InteractionResult m_6880_(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
      if (user.m_36335_().m_41519_(this)) {
         return InteractionResult.FAIL;
      } else if (user.m_9236_().f_46443_) {
         return InteractionResult.SUCCESS;
      } else {
         int q = user.m_9236_().f_46441_.m_188503_(8);
         NewsEvents.announce(
            user.m_9236_().m_7654_(), Component.m_237110_("news.interview", new Object[]{target.m_5446_(), Component.m_237115_("news.quote." + q)})
         );
         user.m_36335_().m_41524_(this, 600);
         user.m_5661_(Component.m_237115_("message.beautifuldecor.hsnews_interview"), true);
         return InteractionResult.CONSUME;
      }
   }
}
