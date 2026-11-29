package com.example.beautifuldecor.network;

import com.example.beautifuldecor.weather.WeatherState;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class WeatherPacket {
   public final boolean cloudy;
   public final int hailLevel;
   public final float windDeg;
   public final long ticksUntilArrival;
   public final long totalTicks;

   public WeatherPacket(boolean cloudy, int hailLevel, float windDeg, long ticksUntilArrival, long totalTicks) {
      this.cloudy = cloudy;
      this.hailLevel = hailLevel;
      this.windDeg = windDeg;
      this.ticksUntilArrival = ticksUntilArrival;
      this.totalTicks = totalTicks;
   }

   public static WeatherPacket decode(FriendlyByteBuf buffer) {
      return new WeatherPacket(buffer.readBoolean(), buffer.readVarInt(), buffer.readFloat(), buffer.readVarLong(), buffer.readVarLong());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeBoolean(this.cloudy);
      buffer.writeVarInt(this.hailLevel);
      buffer.writeFloat(this.windDeg);
      buffer.writeVarLong(this.ticksUntilArrival);
      buffer.writeVarLong(this.totalTicks);
   }

   public static void handle(WeatherPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         WeatherState.setClient(packet.cloudy, packet.hailLevel);
         Minecraft minecraft = Minecraft.getInstance();
         long now = minecraft.level != null ? minecraft.level.getGameTime() : 0L;
         WeatherState.setClientFront(packet.windDeg, packet.ticksUntilArrival, packet.totalTicks, now);
      }));
      context.setPacketHandled(true);
   }
}
