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
      return minecraft.f_91074_ != null && minecraft.f_91074_.m_20202_() instanceof AirlinerEntity airliner && !airliner.m_213877_() ? airliner : null;
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.m_91087_();
      AirlinerEntity airliner = ridden(minecraft);
      if (airliner != null && event.getEntity() == minecraft.f_91074_) {
         Input input = event.getInput();
         if (airliner.m_6688_() == minecraft.f_91074_) {
            airliner.setRiderInput(input.f_108568_, input.f_108569_, input.f_108570_, input.f_108571_, input.f_108572_, input.f_108573_);
         }

         input.f_108573_ = false;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      Minecraft minecraft = Minecraft.m_91087_();
      if (event.phase != Phase.START) {
         if (minecraft.f_91074_ != null && minecraft.f_91073_ != null) {
            AirlinerEntity airliner = ridden(minecraft);

            while (AirlinerKeys.GEAR.m_90859_()) {
               if (airliner != null && airliner.m_6688_() == minecraft.f_91074_ && minecraft.f_91080_ == null && ModClientConfig.vehicleKeys()) {
                  ModMessages.CHANNEL.sendToServer(new AirlinerActionPacket(airliner.m_19879_(), 1));
               }
            }

            updateEngineSounds(minecraft);
         } else {
            stopAllSounds(minecraft);
         }
      } else {
         AirlinerEntity piloted = ridden(minecraft);
         if (piloted != null && piloted.m_6688_() == minecraft.f_91074_ && minecraft.f_91066_.f_92093_.getKey().equals(AirlinerKeys.GEAR.getKey())) {
            while (minecraft.f_91066_.f_92093_.m_90859_()) {
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.m_91087_();
         Player player = event.player;
         if (player == minecraft.f_91074_ && player.m_20202_() instanceof AirlinerEntity airliner) {
            float yaw = airliner.getYawDelta();
            if (yaw != 0.0F) {
               player.m_146922_(player.m_146908_() + yaw);
               player.m_5616_(player.m_6080_() + yaw);
            }

            float pitch = airliner.getPitchDelta();
            if (pitch != 0.0F) {
               player.m_146926_(Mth.m_14036_(player.m_146909_() + pitch, -90.0F, 90.0F));
            }

            player.m_5618_(airliner.m_146908_());
            player.m_5616_(player.m_146908_());
         }
      }
   }

   @SubscribeEvent
   public static void renderHud(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.m_91087_();
         AirlinerEntity airliner = ridden(minecraft);
         if (airliner != null && !minecraft.f_91066_.f_92062_) {
            GuiGraphics graphics = event.getGuiGraphics();
            int width = event.getWindow().m_85445_();
            int height = event.getWindow().m_85446_();
            int y = height / 2 + 34;
            boolean pilot = airliner.m_6688_() == minecraft.f_91074_;
            String status;
            if (pilot && airliner.getRpm() < 0.6F) {
               status = Component.m_237115_("hud.beautifuldecor.airliner_spooling").getString();
            } else {
               String gear = Component.m_237115_(
                     airliner.isGearUp() ? "hud.beautifuldecor.airliner_gear_word_up" : "hud.beautifuldecor.airliner_gear_word_down"
                  )
                  .getString();
               status = Component.m_237110_(
                     "hud.beautifuldecor.airliner_status",
                     new Object[]{String.valueOf(Math.round(airliner.m_20186_())), String.valueOf(Math.round(airliner.getVisualSpeed() * 72.0F)), gear}
                  )
                  .getString();
            }

            graphics.m_280056_(minecraft.f_91062_, status, (width - minecraft.f_91062_.m_92895_(status)) / 2, y, -1, true);
            String exit = HelicopterKeys.EXIT.m_90863_().getString();
            String controls = pilot && !ModClientConfig.vehicleKeys()
               ? Component.m_237110_("hud.beautifuldecor.airliner_controls_lever", new Object[]{exit}).getString()
               : (
                  pilot
                     ? Component.m_237110_("hud.beautifuldecor.airliner_controls", new Object[]{AirlinerKeys.GEAR.m_90863_().getString(), exit}).getString()
                     : Component.m_237110_("hud.beautifuldecor.airliner_passenger", new Object[]{exit}).getString()
               );
            graphics.m_280056_(minecraft.f_91062_, controls, Math.max(6, (width - minecraft.f_91062_.m_92895_(controls)) / 2), height - 58, -4671292, true);
         }
      }
   }

   private static void updateEngineSounds(Minecraft minecraft) {
      for (Entity entity : minecraft.f_91073_.m_104735_()) {
         if (entity instanceof AirlinerEntity airliner
            && !airliner.m_213877_()
            && airliner.m_20160_()
            && airliner.m_20280_(minecraft.f_91074_) < 25600.0
            && !ENGINE_SOUNDS.containsKey(airliner.m_19879_())) {
            AirlinerEngineSound sound = new AirlinerEngineSound(airliner);
            ENGINE_SOUNDS.put(airliner.m_19879_(), sound);
            minecraft.m_91106_().m_120367_(sound);
         }
      }

      Iterator<Entry<Integer, AirlinerEngineSound>> iterator = ENGINE_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         AirlinerEngineSound sound = iterator.next().getValue();
         if (sound.isFinished() || sound.m_7801_()) {
            minecraft.m_91106_().m_120399_(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllSounds(Minecraft minecraft) {
      for (AirlinerEngineSound sound : ENGINE_SOUNDS.values()) {
         minecraft.m_91106_().m_120399_(sound);
      }

      ENGINE_SOUNDS.clear();
   }
}
