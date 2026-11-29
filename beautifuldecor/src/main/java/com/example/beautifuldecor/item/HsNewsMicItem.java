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
      super(new Properties().stacksTo(1));
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
      if (user.getCooldowns().isOnCooldown(this)) {
         return InteractionResult.FAIL;
      } else if (user.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         int q = user.level().random.nextInt(8);
         NewsEvents.announce(
            user.level().getServer(), Component.translatable("news.interview", new Object[]{target.getDisplayName(), Component.translatable("news.quote." + q)})
         );
         user.getCooldowns().addCooldown(this, 600);
         user.displayClientMessage(Component.translatable("message.beautifuldecor.hsnews_interview"), true);
         return InteractionResult.CONSUME;
      }
   }
}
