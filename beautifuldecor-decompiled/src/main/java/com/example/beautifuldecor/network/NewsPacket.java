package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.NewsClient;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class NewsPacket {
   public final boolean raining;
   public final boolean thundering;
   public final int rainTime;
   public final List<Component> headlines;

   public NewsPacket(boolean raining, boolean thundering, int rainTime, List<Component> headlines) {
      this.raining = raining;
      this.thundering = thundering;
      this.rainTime = rainTime;
      this.headlines = headlines;
   }

   public static NewsPacket decode(FriendlyByteBuf buffer) {
      boolean raining = buffer.readBoolean();
      boolean thundering = buffer.readBoolean();
      int rainTime = buffer.readInt();
      int n = buffer.m_130242_();
      List<Component> list = new ArrayList<>();

      for (int i = 0; i < n; i++) {
         list.add(buffer.m_130238_());
      }

      return new NewsPacket(raining, thundering, rainTime, list);
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeBoolean(this.raining);
      buffer.writeBoolean(this.thundering);
      buffer.writeInt(this.rainTime);
      buffer.m_130130_(this.headlines.size());

      for (Component c : this.headlines) {
         buffer.m_130083_(c);
      }
   }

   public static void handle(NewsPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NewsClient.update(packet)));
      context.setPacketHandled(true);
   }
}
