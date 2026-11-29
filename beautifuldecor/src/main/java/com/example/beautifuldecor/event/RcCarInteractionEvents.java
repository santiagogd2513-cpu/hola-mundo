package com.example.beautifuldecor.event;

import com.example.beautifuldecor.entity.RcCarEntity;
import com.example.beautifuldecor.init.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class RcCarInteractionEvents {
   private RcCarInteractionEvents() {
   }

   private static boolean isPilot(Player player) {
      return player != null && !player.level().isClientSide && RcCarEntity.isPiloting(player);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void blockLeftClickBlock(LeftClickBlock event) {
      if (isPilot(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void blockRightClickBlock(RightClickBlock event) {
      if (isPilot(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void blockRightClickItem(RightClickItem event) {
      if (isPilot(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void blockEntityInteract(EntityInteract event) {
      if (isPilot(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void blockEntityInteractSpecific(EntityInteractSpecific event) {
      if (isPilot(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void blockAttack(AttackEntityEvent event) {
      if (isPilot(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void blockBreak(BreakEvent event) {
      if (isPilot(event.getPlayer())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void blockPlace(EntityPlaceEvent event) {
      if (event.getEntity() instanceof Player player && isPilot(player)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onCarRightClick(EntityInteract event) {
      if (event.getTarget() instanceof RcCarEntity car && event.getItemStack().is((Item)ModItems.RC_CAR_REMOTE.get())) {
         boolean clientSide = event.getLevel().isClientSide;
         event.setCanceled(true);
         event.setCancellationResult(InteractionResult.sidedSuccess(clientSide));
         if (!clientSide && event.getEntity() instanceof ServerPlayer player) {
            if (car.isPilotedBy(player)) {
               car.stopPiloting(player);
            } else if (!car.isPiloted()) {
               for (Entity entity : player.serverLevel().getAllEntities()) {
                  if (entity instanceof RcCarEntity other && other != car && other.isPilotedBy(player)) {
                     other.stopPiloting(player);
                     break;
                  }
               }

               if (!(player.distanceToSqr(car) > 64.0)) {
                  car.startPiloting(player);
               }
            }
         }
      }
   }
}
