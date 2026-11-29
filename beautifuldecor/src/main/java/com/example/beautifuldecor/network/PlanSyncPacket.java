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
      BlockPos a = buf.readBoolean() ? buf.readBlockPos() : null;
      BlockPos b = buf.readBoolean() ? buf.readBlockPos() : null;
      return new PlanSyncPacket(a, b);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.a != null);
      if (this.a != null) {
         buf.writeBlockPos(this.a);
      }

      buf.writeBoolean(this.b != null);
      if (this.b != null) {
         buf.writeBlockPos(this.b);
      }
   }

   public static void handle(PlanSyncPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PlanClient.onSync(packet.a, packet.b)));
      context.setPacketHandled(true);
   }
}
