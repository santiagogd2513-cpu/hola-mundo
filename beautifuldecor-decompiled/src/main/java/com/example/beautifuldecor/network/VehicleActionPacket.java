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
      return new VehicleActionPacket(buffer.m_130242_(), buffer.m_130242_());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.m_130130_(this.entityId);
      buffer.m_130130_(this.action);
   }

   public static void handle(VehicleActionPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            if (player.m_20202_() instanceof VehicleEntity vehicle && vehicle.m_19879_() == packet.entityId && vehicle.m_6688_() == player) {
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
