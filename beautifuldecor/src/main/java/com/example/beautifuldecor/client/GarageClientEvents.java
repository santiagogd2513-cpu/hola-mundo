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
         Minecraft minecraft = Minecraft.getInstance();
         HsAudioPlayer.get().tick(minecraft);
         TvPlayback.tick(minecraft);
         AdPlayback.tick(minecraft);
         VehicleRadioClient.tick(minecraft);
         RadioBlockClient.tick(minecraft);

         while (VehicleKeys.RADIO.consumeClick()) {
            if (minecraft.player == null || !(minecraft.player.getVehicle() instanceof VehicleEntity ve && !VehicleClientEvents.keysActive(ve))) {
               VehicleRadioScreen.tryOpen(minecraft);
            }
         }

         while (GarageKeys.COLORS.consumeClick()) {
            if (minecraft.player != null && minecraft.level != null && minecraft.screen == null) {
               HitResult hit = minecraft.hitResult;
               double blockDistance = 1.0 / 0.0;
               if (hit instanceof BlockHitResult near && hit.getType() == Type.BLOCK) {
                  BlockState nearState = minecraft.level.getBlockState(near.getBlockPos());
                  if (nearState.getBlock() instanceof GarageDoorBlock || HsComputers.isHsComputer(nearState)) {
                     blockDistance = minecraft.player.getEyePosition(1.0F).distanceTo(near.getLocation());
                  }
               }

               if (!VehicleColorScreen.tryOpen(minecraft, blockDistance) && hit instanceof BlockHitResult blockHit && hit.getType() == Type.BLOCK) {
                  BlockState state = minecraft.level.getBlockState(blockHit.getBlockPos());
                  if (state.getBlock() instanceof GarageDoorBlock) {
                     BlockPos origin = GarageDoorBlock.originOf(blockHit.getBlockPos(), state);
                     minecraft.setScreen(new GarageColorScreen(origin, GarageDoorBlock.colorsAt(minecraft.level, blockHit.getBlockPos(), state)));
                  } else if (HsComputers.isHsComputer(state)) {
                     if (HsComputers.isOn(state)) {
                        HsBrowserScreen.open(minecraft, blockHit.getBlockPos());
                     } else {
                        minecraft.player.displayClientMessage(Component.translatable("message.beautifuldecor.browser.off"), true);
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
