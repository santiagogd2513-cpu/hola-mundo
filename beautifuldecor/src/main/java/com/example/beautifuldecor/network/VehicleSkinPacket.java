package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.SkinnableVehicle;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent.Context;

public class VehicleSkinPacket {
   private final int entityId;
   private final int skin;

   public VehicleSkinPacket(int entityId, int skin) {
      this.entityId = entityId;
      this.skin = skin;
   }

   public static VehicleSkinPacket decode(FriendlyByteBuf buffer) {
      return new VehicleSkinPacket(buffer.readVarInt(), buffer.readVarInt());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.entityId);
      buffer.writeVarInt(this.skin);
   }

   public static void handle(VehicleSkinPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            Entity entity = player.level().getEntity(packet.entityId);
            if (entity instanceof SkinnableVehicle vehicle && player.distanceToSqr(entity) < 256.0 && packet.skin >= 0 && packet.skin < vehicle.skinCount()) {
               vehicle.setSkin(packet.skin);
            }
         }
      });
      context.setPacketHandled(true);
   }
}
