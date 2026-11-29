package com.example.beautifuldecor.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class ConfigScreenHook {
   private ConfigScreenHook() {
   }

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      ModLoadingContext.get()
         .registerExtensionPoint(ConfigScreenFactory.class, () -> new ConfigScreenFactory((mc, parent) -> new VehicleKeysConfigScreen(parent)));
   }
}
