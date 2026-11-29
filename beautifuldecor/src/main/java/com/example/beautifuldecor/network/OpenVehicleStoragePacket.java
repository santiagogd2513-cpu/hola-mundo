package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.HasVehicleStorage;
import com.example.beautifuldecor.entity.VehicleStorage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class OpenVehicleStoragePacket {
   public static OpenVehicleStoragePacket decode(FriendlyByteBuf buffer) {
      return new OpenVehicleStoragePacket();
   }

   public void encode(FriendlyByteBuf buffer) {
   }

   public static void handle(OpenVehicleStoragePacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null && !player.isSpectator()) {
            if (player.getVehicle() instanceof HasVehicleStorage vehicle && vehicle.hasStorage() && player.containerMenu == player.inventoryMenu) {
               VehicleStorage.open(player, vehicle);
            }
         }
      });
      context.setPacketHandled(true);
   }
}
