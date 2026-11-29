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
         buf.readBlockPos(),
         buf.readUtf(32),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt()
      );
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeUtf(this.name, 32);
      buf.writeVarInt(this.dwell);
      buf.writeVarInt(this.depart);
      buf.writeVarInt(this.travel);
      buf.writeVarInt(this.open);
      buf.writeVarInt(this.close);
      buf.writeVarInt(this.index);
      buf.writeVarInt(this.total);
   }

   public static void handle(StationOpenPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openStation(packet)));
      context.setPacketHandled(true);
   }
}
