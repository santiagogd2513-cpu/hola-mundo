package com.example.beautifuldecor.event;

import com.example.beautifuldecor.camera.SecurityCameraHub;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class CameraEvents {
   private CameraEvents() {
   }

   private static void sync(Player p) {
      if (p instanceof ServerPlayer player && player.m_9236_() instanceof ServerLevel level) {
         SecurityCameraHub.get(level).sendAll(player);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      sync(event.getEntity());
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent event) {
      sync(event.getEntity());
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent event) {
      sync(event.getEntity());
   }
}
