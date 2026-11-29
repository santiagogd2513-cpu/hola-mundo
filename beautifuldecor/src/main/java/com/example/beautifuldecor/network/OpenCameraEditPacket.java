package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.ClientHooks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class OpenCameraEditPacket {
   private final BlockPos pos;

   public OpenCameraEditPacket(BlockPos pos) {
      this.pos = pos;
   }

   public static OpenCameraEditPacket decode(FriendlyByteBuf buf) {
      return new OpenCameraEditPacket(buf.readBlockPos());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
   }

   public static void handle(OpenCameraEditPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openCameraEditScreen(packet.pos)));
      context.setPacketHandled(true);
   }
}
