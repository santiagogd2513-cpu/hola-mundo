package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.ClientHooks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class TrainMenuOpenPacket {
   public final int entityId;
   public final String name;
   public final boolean auto;
   public final List<String> stops;

   public TrainMenuOpenPacket(int entityId, String name, boolean auto, List<String> stops) {
      this.entityId = entityId;
      this.name = name;
      this.auto = auto;
      this.stops = stops;
   }

   public static TrainMenuOpenPacket decode(FriendlyByteBuf buf) {
      int id = buf.m_130242_();
      String name = buf.m_130136_(64);
      boolean auto = buf.readBoolean();
      int n = buf.m_130242_();
      List<String> stops = new ArrayList<>();

      for (int i = 0; i < n && i < 64; i++) {
         stops.add(buf.m_130136_(64));
      }

      return new TrainMenuOpenPacket(id, name, auto, stops);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.entityId);
      buf.m_130072_(this.name, 64);
      buf.writeBoolean(this.auto);
      buf.m_130130_(this.stops.size());

      for (String s : this.stops) {
         buf.m_130072_(s, 64);
      }
   }

   public static void handle(TrainMenuOpenPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openTrainMenu(packet)));
      context.setPacketHandled(true);
   }
}
