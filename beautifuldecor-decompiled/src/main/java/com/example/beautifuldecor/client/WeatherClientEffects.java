package com.example.beautifuldecor.client;

import com.example.beautifuldecor.weather.WeatherState;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "beautifuldecor",
   value = {Dist.CLIENT}
)
public final class WeatherClientEffects {
   private static final Random RNG = new Random();

   private WeatherClientEffects() {
   }

   @SubscribeEvent
   public static void onFogColor(ComputeFogColor event) {
      Minecraft mc = Minecraft.m_91087_();
      long now = mc.f_91073_ != null ? mc.f_91073_.m_46467_() : 0L;
      boolean desert = isDesert(mc);
      boolean front = WeatherState.frontActiveClient(now);
      float progress = WeatherState.frontProgressClient(now);
      boolean cloudyOrFront = WeatherState.isCloudyClient() || front;
      if (cloudyOrFront) {
         float gray = (event.getRed() + event.getGreen() + event.getBlue()) / 3.0F;
         float t = front ? 0.55F * progress : 0.55F;
         if (desert) {
            event.setRed(event.getRed() * (1.0F - t) + gray * 0.85F * t);
            event.setGreen(event.getGreen() * (1.0F - t) + gray * 0.62F * t);
            event.setBlue(event.getBlue() * (1.0F - t) + gray * 0.4F * t);
         } else {
            event.setRed(event.getRed() * (1.0F - t) + gray * 0.75F * t);
            event.setGreen(event.getGreen() * (1.0F - t) + gray * 0.75F * t);
            event.setBlue(event.getBlue() * (1.0F - t) + gray * 0.8F * t);
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91073_ != null && mc.f_91074_ != null) {
            Player player = mc.f_91074_;
            boolean desert = isDesert(mc);
            long now = mc.f_91073_.m_46467_();
            if (WeatherState.frontActiveClient(now)) {
               spawnApproachingClouds(mc, player, WeatherState.frontProgressClient(now));
            }

            int hail = WeatherState.hailLevelClient();
            boolean rainingVanilla = mc.f_91073_.m_46758_(player.m_20183_()) || mc.f_91073_.m_46722_(1.0F) > 0.05F;
            if (hail != 0 || desert && rainingVanilla) {
               int count = hail != 0 ? 3 + hail * 3 : 4;

               for (int i = 0; i < count; i++) {
                  double x = player.m_20185_() + (RNG.nextDouble() - 0.5) * 20.0;
                  double z = player.m_20189_() + (RNG.nextDouble() - 0.5) * 20.0;
                  BlockPos column = new BlockPos((int)x, player.m_146904_(), (int)z);
                  if (mc.f_91073_.m_45527_(column)) {
                     double y = player.m_20186_() + 10.0 + RNG.nextDouble() * 4.0;
                     if (desert) {
                        double driftX = (RNG.nextDouble() - 0.5) * 0.6;
                        double driftZ = (RNG.nextDouble() - 0.5) * 0.6;
                        mc.f_91073_.m_7106_(ParticleTypes.f_123777_, x, y - 6.0, z, driftX, -0.05, driftZ);
                     } else {
                        mc.f_91073_.m_7106_(ParticleTypes.f_123754_, x, y, z, 0.0, -0.9 - 0.3 * hail, 0.0);
                     }
                  }
               }
            }
         }
      }
   }

   private static void spawnApproachingClouds(Minecraft mc, Player player, float progress) {
      if (!(RNG.nextFloat() > 0.5F)) {
         float windDeg = WeatherState.windDegClient();
         double rad = Math.toRadians(windDeg);
         double distance = 70.0 - 40.0 * progress;
         double dx = -Math.sin(rad) * distance;
         double dz = Math.cos(rad) * distance;
         double x = player.m_20185_() + dx + (RNG.nextDouble() - 0.5) * 16.0;
         double z = player.m_20189_() + dz + (RNG.nextDouble() - 0.5) * 16.0;
         double y = player.m_20186_() + 22.0 + RNG.nextDouble() * 10.0;
         double speed = 0.08 + 0.05 * progress;
         double vx = Math.sin(rad) * speed;
         double vz = -Math.cos(rad) * speed;

         for (int i = 0; i < 2; i++) {
            mc.f_91073_.m_7106_(ParticleTypes.f_123796_, x + (RNG.nextDouble() - 0.5) * 6.0, y, z + (RNG.nextDouble() - 0.5) * 6.0, vx, 0.0, vz);
         }
      }
   }

   private static boolean isDesert(Minecraft mc) {
      if (mc.f_91073_ != null && mc.f_91074_ != null) {
         Holder<Biome> biomeHolder = mc.f_91073_.m_204166_(mc.f_91074_.m_20183_());
         return biomeHolder.m_203565_(Biomes.f_48203_)
            || biomeHolder.m_203565_(Biomes.f_48159_)
            || biomeHolder.m_203565_(Biomes.f_48194_)
            || biomeHolder.m_203565_(Biomes.f_186753_);
      } else {
         return false;
      }
   }
}
