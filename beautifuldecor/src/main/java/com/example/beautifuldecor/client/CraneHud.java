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
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.player.getVehicle() instanceof CraneEntity crane && !mc.player.isSecondaryUseActive()) {
            int idx = crane.buttonUnderCrosshair(mc.player);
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
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.keyUse.isDown()) {
            held = false;
         }

         if (mc.player != null && mc.player.getVehicle() instanceof CraneEntity crane) {
            int idx = crane.buttonUnderCrosshair(mc.player);
            if (idx >= 0 && (idx != last || mc.player.tickCount % 30 == 0)) {
               mc.player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_btn_" + idx), true);
            }

            last = idx;
         } else {
            last = -1;
         }
      }
   }
}
