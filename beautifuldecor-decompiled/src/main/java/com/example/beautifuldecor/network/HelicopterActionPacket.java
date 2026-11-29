package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.HelicopterEntity;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class HelicopterActionPacket {
   public static final int ACTION_EXIT = 0;
   private final int entityId;
   private final int action;

   public HelicopterActionPacket(int entityId, int action) {
      this.entityId = entityId;
      this.action = action;
   }

   public static HelicopterActionPacket decode(FriendlyByteBuf buffer) {
      return new HelicopterActionPacket(buffer.m_130242_(), buffer.m_130242_());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.m_130130_(this.entityId);
      buffer.m_130130_(this.action);
   }

   public static void handle(HelicopterActionPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            if (player.m_20202_() instanceof HelicopterEntity helicopter && helicopter.m_19879_() == packet.entityId && packet.action == 0) {
               helicopter.requestExit(player);
            }
         }
      });
      context.setPacketHandled(true);
   }
}
