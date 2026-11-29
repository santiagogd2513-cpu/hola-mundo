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
      return minecraft.f_91074_ != null && minecraft.f_91074_.m_20202_() instanceof VehicleEntity vehicle && !vehicle.m_213877_() ? vehicle : null;
   }

   private static VehicleEntity driven(Minecraft minecraft) {
      VehicleEntity vehicle = ridden(minecraft);
      return vehicle != null && vehicle.m_6688_() == minecraft.f_91074_ ? vehicle : null;
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.m_91087_();
      VehicleEntity vehicle = driven(minecraft);
      if (vehicle != null && event.getEntity() == minecraft.f_91074_) {
         Input input = event.getInput();
         vehicle.setRiderInput(input.f_108568_, input.f_108569_, input.f_108570_, input.f_108571_, input.f_108572_);
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.m_91087_();
         if (minecraft.f_91074_ != null && minecraft.f_91073_ != null) {
            VehicleEntity vehicle = driven(minecraft);
            boolean keysOn = vehicle != null && keysActive(vehicle);

            while (VehicleKeys.LIGHT.m_90859_()) {
               if (keysOn && minecraft.f_91080_ == null) {
                  ModMessages.CHANNEL.sendToServer(new VehicleActionPacket(vehicle.m_19879_(), 0));
               }
            }

            while (VehicleKeys.HORN.m_90859_()) {
               if (keysOn && minecraft.f_91080_ == null) {
                  ModMessages.CHANNEL.sendToServer(new VehicleActionPacket(vehicle.m_19879_(), 1));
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
         Minecraft minecraft = Minecraft.m_91087_();
         Player player = event.player;
         if (player == minecraft.f_91074_ && player.m_20202_() instanceof VehicleEntity moto) {
            float var8 = moto.getSpec().lookLimit();
            float delta = moto.getYawDelta();
            if (delta != 0.0F) {
               player.m_146922_(player.m_146908_() + delta);
               player.m_5616_(player.m_6080_() + delta);
            }

            float relative = Mth.m_14177_(player.m_146908_() - moto.m_146908_());
            float clamped = Mth.m_14036_(relative, -var8, var8);
            if (clamped != relative) {
               player.f_19859_ += clamped - relative;
               player.m_146922_(player.m_146908_() + clamped - relative);
            }

            player.m_5618_(moto.m_146908_());
            player.m_5616_(player.m_146908_());
         }
      }
   }

   @SubscribeEvent
   public static void onFov(ComputeFov event) {
      VehicleEntity vehicle = driven(Minecraft.m_91087_());
      if (vehicle != null) {
         float k = Mth.m_14036_(Math.abs(vehicle.getVisualSpeed()) / vehicle.getMaxSpeed(), 0.0F, 1.0F);
         event.setFOV(event.getFOV() + vehicle.getSpec().fovBoost() * k * k);
      }
   }

   @SubscribeEvent
   public static void renderSpeedometer(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.m_91087_();
         VehicleEntity moto = driven(minecraft);
         if (moto != null && !minecraft.f_91066_.f_92062_) {
            GuiGraphics graphics = event.getGuiGraphics();
            int width = event.getWindow().m_85445_();
            int height = event.getWindow().m_85446_();
            float blocksPerSecond = Math.abs(moto.getVisualSpeed()) * 72.0F;
            float fraction = Mth.m_14036_(Math.abs(moto.getVisualSpeed()) / moto.getMaxSpeed(), 0.0F, 1.0F);
            String speed = Component.m_237110_("hud.beautifuldecor.motorcycle_speed", new Object[]{String.valueOf(Math.round(blocksPerSecond))}).getString();
            int y = height / 2 + 34;
            graphics.m_280056_(minecraft.f_91062_, speed, (width - minecraft.f_91062_.m_92895_(speed)) / 2, y, -1, true);
            int barWidth = 82;
            int x0 = (width - barWidth) / 2;
            int y0 = y + 11;
            graphics.m_280509_(x0 - 1, y0 - 1, x0 + barWidth + 1, y0 + 5, -15724524);
            int filled = Math.round(barWidth * fraction);
            graphics.m_280509_(x0, y0, x0 + barWidth, y0 + 4, -14013904);
            graphics.m_280509_(x0, y0, x0 + filled, y0 + 4, fraction > 0.9F ? -42428 : -3140580);
            String light = Component.m_237115_(moto.isLightOn() ? "hud.beautifuldecor.motorcycle_light_on" : "hud.beautifuldecor.motorcycle_light_off")
               .getString();
            graphics.m_280056_(minecraft.f_91062_, light, (width - minecraft.f_91062_.m_92895_(light)) / 2, y0 + 8, moto.isLightOn() ? -5728 : -6645082, true);
            String controls = !keysActive(moto)
               ? Component.m_237115_("hud.beautifuldecor.cab_buttons_hint").getString()
               : Component.m_237110_(
                     "hud.beautifuldecor.motorcycle_controls", new Object[]{VehicleKeys.LIGHT.m_90863_().getString(), VehicleKeys.HORN.m_90863_().getString()}
                  )
                  .getString();
            graphics.m_280056_(minecraft.f_91062_, controls, Math.max(6, (width - minecraft.f_91062_.m_92895_(controls)) / 2), height - 58, -4671292, true);
         }
      }
   }

   private static void updateEngineSounds(Minecraft minecraft) {
      for (Entity entity : minecraft.f_91073_.m_104735_()) {
         if (entity instanceof SkinnableVehicle vehicle && vehicle.isSirenOn() && !entity.m_213877_() && !SIRENS.containsKey(entity.m_19879_())) {
            VehicleSirenSound siren = new VehicleSirenSound(entity, vehicle);
            SIRENS.put(entity.m_19879_(), siren);
            minecraft.m_91106_().m_120367_(siren);
         }
      }

      SIRENS.values().removeIf(s -> {
         if (s.isFinished()) {
            minecraft.m_91106_().m_120399_(s);
            return true;
         } else {
            return false;
         }
      });

      for (Entity entityx : minecraft.f_91073_.m_104735_()) {
         if (entityx instanceof VehicleEntity vehicle
            && vehicle.m_20160_()
            && !vehicle.m_213877_()
            && vehicle.getEngineLoop() != null
            && !ENGINE_SOUNDS.containsKey(vehicle.m_19879_())) {
            VehicleEngineSound sound = new VehicleEngineSound(vehicle, vehicle.getEngineLoop());
            ENGINE_SOUNDS.put(vehicle.m_19879_(), sound);
            minecraft.m_91106_().m_120367_(sound);
         }
      }

      Iterator<Entry<Integer, VehicleEngineSound>> iterator = ENGINE_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         VehicleEngineSound sound = iterator.next().getValue();
         if (sound.isFinished()) {
            minecraft.m_91106_().m_120399_(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllEngineSounds(Minecraft minecraft) {
      for (VehicleEngineSound sound : ENGINE_SOUNDS.values()) {
         minecraft.m_91106_().m_120399_(sound);
      }

      ENGINE_SOUNDS.clear();

      for (VehicleSirenSound sound : SIRENS.values()) {
         minecraft.m_91106_().m_120399_(sound);
      }

      SIRENS.clear();
   }
}
