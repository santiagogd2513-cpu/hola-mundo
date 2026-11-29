package com.example.beautifuldecor.item;

import com.example.beautifuldecor.block.ModBlock;
import com.example.beautifuldecor.block.RcCarBlock;
import com.example.beautifuldecor.entity.RcCarEntity;
import com.example.beautifuldecor.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class RcCarRemoteItem extends Item {
   public RcCarRemoteItem(Properties properties) {
      super(properties);
   }

   public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
      Level level = context.m_43725_();
      BlockPos pos = context.m_8083_();
      BlockState state = level.m_8055_(pos);
      if (!(state.m_60734_() instanceof RcCarBlock)) {
         return InteractionResult.PASS;
      } else if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else {
         float yaw = ((Direction)state.m_61143_(ModBlock.FACING)).m_122435_();
         level.m_7731_(pos, Blocks.f_50016_.m_49966_(), 3);
         RcCarEntity car = new RcCarEntity((EntityType<? extends RcCarEntity>)ModEntities.RC_CAR.get(), level);
         car.m_7678_(pos.m_123341_() + 0.5, pos.m_123342_(), pos.m_123343_() + 0.5, yaw, 0.0F);
         level.m_7967_(car);
         if (context.m_43723_() instanceof ServerPlayer serverPlayer) {
            car.startPiloting(serverPlayer);
         }

         return InteractionResult.CONSUME;
      }
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (!level.f_46443_ && player instanceof ServerPlayer serverPlayer) {
         RcCarEntity controlled = findControlledCar(serverPlayer);
         if (controlled != null) {
            controlled.stopPiloting(serverPlayer);
         } else {
            serverPlayer.m_5661_(Component.m_237115_("message.beautifuldecor.rc_car_aim"), true);
         }
      }

      return InteractionResultHolder.m_19092_(stack, level.f_46443_);
   }

   private static RcCarEntity findControlledCar(ServerPlayer player) {
      if (player.m_9236_() instanceof ServerLevel level) {
         for (Entity entity : level.m_8583_()) {
            if (entity instanceof RcCarEntity car && car.isPilotedBy(player)) {
               return car;
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
