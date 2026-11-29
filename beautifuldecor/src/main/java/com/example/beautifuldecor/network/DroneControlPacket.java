package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.DroneEntity;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class DroneControlPacket {
   private final int entityId;
   private final double x;
   private final double y;
   private final double z;
   private final float yaw;
   private final float pitch;
   private final boolean exit;

   public DroneControlPacket(int entityId, double x, double y, double z, float yaw, float pitch) {
      this(entityId, x, y, z, yaw, pitch, false);
   }

   private DroneControlPacket(int entityId, double x, double y, double z, float yaw, float pitch, boolean exit) {
      this.entityId = entityId;
      this.x = x;
      this.y = y;
      this.z = z;
      this.yaw = yaw;
      this.pitch = pitch;
      this.exit = exit;
   }

   public static DroneControlPacket exit(int entityId) {
      return new DroneControlPacket(entityId, 0.0, 0.0, 0.0, 0.0F, 0.0F, true);
   }

   public static DroneControlPacket decode(FriendlyByteBuf buffer) {
      return new DroneControlPacket(
         buffer.readVarInt(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean()
      );
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.entityId);
      buffer.writeDouble(this.x);
      buffer.writeDouble(this.y);
      buffer.writeDouble(this.z);
      buffer.writeFloat(this.yaw);
      buffer.writeFloat(this.pitch);
      buffer.writeBoolean(this.exit);
   }

   public static void handle(DroneControlPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            if (player.serverLevel().getEntity(packet.entityId) instanceof DroneEntity drone) {
               if (packet.exit) {
                  drone.stopPiloting(player);
               } else {
                  drone.acceptPilotUpdate(player, packet.x, packet.y, packet.z, packet.yaw, packet.pitch);
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
