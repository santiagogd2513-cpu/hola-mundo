package com.example.beautifuldecor.client;

import com.example.beautifuldecor.config.ModClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class TunnelDarkness {
   private static double original = -1.0;
   private static double factor;
   private static boolean checkedLeftover;

   private TunnelDarkness() {
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.m_91087_();
         if (!checkedLeftover && mc.f_91066_ != null) {
            checkedLeftover = true;
            double saved = (Double)ModClientConfig.SAVED_GAMMA.get();
            if (saved >= 0.0) {
               mc.f_91066_.m_231927_().m_231514_(saved);
               ModClientConfig.SAVED_GAMMA.set(-1.0);
               ModClientConfig.SPEC.save();
            }
         }

         LocalPlayer p = mc.f_91074_;
         boolean on = (Boolean)ModClientConfig.TUNNEL_DARK.get() && p != null && mc.f_91073_ != null && mc.f_91073_.m_6042_().f_223549_() && !p.m_5833_();
         double target = 0.0;
         if (on) {
            int sky = mc.f_91073_.m_45517_(LightLayer.SKY, p.m_20183_().m_7494_());
            target = sky <= 2 ? 1.0 : (sky >= 9 ? 0.0 : (9 - sky) / 7.0);
         }

         factor = factor + (target - factor) * 0.06;
         if (!on && factor < 0.01) {
            factor = 0.0;
         }

         if (factor > 0.01) {
            if (original < 0.0) {
               original = (Double)mc.f_91066_.m_231927_().m_231551_();
               ModClientConfig.SAVED_GAMMA.set(original);
               ModClientConfig.SPEC.save();
            }

            double amount = (Double)ModClientConfig.TUNNEL_AMOUNT.get();
            mc.f_91066_.m_231927_().m_231514_(Math.max(0.0, original * (1.0 - amount * factor)));
         } else if (original >= 0.0) {
            restore(mc);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      restore(Minecraft.m_91087_());
      factor = 0.0;
   }

   private static void restore(Minecraft mc) {
      if (original >= 0.0) {
         mc.f_91066_.m_231927_().m_231514_(original);
         original = -1.0;
         ModClientConfig.SAVED_GAMMA.set(-1.0);
         ModClientConfig.SPEC.save();
      }
   }
}
