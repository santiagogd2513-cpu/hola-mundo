package com.example.beautifuldecor.network;

import com.example.beautifuldecor.megaphone.client.PaClient;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpeakerAudioPacket {
   public static final int MAX_SPEAKERS = 16;
   public final BlockPos mic;
   public final long[] speakers;
   public final byte[] data;

   public SpeakerAudioPacket(BlockPos mic, long[] speakers, byte[] data) {
      this.mic = mic;
      this.speakers = speakers;
      this.data = data;
   }

   public static SpeakerAudioPacket decode(FriendlyByteBuf buf) {
      BlockPos mic = buf.m_130135_();
      int count = Math.min(buf.m_130242_(), 16);
      long[] speakers = new long[count];

      for (int i = 0; i < count; i++) {
         speakers[i] = buf.readLong();
      }

      return new SpeakerAudioPacket(mic, speakers, buf.m_130101_(1024));
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.mic);
      buf.m_130130_(this.speakers.length);

      for (long speaker : this.speakers) {
         buf.writeLong(speaker);
      }

      buf.m_130087_(this.data);
   }

   public static void handle(SpeakerAudioPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PaClient.onSpeakerAudio(packet)));
      context.setPacketHandled(true);
   }
}
