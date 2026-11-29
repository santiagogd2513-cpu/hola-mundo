package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.PlanClient;
import com.example.beautifuldecor.plan.PlanStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class PlanListPacket {
   private final List<PlanStorage.Entry> entries;

   public PlanListPacket(List<PlanStorage.Entry> entries) {
      this.entries = entries;
   }

   public static PlanListPacket decode(FriendlyByteBuf buf) {
      int n = buf.m_130242_();
      List<PlanStorage.Entry> list = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         list.add(
            new PlanStorage.Entry(
               buf.m_130136_(200), buf.m_130136_(100), buf.m_130136_(300), buf.readBoolean(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_()
            )
         );
      }

      return new PlanListPacket(list);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.entries.size());

      for (PlanStorage.Entry e : this.entries) {
         buf.m_130072_(e.id(), 200);
         buf.m_130072_(e.name().length() > 100 ? e.name().substring(0, 100) : e.name(), 100);
         buf.m_130072_(e.description().length() > 300 ? e.description().substring(0, 300) : e.description(), 300);
         buf.writeBoolean(e.litematic());
         buf.m_130130_(e.sx());
         buf.m_130130_(e.sy());
         buf.m_130130_(e.sz());
      }
   }

   public static void handle(PlanListPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PlanClient.onList(packet.entries)));
      context.setPacketHandled(true);
   }
}
