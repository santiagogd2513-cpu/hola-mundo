package com.example.beautifuldecor.client;

import com.example.beautifuldecor.config.ModClientConfig;
import com.example.beautifuldecor.entity.SkinnableVehicle;
import com.example.beautifuldecor.entity.VehicleEntity;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.VehicleActionPacket;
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
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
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
public final class VehicleClientEvents {
   private static final Map<Integer, VehicleEngineSound> ENGINE_SOUNDS = new HashMap<>();
   private static final Map<Integer, VehicleSirenSound> SIRENS = new HashMap<>();

   private VehicleClientEvents() {
   }

   private static VehicleEntity ridden(Minecraft minecraft) {
      return minecraft.player != null && minecraft.player.getVehicle() instanceof VehicleEntity vehicle && !vehicle.isRemoved() ? vehicle : null;
   }

   private static VehicleEntity driven(Minecraft minecraft) {
      VehicleEntity vehicle = ridden(minecraft);
      return vehicle != null && vehicle.getControllingPassenger() == minecraft.player ? vehicle : null;
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      VehicleEntity vehicle = driven(minecraft);
      if (vehicle != null && event.getEntity() == minecraft.player) {
         Input input = event.getInput();
         vehicle.setRiderInput(input.up, input.down, input.left, input.right, input.jumping);
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.player != null && minecraft.level != null) {
            VehicleEntity vehicle = driven(minecraft);
            boolean keysOn = vehicle != null && keysActive(vehicle);

            while (VehicleKeys.LIGHT.consumeClick()) {
               if (keysOn && minecraft.screen == null) {
                  ModMessages.CHANNEL.sendToServer(new VehicleActionPacket(vehicle.getId(), 0));
               }
            }

            while (VehicleKeys.HORN.consumeClick()) {
               if (keysOn && minecraft.screen == null) {
                  ModMessages.CHANNEL.sendToServer(new VehicleActionPacket(vehicle.getId(), 1));
               }
            }

            updateEngineSounds(minecraft);
         } else {
            stopAllEngineSounds(minecraft);
         }
      }
   }

   public static boolean keysActive(VehicleEntity vehicle) {
      return !vehicle.hasCabButtons() || ModClientConfig.vehicleKeys();
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         Player player = event.player;
         if (player == minecraft.player && player.getVehicle() instanceof VehicleEntity moto) {
            float var8 = moto.getSpec().lookLimit();
            float delta = moto.getYawDelta();
            if (delta != 0.0F) {
               player.setYRot(player.getYRot() + delta);
               player.setYHeadRot(player.getYHeadRot() + delta);
            }

            float relative = Mth.wrapDegrees(player.getYRot() - moto.getYRot());
            float clamped = Mth.clamp(relative, -var8, var8);
            if (clamped != relative) {
               player.yRotO += clamped - relative;
               player.setYRot(player.getYRot() + clamped - relative);
            }

            player.setYBodyRot(moto.getYRot());
            player.setYHeadRot(player.getYRot());
         }
      }
   }

   @SubscribeEvent
   public static void onFov(ComputeFov event) {
      VehicleEntity vehicle = driven(Minecraft.getInstance());
      if (vehicle != null) {
         float k = Mth.clamp(Math.abs(vehicle.getVisualSpeed()) / vehicle.getMaxSpeed(), 0.0F, 1.0F);
         event.setFOV(event.getFOV() + vehicle.getSpec().fovBoost() * k * k);
      }
   }

   @SubscribeEvent
   public static void renderSpeedometer(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.getInstance();
         VehicleEntity moto = driven(minecraft);
         if (moto != null && !minecraft.options.hideGui) {
            GuiGraphics graphics = event.getGuiGraphics();
            int width = event.getWindow().getGuiScaledWidth();
            int height = event.getWindow().getGuiScaledHeight();
            float blocksPerSecond = Math.abs(moto.getVisualSpeed()) * 72.0F;
            float fraction = Mth.clamp(Math.abs(moto.getVisualSpeed()) / moto.getMaxSpeed(), 0.0F, 1.0F);
            String speed = Component.translatable("hud.beautifuldecor.motorcycle_speed", new Object[]{String.valueOf(Math.round(blocksPerSecond))}).getString();
            int y = height / 2 + 34;
            graphics.drawString(minecraft.font, speed, (width - minecraft.font.width(speed)) / 2, y, -1, true);
            int barWidth = 82;
            int x0 = (width - barWidth) / 2;
            int y0 = y + 11;
            graphics.fill(x0 - 1, y0 - 1, x0 + barWidth + 1, y0 + 5, -15724524);
            int filled = Math.round(barWidth * fraction);
            graphics.fill(x0, y0, x0 + barWidth, y0 + 4, -14013904);
            graphics.fill(x0, y0, x0 + filled, y0 + 4, fraction > 0.9F ? -42428 : -3140580);
            String light = Component.translatable(moto.isLightOn() ? "hud.beautifuldecor.motorcycle_light_on" : "hud.beautifuldecor.motorcycle_light_off")
               .getString();
            graphics.drawString(minecraft.font, light, (width - minecraft.font.width(light)) / 2, y0 + 8, moto.isLightOn() ? -5728 : -6645082, true);
            String controls = !keysActive(moto)
               ? Component.translatable("hud.beautifuldecor.cab_buttons_hint").getString()
               : Component.translatable(
                     "hud.beautifuldecor.motorcycle_controls", new Object[]{VehicleKeys.LIGHT.getTranslatedKeyMessage().getString(), VehicleKeys.HORN.getTranslatedKeyMessage().getString()}
                  )
                  .getString();
            graphics.drawString(minecraft.font, controls, Math.max(6, (width - minecraft.font.width(controls)) / 2), height - 58, -4671292, true);
         }
      }
   }

   private static void updateEngineSounds(Minecraft minecraft) {
      for (Entity entity : minecraft.level.entitiesForRendering()) {
         if (entity instanceof SkinnableVehicle vehicle && vehicle.isSirenOn() && !entity.isRemoved() && !SIRENS.containsKey(entity.getId())) {
            VehicleSirenSound siren = new VehicleSirenSound(entity, vehicle);
            SIRENS.put(entity.getId(), siren);
            minecraft.getSoundManager().play(siren);
         }
      }

      SIRENS.values().removeIf(s -> {
         if (s.isFinished()) {
            minecraft.getSoundManager().stop(s);
            return true;
         } else {
            return false;
         }
      });

      for (Entity entityx : minecraft.level.entitiesForRendering()) {
         if (entityx instanceof VehicleEntity vehicle
            && vehicle.isVehicle()
            && !vehicle.isRemoved()
            && vehicle.getEngineLoop() != null
            && !ENGINE_SOUNDS.containsKey(vehicle.getId())) {
            VehicleEngineSound sound = new VehicleEngineSound(vehicle, vehicle.getEngineLoop());
            ENGINE_SOUNDS.put(vehicle.getId(), sound);
            minecraft.getSoundManager().play(sound);
         }
      }

      Iterator<Entry<Integer, VehicleEngineSound>> iterator = ENGINE_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         VehicleEngineSound sound = iterator.next().getValue();
         if (sound.isFinished()) {
            minecraft.getSoundManager().stop(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllEngineSounds(Minecraft minecraft) {
      for (VehicleEngineSound sound : ENGINE_SOUNDS.values()) {
         minecraft.getSoundManager().stop(sound);
      }

      ENGINE_SOUNDS.clear();

      for (VehicleSirenSound sound : SIRENS.values()) {
         minecraft.getSoundManager().stop(sound);
      }

      SIRENS.clear();
   }
}
