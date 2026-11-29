package com.example.beautifuldecor.block;

import com.example.beautifuldecor.item.LotteryTicketItem;
import com.example.beautifuldecor.lottery.Lottery;
import com.example.beautifuldecor.lottery.LotteryData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;

public class LotteryBoothBlock extends ModBlock {
   public LotteryBoothBlock(Properties properties) {
      super(properties, m_49796_(0.0, 0.0, 1.0, 16.0, 16.0, 15.0));
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_ && player instanceof ServerPlayer sp) {
         ItemStack held = player.m_21120_(hand);
         int left = Lottery.ticksLeft(sp.f_8924_);
         if (held.m_150930_(Items.f_42416_) && held.m_41613_() >= 4) {
            LotteryData.Ticket t = Lottery.sell(sp);
            if (t == null) {
               player.m_5661_(Component.m_237110_("message.beautifuldecor.lottery_booth_max", new Object[]{20}), true);
               return InteractionResult.CONSUME;
            } else {
               if (!player.m_150110_().f_35937_) {
                  held.m_41774_(4);
               }

               ItemStack ticket = LotteryTicketItem.make(t.number(), t.cls(), t.draw());
               if (!player.m_150109_().m_36054_(ticket)) {
                  player.m_36176_(ticket, false);
               }

               level.m_5594_(null, pos, SoundEvents.f_12493_, SoundSource.BLOCKS, 0.9F, 1.2F);
               player.m_5661_(
                  Component.m_237110_(
                     "message.beautifuldecor.lottery_bought", new Object[]{String.format("%03d", t.number()), String.valueOf((char)(65 + t.cls())), t.draw()}
                  ),
                  true
               );
               return InteractionResult.CONSUME;
            }
         } else {
            player.m_5661_(Component.m_237110_("message.beautifuldecor.lottery_booth_price", new Object[]{4, Math.max(1, left / 1200)}), true);
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.m_19078_(level.f_46443_);
      }
   }
}
