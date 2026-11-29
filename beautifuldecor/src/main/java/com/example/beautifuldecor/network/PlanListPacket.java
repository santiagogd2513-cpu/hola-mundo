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
      int n = buf.readVarInt();
      List<PlanStorage.Entry> list = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         list.add(
            new PlanStorage.Entry(
               buf.readUtf(200), buf.readUtf(100), buf.readUtf(300), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()
            )
         );
      }

      return new PlanListPacket(list);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.entries.size());

      for (PlanStorage.Entry e : this.entries) {
         buf.writeUtf(e.id(), 200);
         buf.writeUtf(e.name().length() > 100 ? e.name().substring(0, 100) : e.name(), 100);
         buf.writeUtf(e.description().length() > 300 ? e.description().substring(0, 300) : e.description(), 300);
         buf.writeBoolean(e.litematic());
         buf.writeVarInt(e.sx());
         buf.writeVarInt(e.sy());
         buf.writeVarInt(e.sz());
      }
   }

   public static void handle(PlanListPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PlanClient.onList(packet.entries)));
      context.setPacketHandled(true);
   }
}
