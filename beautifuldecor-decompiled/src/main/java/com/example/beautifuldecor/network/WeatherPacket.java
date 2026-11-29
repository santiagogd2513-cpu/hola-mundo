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
      return new WeatherPacket(buffer.readBoolean(), buffer.m_130242_(), buffer.readFloat(), buffer.m_130258_(), buffer.m_130258_());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeBoolean(this.cloudy);
      buffer.m_130130_(this.hailLevel);
      buffer.writeFloat(this.windDeg);
      buffer.m_130103_(this.ticksUntilArrival);
      buffer.m_130103_(this.totalTicks);
   }

   public static void handle(WeatherPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         WeatherState.setClient(packet.cloudy, packet.hailLevel);
         Minecraft minecraft = Minecraft.m_91087_();
         long now = minecraft.f_91073_ != null ? minecraft.f_91073_.m_46467_() : 0L;
         WeatherState.setClientFront(packet.windDeg, packet.ticksUntilArrival, packet.totalTicks, now);
      }));
      context.setPacketHandled(true);
   }
}
