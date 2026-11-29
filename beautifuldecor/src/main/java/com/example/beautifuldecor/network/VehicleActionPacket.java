package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.VehicleEntity;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class VehicleActionPacket {
   private final int entityId;
   private final int action;

   public VehicleActionPacket(int entityId, int action) {
      this.entityId = entityId;
      this.action = action;
   }

   public static VehicleActionPacket decode(FriendlyByteBuf buffer) {
      return new VehicleActionPacket(buffer.readVarInt(), buffer.readVarInt());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.entityId);
      buffer.writeVarInt(this.action);
   }

   public static void handle(VehicleActionPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            if (player.getVehicle() instanceof VehicleEntity vehicle && vehicle.getId() == packet.entityId && vehicle.getControllingPassenger() == player) {
               if (packet.action == 0) {
                  vehicle.toggleLight(player);
               } else if (packet.action == 1) {
                  vehicle.honk();
               } else if (packet.action == 3) {
                  vehicle.toggleSiren(player);
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
