package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.HasVehicleStorage;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.OpenVehicleStoragePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class VehicleStorageClientEvents {
   private VehicleStorageClientEvents() {
   }

   @SubscribeEvent
   public static void onScreenOpening(Opening event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null) {
         Screen next = event.getNewScreen();
         boolean inventory = next instanceof InventoryScreen || next instanceof CreativeModeInventoryScreen;
         if (inventory && minecraft.player.getVehicle() instanceof HasVehicleStorage vehicle && vehicle.hasStorage()) {
            event.setCanceled(true);
            ModMessages.CHANNEL.sendToServer(new OpenVehicleStoragePacket());
         }
      }
   }
}
