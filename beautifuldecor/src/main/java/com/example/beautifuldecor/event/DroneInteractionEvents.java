package com.example.beautifuldecor.event;

import com.example.beautifuldecor.entity.DroneEntity;
import com.example.beautifuldecor.init.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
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
public final class DroneInteractionEvents {
   private DroneInteractionEvents() {
   }

   private static boolean isPilot(Player player) {
      return player != null && !player.level().isClientSide && DroneEntity.isPiloting(player);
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
   public static void onPlayerLogin(PlayerLoggedInEvent event) {
      Player player = event.getEntity();
      if (player.getPersistentData().getBoolean("BeautifulDecorDronePilot") && !DroneEntity.isPiloting(player)) {
         player.getPersistentData().remove("BeautifulDecorDronePilot");
         player.setNoGravity(false);
      }
   }

   @SubscribeEvent
   public static void onDroneRightClick(EntityInteract event) {
      if (event.getTarget() instanceof DroneEntity drone && event.getItemStack().is((Item)ModItems.DRONE_REMOTE.get())) {
         boolean clientSide = event.getLevel().isClientSide;
         event.setCanceled(true);
         event.setCancellationResult(InteractionResult.sidedSuccess(clientSide));
         if (!clientSide && event.getEntity() instanceof ServerPlayer player) {
            if (drone.isPilotedBy(player)) {
               drone.stopPiloting(player);
            } else if (!drone.isPiloted()) {
               for (Entity entity : player.serverLevel().getAllEntities()) {
                  if (entity instanceof DroneEntity other && other != drone && other.isPilotedBy(player)) {
                     other.stopPiloting(player);
                     break;
                  }
               }

               if (!(player.distanceToSqr(drone) > 64.0)) {
                  drone.startPiloting(player);
               }
            }
         }
      }
   }
}
