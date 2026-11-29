package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.RcCarEntity;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class RcCarControlPacket {
   private final int entityId;
   private final double x;
   private final double y;
   private final double z;
   private final float yaw;
   private final boolean exit;

   public RcCarControlPacket(int entityId, double x, double y, double z, float yaw) {
      this(entityId, x, y, z, yaw, false);
   }

   private RcCarControlPacket(int entityId, double x, double y, double z, float yaw, boolean exit) {
      this.entityId = entityId;
      this.x = x;
      this.y = y;
      this.z = z;
      this.yaw = yaw;
      this.exit = exit;
   }

   public static RcCarControlPacket exit(int entityId) {
      return new RcCarControlPacket(entityId, 0.0, 0.0, 0.0, 0.0F, true);
   }

   public static RcCarControlPacket decode(FriendlyByteBuf buffer) {
      return new RcCarControlPacket(buffer.readVarInt(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readFloat(), buffer.readBoolean());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.entityId);
      buffer.writeDouble(this.x);
      buffer.writeDouble(this.y);
      buffer.writeDouble(this.z);
      buffer.writeFloat(this.yaw);
      buffer.writeBoolean(this.exit);
   }

   public static void handle(RcCarControlPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            if (player.serverLevel().getEntity(packet.entityId) instanceof RcCarEntity car) {
               if (packet.exit) {
                  car.stopPiloting(player);
               } else {
                  car.acceptPilotUpdate(player, packet.x, packet.y, packet.z, packet.yaw);
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
