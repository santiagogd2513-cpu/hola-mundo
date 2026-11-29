package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.AirlinerEntity;
import com.example.beautifuldecor.entity.HelicopterEntity;
import com.example.beautifuldecor.network.AirlinerActionPacket;
import com.example.beautifuldecor.network.HelicopterActionPacket;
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
public final class HelicopterClientEvents {
   private static final Map<Integer, HelicopterRotorSound> ROTOR_SOUNDS = new HashMap<>();
   private static final float LOOK_LIMIT = 150.0F;

   private HelicopterClientEvents() {
   }

   private static HelicopterEntity ridden(Minecraft minecraft) {
      return minecraft.player != null && minecraft.player.getVehicle() instanceof HelicopterEntity helicopter && !helicopter.isRemoved() ? helicopter : null;
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      HelicopterEntity helicopter = ridden(minecraft);
      if (helicopter != null && event.getEntity() == minecraft.player) {
         Input input = event.getInput();
         if (helicopter.getControllingPassenger() == minecraft.player) {
            helicopter.setRiderInput(input.up, input.down, input.left, input.right, input.jumping, input.shiftKeyDown);
         }

         input.shiftKeyDown = false;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.player != null && minecraft.level != null) {
            HelicopterEntity helicopter = ridden(minecraft);
            AirlinerEntity airliner = AirlinerClientEvents.ridden(minecraft);

            while (HelicopterKeys.EXIT.consumeClick()) {
               if (helicopter != null && minecraft.screen == null) {
                  ModMessages.CHANNEL.sendToServer(new HelicopterActionPacket(helicopter.getId(), 0));
               } else if (airliner != null && minecraft.screen == null) {
                  ModMessages.CHANNEL.sendToServer(new AirlinerActionPacket(airliner.getId(), 0));
               }
            }

            updateRotorSounds(minecraft);
         } else {
            stopAllRotorSounds(minecraft);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         Player player = event.player;
         if (player == minecraft.player && player.getVehicle() instanceof HelicopterEntity helicopter) {
            float delta = helicopter.getYawDelta();
            if (delta != 0.0F) {
               player.setYRot(player.getYRot() + delta);
               player.setYHeadRot(player.getYHeadRot() + delta);
            }

            float relative = Mth.wrapDegrees(player.getYRot() - helicopter.getYRot());
            float clamped = Mth.clamp(relative, -150.0F, 150.0F);
            if (clamped != relative) {
               player.yRotO += clamped - relative;
               player.setYRot(player.getYRot() + clamped - relative);
            }

            player.setYBodyRot(helicopter.getYRot());
            player.setYHeadRot(player.getYRot());
         }
      }
   }

   @SubscribeEvent
   public static void renderHud(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.getInstance();
         HelicopterEntity helicopter = ridden(minecraft);
         if (helicopter != null && !minecraft.options.hideGui) {
            GuiGraphics graphics = event.getGuiGraphics();
            int width = event.getWindow().getGuiScaledWidth();
            int height = event.getWindow().getGuiScaledHeight();
            int y = height / 2 + 34;
            String status;
            if (helicopter.getControllingPassenger() == minecraft.player && helicopter.getRpm() < 0.6F) {
               status = Component.translatable("hud.beautifuldecor.helicopter_spooling").getString();
            } else {
               status = Component.translatable(
                     "hud.beautifuldecor.helicopter_status",
                     new Object[]{String.valueOf(Math.round(helicopter.getY())), String.valueOf(Math.round(helicopter.getVisualSpeed() * 72.0F))}
                  )
                  .getString();
            }

            graphics.drawString(minecraft.font, status, (width - minecraft.font.width(status)) / 2, y, -1, true);
            String controls = Component.translatable("hud.beautifuldecor.helicopter_controls", new Object[]{HelicopterKeys.EXIT.getTranslatedKeyMessage().getString()})
               .getString();
            graphics.drawString(minecraft.font, controls, Math.max(6, (width - minecraft.font.width(controls)) / 2), height - 58, -4671292, true);
         }
      }
   }

   private static void updateRotorSounds(Minecraft minecraft) {
      for (Entity entity : minecraft.level.entitiesForRendering()) {
         if (entity instanceof HelicopterEntity helicopter
            && !helicopter.isRemoved()
            && helicopter.isVehicle()
            && !ROTOR_SOUNDS.containsKey(helicopter.getId())) {
            HelicopterRotorSound sound = new HelicopterRotorSound(helicopter);
            ROTOR_SOUNDS.put(helicopter.getId(), sound);
            minecraft.getSoundManager().play(sound);
         }
      }

      Iterator<Entry<Integer, HelicopterRotorSound>> iterator = ROTOR_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         HelicopterRotorSound sound = iterator.next().getValue();
         if (sound.isFinished()) {
            minecraft.getSoundManager().stop(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllRotorSounds(Minecraft minecraft) {
      for (HelicopterRotorSound sound : ROTOR_SOUNDS.values()) {
         minecraft.getSoundManager().stop(sound);
      }

      ROTOR_SOUNDS.clear();
   }
}
