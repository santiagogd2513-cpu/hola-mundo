package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.NameColors;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class NameColorPacket {
   public final Map<UUID, Integer> colors;

   public NameColorPacket(Map<UUID, Integer> colors) {
      this.colors = colors;
   }

   public static NameColorPacket decode(FriendlyByteBuf buffer) {
      int n = buffer.readVarInt();
      Map<UUID, Integer> map = new HashMap<>();

      for (int i = 0; i < n; i++) {
         map.put(buffer.readUUID(), buffer.readInt());
      }

      return new NameColorPacket(map);
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.colors.size());

      for (Entry<UUID, Integer> e : this.colors.entrySet()) {
         buffer.writeUUID(e.getKey());
         buffer.writeInt(e.getValue());
      }
   }

   public static void handle(NameColorPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NameColors.setAll(packet.colors)));
      context.setPacketHandled(true);
   }
}
