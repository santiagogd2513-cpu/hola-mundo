package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.PlanClient;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class PlanSyncPacket {
   @Nullable
   private final BlockPos a;
   @Nullable
   private final BlockPos b;

   public PlanSyncPacket(@Nullable BlockPos a, @Nullable BlockPos b) {
      this.a = a;
      this.b = b;
   }

   public static PlanSyncPacket decode(FriendlyByteBuf buf) {
      BlockPos a = buf.readBoolean() ? buf.m_130135_() : null;
      BlockPos b = buf.readBoolean() ? buf.m_130135_() : null;
      return new PlanSyncPacket(a, b);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.a != null);
      if (this.a != null) {
         buf.m_130064_(this.a);
      }

      buf.writeBoolean(this.b != null);
      if (this.b != null) {
         buf.m_130064_(this.b);
      }
   }

   public static void handle(PlanSyncPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PlanClient.onSync(packet.a, packet.b)));
      context.setPacketHandled(true);
   }
}
