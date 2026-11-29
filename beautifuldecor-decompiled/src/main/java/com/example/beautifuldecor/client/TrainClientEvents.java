package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.TrainInputPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class TrainClientEvents {
   private static int lastFlags = -1;
   private static int sinceSend;

   private TrainClientEvents() {
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.m_91087_();
      if (minecraft.f_91074_ != null
         && event.getEntity() == minecraft.f_91074_
         && minecraft.f_91074_.m_20202_() instanceof TrainCarEntity car
         && car.variant().isLoco()
         && car.m_20197_().indexOf(minecraft.f_91074_) == 0) {
         Input input = event.getInput();
         int flags = 0;
         if (input.f_108568_) {
            flags |= 1;
         }

         if (input.f_108569_) {
            flags |= 2;
         }

         if (input.f_108572_) {
            flags |= 4;
         }

         if (flags != lastFlags || ++sinceSend >= 5) {
            ModMessages.CHANNEL.sendToServer(new TrainInputPacket(car.m_19879_(), flags));
            lastFlags = flags;
            sinceSend = 0;
         }

         input.f_108568_ = false;
         input.f_108569_ = false;
         input.f_108572_ = false;
         input.f_108567_ = 0.0F;
         input.f_108566_ = 0.0F;
      } else {
         lastFlags = -1;
      }
   }
}
