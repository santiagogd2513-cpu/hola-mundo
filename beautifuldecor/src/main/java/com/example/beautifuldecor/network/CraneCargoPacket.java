package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.CraneCargoClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class CraneCargoPacket {
   public final int entityId;
   public final byte[] data;

   public CraneCargoPacket(int entityId, byte[] data) {
      this.entityId = entityId;
      this.data = data;
   }

   public static void encode(CraneCargoPacket p, FriendlyByteBuf buf) {
      buf.writeVarInt(p.entityId);
      buf.writeByteArray(p.data);
   }

   public static CraneCargoPacket decode(FriendlyByteBuf buf) {
      return new CraneCargoPacket(buf.readVarInt(), buf.readByteArray(900000));
   }

   public static void handle(CraneCargoPacket p, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CraneCargoClient.receive(p.entityId, p.data)));
      context.setPacketHandled(true);
   }
}
