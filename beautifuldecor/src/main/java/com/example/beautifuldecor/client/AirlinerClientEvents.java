package com.example.beautifuldecor.client;

import com.example.beautifuldecor.config.ModClientConfig;
import com.example.beautifuldecor.entity.AirlinerEntity;
import com.example.beautifuldecor.network.AirlinerActionPacket;
import com.example.beautifuldecor.network.ModMessages;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class AirlinerClientEvents {
   private static final Map<Integer, AirlinerEngineSound> ENGINE_SOUNDS = new HashMap<>();

   private AirlinerClientEvents() {
   }

   public static AirlinerEntity ridden(Minecraft minecraft) {
      return minecraft.player != null && minecraft.player.getVehicle() instanceof AirlinerEntity airliner && !airliner.isRemoved() ? airliner : null;
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      AirlinerEntity airliner = ridden(minecraft);
      if (airliner != null && event.getEntity() == minecraft.player) {
         Input input = event.getInput();
         if (airliner.getControllingPassenger() == minecraft.player) {
            airliner.setRiderInput(input.up, input.down, input.left, input.right, input.jumping, input.shiftKeyDown);
         }

         input.shiftKeyDown = false;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (event.phase != Phase.START) {
         if (minecraft.player != null && minecraft.level != null) {
            AirlinerEntity airliner = ridden(minecraft);

            while (AirlinerKeys.GEAR.consumeClick()) {
               if (airliner != null && airliner.getControllingPassenger() == minecraft.player && minecraft.screen == null && ModClientConfig.vehicleKeys()) {
                  ModMessages.CHANNEL.sendToServer(new AirlinerActionPacket(airliner.getId(), 1));
               }
            }

            updateEngineSounds(minecraft);
         } else {
            stopAllSounds(minecraft);
         }
      } else {
         AirlinerEntity piloted = ridden(minecraft);
         if (piloted != null && piloted.getControllingPassenger() == minecraft.player && minecraft.options.keySwapOffhand.getKey().equals(AirlinerKeys.GEAR.getKey())) {
            while (minecraft.options.keySwapOffhand.consumeClick()) {
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         Player player = event.player;
         if (player == minecraft.player && player.getVehicle() instanceof AirlinerEntity airliner) {
            float yaw = airliner.getYawDelta();
            if (yaw != 0.0F) {
               player.setYRot(player.getYRot() + yaw);
               player.setYHeadRot(player.getYHeadRot() + yaw);
            }

            float pitch = airliner.getPitchDelta();
            if (pitch != 0.0F) {
               player.setXRot(Mth.clamp(player.getXRot() + pitch, -90.0F, 90.0F));
            }

            player.setYBodyRot(airliner.getYRot());
            player.setYHeadRot(player.getYRot());
         }
      }
   }

   @SubscribeEvent
   public static void renderHud(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.getInstance();
         AirlinerEntity airliner = ridden(minecraft);
         if (airliner != null && !minecraft.options.hideGui) {
            GuiGraphics graphics = event.getGuiGraphics();
            int width = event.getWindow().getGuiScaledWidth();
            int height = event.getWindow().getGuiScaledHeight();
            int y = height / 2 + 34;
            boolean pilot = airliner.getControllingPassenger() == minecraft.player;
            String status;
            if (pilot && airliner.getRpm() < 0.6F) {
               status = Component.translatable("hud.beautifuldecor.airliner_spooling").getString();
            } else {
               String gear = Component.translatable(
                     airliner.isGearUp() ? "hud.beautifuldecor.airliner_gear_word_up" : "hud.beautifuldecor.airliner_gear_word_down"
                  )
                  .getString();
               status = Component.translatable(
                     "hud.beautifuldecor.airliner_status",
                     new Object[]{String.valueOf(Math.round(airliner.getY())), String.valueOf(Math.round(airliner.getVisualSpeed() * 72.0F)), gear}
                  )
                  .getString();
            }

            graphics.drawString(minecraft.font, status, (width - minecraft.font.width(status)) / 2, y, -1, true);
            String exit = HelicopterKeys.EXIT.getTranslatedKeyMessage().getString();
            String controls = pilot && !ModClientConfig.vehicleKeys()
               ? Component.translatable("hud.beautifuldecor.airliner_controls_lever", new Object[]{exit}).getString()
               : (
                  pilot
                     ? Component.translatable("hud.beautifuldecor.airliner_controls", new Object[]{AirlinerKeys.GEAR.getTranslatedKeyMessage().getString(), exit}).getString()
                     : Component.translatable("hud.beautifuldecor.airliner_passenger", new Object[]{exit}).getString()
               );
            graphics.drawString(minecraft.font, controls, Math.max(6, (width - minecraft.font.width(controls)) / 2), height - 58, -4671292, true);
         }
      }
   }

   private static void updateEngineSounds(Minecraft minecraft) {
      for (Entity entity : minecraft.level.entitiesForRendering()) {
         if (entity instanceof AirlinerEntity airliner
            && !airliner.isRemoved()
            && airliner.isVehicle()
            && airliner.distanceToSqr(minecraft.player) < 25600.0
            && !ENGINE_SOUNDS.containsKey(airliner.getId())) {
            AirlinerEngineSound sound = new AirlinerEngineSound(airliner);
            ENGINE_SOUNDS.put(airliner.getId(), sound);
            minecraft.getSoundManager().play(sound);
         }
      }

      Iterator<Entry<Integer, AirlinerEngineSound>> iterator = ENGINE_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         AirlinerEngineSound sound = iterator.next().getValue();
         if (sound.isFinished() || sound.isStopped()) {
            minecraft.getSoundManager().stop(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllSounds(Minecraft minecraft) {
      for (AirlinerEngineSound sound : ENGINE_SOUNDS.values()) {
         minecraft.getSoundManager().stop(sound);
      }

      ENGINE_SOUNDS.clear();
   }
}
