package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.ClientHooks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class StationOpenPacket {
   public final BlockPos pos;
   public final String name;
   public final int dwell;
   public final int depart;
   public final int travel;
   public final int open;
   public final int close;
   public final int index;
   public final int total;

   public StationOpenPacket(BlockPos pos, String name, int dwell, int depart, int travel, int open, int close, int index, int total) {
      this.pos = pos;
      this.name = name;
      this.dwell = dwell;
      this.depart = depart;
      this.travel = travel;
      this.open = open;
      this.close = close;
      this.index = index;
      this.total = total;
   }

   public static StationOpenPacket decode(FriendlyByteBuf buf) {
      return new StationOpenPacket(
         buf.m_130135_(),
         buf.m_130136_(32),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_()
      );
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.pos);
      buf.m_130072_(this.name, 32);
      buf.m_130130_(this.dwell);
      buf.m_130130_(this.depart);
      buf.m_130130_(this.travel);
      buf.m_130130_(this.open);
      buf.m_130130_(this.close);
      buf.m_130130_(this.index);
      buf.m_130130_(this.total);
   }

   public static void handle(StationOpenPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openStation(packet)));
      context.setPacketHandled(true);
   }
}
