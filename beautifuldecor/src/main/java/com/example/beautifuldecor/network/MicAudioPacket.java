package com.example.beautifuldecor.network;

import com.example.beautifuldecor.megaphone.PaServer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class MicAudioPacket {
   public static final int MAX_BYTES = 1024;
   public final BlockPos pos;
   public final byte[] data;

   public MicAudioPacket(BlockPos pos, byte[] data) {
      this.pos = pos;
      this.data = data;
   }

   public static MicAudioPacket decode(FriendlyByteBuf buf) {
      return new MicAudioPacket(buf.readBlockPos(), buf.readByteArray(1024));
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeByteArray(this.data);
   }

   public static void handle(MicAudioPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      ServerPlayer player = context.getSender();
      if (player != null) {
         context.enqueueWork(() -> PaServer.handleAudio(player, packet.pos, packet.data));
      }

      context.setPacketHandled(true);
   }
}
