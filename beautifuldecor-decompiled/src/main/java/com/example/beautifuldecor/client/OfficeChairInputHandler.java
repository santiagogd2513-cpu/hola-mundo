package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.SeatEntity;
import com.example.beautifuldecor.init.ModBlocks;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.OfficeChairTurnPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class OfficeChairInputHandler {
   private OfficeChairInputHandler() {
   }

   @SubscribeEvent
   public static void onKeyInput(Key event) {
      if (event.getAction() == 1) {
         int turn;
         if (event.getKey() == 65) {
            turn = -1;
         } else {
            if (event.getKey() != 68) {
               return;
            }

            turn = 1;
         }

         Minecraft minecraft = Minecraft.m_91087_();
         if (minecraft.f_91080_ == null && minecraft.f_91074_ != null && minecraft.f_91074_.m_20202_() instanceof SeatEntity seat) {
            if (minecraft.f_91073_ != null
               && seat.getAnchorPos() != null
               && minecraft.f_91073_.m_8055_(seat.getAnchorPos()).m_60713_((Block)ModBlocks.OFFICE_CHAIR.get())) {
               ModMessages.CHANNEL.sendToServer(new OfficeChairTurnPacket(turn));
            }
         }
      }
   }
}
