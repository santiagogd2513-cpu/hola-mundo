package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.TrainCarEntity;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class TrainInputPacket {
   private final int entityId;
   private final int flags;

   public TrainInputPacket(int entityId, int flags) {
      this.entityId = entityId;
      this.flags = flags;
   }

   public static TrainInputPacket decode(FriendlyByteBuf buffer) {
      return new TrainInputPacket(buffer.m_130242_(), buffer.readByte());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.m_130130_(this.entityId);
      buffer.writeByte(this.flags);
   }

   public static void handle(TrainInputPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null
               && player.m_20202_() instanceof TrainCarEntity car
               && car.m_19879_() == packet.entityId
               && car.variant().isLoco()
               && car.m_20197_().indexOf(player) == 0) {
               car.setInput(packet.flags);
            }
         }
      );
      context.setPacketHandled(true);
   }
}
