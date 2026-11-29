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
      super(properties, box(0.0, 0.0, 1.0, 16.0, 16.0, 15.0));
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide && player instanceof ServerPlayer sp) {
         ItemStack held = player.getItemInHand(hand);
         int left = Lottery.ticksLeft(sp.server);
         if (held.is(Items.IRON_INGOT) && held.getCount() >= 4) {
            LotteryData.Ticket t = Lottery.sell(sp);
            if (t == null) {
               player.displayClientMessage(Component.translatable("message.beautifuldecor.lottery_booth_max", new Object[]{20}), true);
               return InteractionResult.CONSUME;
            } else {
               if (!player.getAbilities().instabuild) {
                  held.shrink(4);
               }

               ItemStack ticket = LotteryTicketItem.make(t.number(), t.cls(), t.draw());
               if (!player.getInventory().add(ticket)) {
                  player.drop(ticket, false);
               }

               level.playSound(null, pos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.9F, 1.2F);
               player.displayClientMessage(
                  Component.translatable(
                     "message.beautifuldecor.lottery_bought", new Object[]{String.format("%03d", t.number()), String.valueOf((char)(65 + t.cls())), t.draw()}
                  ),
                  true
               );
               return InteractionResult.CONSUME;
            }
         } else {
            player.displayClientMessage(Component.translatable("message.beautifuldecor.lottery_booth_price", new Object[]{4, Math.max(1, left / 1200)}), true);
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }
}
