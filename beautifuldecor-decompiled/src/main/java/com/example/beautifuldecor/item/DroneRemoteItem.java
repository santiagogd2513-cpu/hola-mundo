package com.example.beautifuldecor.item;

import com.example.beautifuldecor.block.DroneBlock;
import com.example.beautifuldecor.block.ModBlock;
import com.example.beautifuldecor.entity.DroneEntity;
import com.example.beautifuldecor.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.Vec3;

public class DroneRemoteItem extends Item {
   public DroneRemoteItem(Properties properties) {
      super(properties);
   }

   public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
      Level level = context.m_43725_();
      BlockPos pos = context.m_8083_();
      BlockState state = level.m_8055_(pos);
      if (!(state.m_60734_() instanceof DroneBlock)) {
         return InteractionResult.PASS;
      } else if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else {
         float yaw = ((Direction)state.m_61143_(ModBlock.FACING)).m_122435_();
         level.m_7731_(pos, Blocks.f_50016_.m_49966_(), 3);
         DroneEntity drone = new DroneEntity((EntityType<? extends DroneEntity>)ModEntities.DRONE.get(), level);
         drone.m_7678_(pos.m_123341_() + 0.5, pos.m_123342_(), pos.m_123343_() + 0.5, yaw, 0.0F);
         level.m_7967_(drone);
         if (context.m_43723_() instanceof ServerPlayer serverPlayer) {
            drone.startPiloting(serverPlayer);
         }

         return InteractionResult.CONSUME;
      }
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (!level.f_46443_ && player instanceof ServerPlayer serverPlayer) {
         DroneEntity controlled = findControlledDrone(serverPlayer);
         if (controlled != null) {
            controlled.stopPiloting(serverPlayer);
         } else {
            deployDrone(level, serverPlayer);
         }
      }

      return InteractionResultHolder.m_19092_(stack, level.f_46443_);
   }

   private static void deployDrone(Level level, ServerPlayer player) {
      Vec3 look = player.m_20154_();
      Vec3 spawn = player.m_146892_().m_82549_(look.m_82490_(2.25));
      DroneEntity drone = new DroneEntity((EntityType<? extends DroneEntity>)ModEntities.DRONE.get(), level);
      drone.m_7678_(spawn.f_82479_, spawn.f_82480_, spawn.f_82481_, player.m_146908_(), player.m_146909_());
      level.m_7967_(drone);
   }

   private static DroneEntity findControlledDrone(ServerPlayer player) {
      if (player.m_9236_() instanceof ServerLevel level) {
         for (Entity entity : level.m_8583_()) {
            if (entity instanceof DroneEntity drone && drone.isPilotedBy(player)) {
               return drone;
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
