package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.GarageDoorBlock;
import com.example.beautifuldecor.block.HsComputers;
import com.example.beautifuldecor.entity.VehicleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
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
public final class GarageClientEvents {
   private GarageClientEvents() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.m_91087_();
         HsAudioPlayer.get().tick(minecraft);
         TvPlayback.tick(minecraft);
         AdPlayback.tick(minecraft);
         VehicleRadioClient.tick(minecraft);
         RadioBlockClient.tick(minecraft);

         while (VehicleKeys.RADIO.m_90859_()) {
            if (minecraft.f_91074_ == null || !(minecraft.f_91074_.m_20202_() instanceof VehicleEntity ve && !VehicleClientEvents.keysActive(ve))) {
               VehicleRadioScreen.tryOpen(minecraft);
            }
         }

         while (GarageKeys.COLORS.m_90859_()) {
            if (minecraft.f_91074_ != null && minecraft.f_91073_ != null && minecraft.f_91080_ == null) {
               HitResult hit = minecraft.f_91077_;
               double blockDistance = 1.0 / 0.0;
               if (hit instanceof BlockHitResult near && hit.m_6662_() == Type.BLOCK) {
                  BlockState nearState = minecraft.f_91073_.m_8055_(near.m_82425_());
                  if (nearState.m_60734_() instanceof GarageDoorBlock || HsComputers.isHsComputer(nearState)) {
                     blockDistance = minecraft.f_91074_.m_20299_(1.0F).m_82554_(near.m_82450_());
                  }
               }

               if (!VehicleColorScreen.tryOpen(minecraft, blockDistance) && hit instanceof BlockHitResult blockHit && hit.m_6662_() == Type.BLOCK) {
                  BlockState state = minecraft.f_91073_.m_8055_(blockHit.m_82425_());
                  if (state.m_60734_() instanceof GarageDoorBlock) {
                     BlockPos origin = GarageDoorBlock.originOf(blockHit.m_82425_(), state);
                     minecraft.m_91152_(new GarageColorScreen(origin, GarageDoorBlock.colorsAt(minecraft.f_91073_, blockHit.m_82425_(), state)));
                  } else if (HsComputers.isHsComputer(state)) {
                     if (HsComputers.isOn(state)) {
                        HsBrowserScreen.open(minecraft, blockHit.m_82425_());
                     } else {
                        minecraft.f_91074_.m_5661_(Component.m_237115_("message.beautifuldecor.browser.off"), true);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      HsBrowserScreen.reset();
      TvPlayback.reset();
      AdPlayback.reset();
      VehiclePaintTextures.reset();
      VehicleRadioClient.reset();
      RadioBlockClient.reset();
   }
}
