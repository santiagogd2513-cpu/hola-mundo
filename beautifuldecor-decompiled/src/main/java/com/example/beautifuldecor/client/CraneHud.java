package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.CraneEntity;
import com.example.beautifuldecor.network.CraneButtonPacket;
import com.example.beautifuldecor.network.ModMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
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
public final class CraneHud {
   private static int last = -1;
   private static boolean held;

   private CraneHud() {
   }

   @SubscribeEvent
   public static void onUse(InteractionKeyMappingTriggered event) {
      if (event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91074_ != null && mc.f_91074_.m_20202_() instanceof CraneEntity crane && !mc.f_91074_.m_36341_()) {
            int idx = crane.buttonUnderCrosshair(mc.f_91074_);
            if (idx >= 0) {
               event.setCanceled(true);
               event.setSwingHand(false);
               boolean oneShot = idx == 0 || idx == 1 || idx == 10;
               if (oneShot) {
                  if (held) {
                     return;
                  }

                  held = true;
               }

               ModMessages.CHANNEL.sendToServer(new CraneButtonPacket(idx));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.m_91087_();
         if (!mc.f_91066_.f_92095_.m_90857_()) {
            held = false;
         }

         if (mc.f_91074_ != null && mc.f_91074_.m_20202_() instanceof CraneEntity crane) {
            int idx = crane.buttonUnderCrosshair(mc.f_91074_);
            if (idx >= 0 && (idx != last || mc.f_91074_.f_19797_ % 30 == 0)) {
               mc.f_91074_.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_btn_" + idx), true);
            }

            last = idx;
         } else {
            last = -1;
         }
      }
   }
}
