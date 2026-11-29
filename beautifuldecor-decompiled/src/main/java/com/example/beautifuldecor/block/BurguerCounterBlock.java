package com.example.beautifuldecor.block;

import com.example.beautifuldecor.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;

public class BurguerCounterBlock extends ModBlock {
   public BurguerCounterBlock(Properties properties) {
      super(properties, m_49796_(0.0, 0.0, 2.0, 16.0, 13.0, 15.0));
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      ItemStack held = player.m_21120_(hand);
      if (!held.m_150930_(Items.f_42616_)) {
         if (!level.f_46443_) {
            player.m_5661_(Component.m_237115_("message.beautifuldecor.burguer_counter_price"), true);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      } else {
         if (!level.f_46443_) {
            if (!player.m_150110_().f_35937_) {
               held.m_41774_(1);
            }

            ItemStack burger = new ItemStack((ItemLike)ModItems.BURGUER_ROYAL.get());
            if (!player.m_150109_().m_36054_(burger)) {
               player.m_36176_(burger, false);
            }

            level.m_5594_(null, pos, SoundEvents.f_12019_, SoundSource.BLOCKS, 0.8F, 1.0F);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }
}
