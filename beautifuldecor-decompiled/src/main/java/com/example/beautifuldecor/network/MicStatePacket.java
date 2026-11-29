package com.example.beautifuldecor.network;

import com.example.beautifuldecor.megaphone.client.PaClient;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class MicStatePacket {
   public final BlockPos pos;
   public final int speakers;
   public final int maxSpeakers;
   public final String talkerName;
   public final boolean youTalking;
   public final String message;
   public final int arg;

   public MicStatePacket(BlockPos pos, int speakers, int maxSpeakers, String talkerName, boolean youTalking, String message, int arg) {
      this.pos = pos;
      this.speakers = speakers;
      this.maxSpeakers = maxSpeakers;
      this.talkerName = talkerName;
      this.youTalking = youTalking;
      this.message = message;
      this.arg = arg;
   }

   public static MicStatePacket decode(FriendlyByteBuf buf) {
      return new MicStatePacket(buf.m_130135_(), buf.m_130242_(), buf.m_130242_(), buf.m_130136_(64), buf.readBoolean(), buf.m_130136_(96), buf.m_130242_());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.pos);
      buf.m_130130_(this.speakers);
      buf.m_130130_(this.maxSpeakers);
      buf.m_130072_(this.talkerName, 64);
      buf.writeBoolean(this.youTalking);
      buf.m_130072_(this.message, 96);
      buf.m_130130_(this.arg);
   }

   public static void handle(MicStatePacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PaClient.onMicState(packet)));
      context.setPacketHandled(true);
   }
}
