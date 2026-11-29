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
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null
         && event.getEntity() == minecraft.player
         && minecraft.player.getVehicle() instanceof TrainCarEntity car
         && car.variant().isLoco()
         && car.getPassengers().indexOf(minecraft.player) == 0) {
         Input input = event.getInput();
         int flags = 0;
         if (input.up) {
            flags |= 1;
         }

         if (input.down) {
            flags |= 2;
         }

         if (input.jumping) {
            flags |= 4;
         }

         if (flags != lastFlags || ++sinceSend >= 5) {
            ModMessages.CHANNEL.sendToServer(new TrainInputPacket(car.getId(), flags));
            lastFlags = flags;
            sinceSend = 0;
         }

         input.up = false;
         input.down = false;
         input.jumping = false;
         input.forwardImpulse = 0.0F;
         input.leftImpulse = 0.0F;
      } else {
         lastFlags = -1;
      }
   }
}
