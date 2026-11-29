package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.PlanClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class PlanClipboardChunkPacket {
   private final int token;
   private final int index;
   private final int total;
   private final byte[] data;

   public PlanClipboardChunkPacket(int token, int index, int total, byte[] data) {
      this.token = token;
      this.index = index;
      this.total = total;
      this.data = data;
   }

   public static PlanClipboardChunkPacket decode(FriendlyByteBuf buf) {
      return new PlanClipboardChunkPacket(buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130101_(40000));
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.token);
      buf.m_130130_(this.index);
      buf.m_130130_(this.total);
      buf.m_130087_(this.data);
   }

   public static void handle(PlanClipboardChunkPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PlanClient.onClipboardChunk(packet.token, packet.index, packet.total, packet.data))
      );
      context.setPacketHandled(true);
   }
}
