package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.entity.StationControllerBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class StationSavePacket {
   private final BlockPos pos;
   private final String name;
   private final int dwell;
   private final int depart;
   private final int travel;
   private final int open;
   private final int close;

   public StationSavePacket(BlockPos pos, String name, int dwell, int depart, int travel, int open, int close) {
      this.pos = pos;
      this.name = name;
      this.dwell = dwell;
      this.depart = depart;
      this.travel = travel;
      this.open = open;
      this.close = close;
   }

   public static StationSavePacket decode(FriendlyByteBuf buf) {
      return new StationSavePacket(buf.m_130135_(), buf.m_130136_(32), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.pos);
      buf.m_130072_(this.name, 32);
      buf.m_130130_(this.dwell);
      buf.m_130130_(this.depart);
      buf.m_130130_(this.travel);
      buf.m_130130_(this.open);
      buf.m_130130_(this.close);
   }

   public static void handle(StationSavePacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null
               && player.m_9236_() instanceof ServerLevel level
               && level.m_46749_(packet.pos)
               && !(player.m_20275_(packet.pos.m_123341_() + 0.5, packet.pos.m_123342_() + 0.5, packet.pos.m_123343_() + 0.5) > 144.0)) {
               if (level.m_7702_(packet.pos) instanceof StationControllerBlockEntity be) {
                  be.apply(packet.name, packet.dwell, packet.depart, packet.travel, packet.open, packet.close);
               }
            }
         }
      );
      context.setPacketHandled(true);
   }
}
