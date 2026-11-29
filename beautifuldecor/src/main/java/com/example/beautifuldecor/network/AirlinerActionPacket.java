package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.AirlinerEntity;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class AirlinerActionPacket {
   public static final int ACTION_EXIT = 0;
   public static final int ACTION_GEAR = 1;
   private final int entityId;
   private final int action;

   public AirlinerActionPacket(int entityId, int action) {
      this.entityId = entityId;
      this.action = action;
   }

   public static AirlinerActionPacket decode(FriendlyByteBuf buffer) {
      return new AirlinerActionPacket(buffer.readVarInt(), buffer.readVarInt());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.entityId);
      buffer.writeVarInt(this.action);
   }

   public static void handle(AirlinerActionPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            if (player.getVehicle() instanceof AirlinerEntity airliner && airliner.getId() == packet.entityId) {
               if (packet.action == 0) {
                  airliner.requestExit(player);
               } else if (packet.action == 1) {
                  airliner.requestGear(player);
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
