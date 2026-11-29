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
      return minecraft.f_91074_ != null && minecraft.f_91074_.m_20202_() instanceof HelicopterEntity helicopter && !helicopter.m_213877_() ? helicopter : null;
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.m_91087_();
      HelicopterEntity helicopter = ridden(minecraft);
      if (helicopter != null && event.getEntity() == minecraft.f_91074_) {
         Input input = event.getInput();
         if (helicopter.m_6688_() == minecraft.f_91074_) {
            helicopter.setRiderInput(input.f_108568_, input.f_108569_, input.f_108570_, input.f_108571_, input.f_108572_, input.f_108573_);
         }

         input.f_108573_ = false;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.m_91087_();
         if (minecraft.f_91074_ != null && minecraft.f_91073_ != null) {
            HelicopterEntity helicopter = ridden(minecraft);
            AirlinerEntity airliner = AirlinerClientEvents.ridden(minecraft);

            while (HelicopterKeys.EXIT.m_90859_()) {
               if (helicopter != null && minecraft.f_91080_ == null) {
                  ModMessages.CHANNEL.sendToServer(new HelicopterActionPacket(helicopter.m_19879_(), 0));
               } else if (airliner != null && minecraft.f_91080_ == null) {
                  ModMessages.CHANNEL.sendToServer(new AirlinerActionPacket(airliner.m_19879_(), 0));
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
         Minecraft minecraft = Minecraft.m_91087_();
         Player player = event.player;
         if (player == minecraft.f_91074_ && player.m_20202_() instanceof HelicopterEntity helicopter) {
            float delta = helicopter.getYawDelta();
            if (delta != 0.0F) {
               player.m_146922_(player.m_146908_() + delta);
               player.m_5616_(player.m_6080_() + delta);
            }

            float relative = Mth.m_14177_(player.m_146908_() - helicopter.m_146908_());
            float clamped = Mth.m_14036_(relative, -150.0F, 150.0F);
            if (clamped != relative) {
               player.f_19859_ += clamped - relative;
               player.m_146922_(player.m_146908_() + clamped - relative);
            }

            player.m_5618_(helicopter.m_146908_());
            player.m_5616_(player.m_146908_());
         }
      }
   }

   @SubscribeEvent
   public static void renderHud(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.m_91087_();
         HelicopterEntity helicopter = ridden(minecraft);
         if (helicopter != null && !minecraft.f_91066_.f_92062_) {
            GuiGraphics graphics = event.getGuiGraphics();
            int width = event.getWindow().m_85445_();
            int height = event.getWindow().m_85446_();
            int y = height / 2 + 34;
            String status;
            if (helicopter.m_6688_() == minecraft.f_91074_ && helicopter.getRpm() < 0.6F) {
               status = Component.m_237115_("hud.beautifuldecor.helicopter_spooling").getString();
            } else {
               status = Component.m_237110_(
                     "hud.beautifuldecor.helicopter_status",
                     new Object[]{String.valueOf(Math.round(helicopter.m_20186_())), String.valueOf(Math.round(helicopter.getVisualSpeed() * 72.0F))}
                  )
                  .getString();
            }

            graphics.m_280056_(minecraft.f_91062_, status, (width - minecraft.f_91062_.m_92895_(status)) / 2, y, -1, true);
            String controls = Component.m_237110_("hud.beautifuldecor.helicopter_controls", new Object[]{HelicopterKeys.EXIT.m_90863_().getString()})
               .getString();
            graphics.m_280056_(minecraft.f_91062_, controls, Math.max(6, (width - minecraft.f_91062_.m_92895_(controls)) / 2), height - 58, -4671292, true);
         }
      }
   }

   private static void updateRotorSounds(Minecraft minecraft) {
      for (Entity entity : minecraft.f_91073_.m_104735_()) {
         if (entity instanceof HelicopterEntity helicopter
            && !helicopter.m_213877_()
            && helicopter.m_20160_()
            && !ROTOR_SOUNDS.containsKey(helicopter.m_19879_())) {
            HelicopterRotorSound sound = new HelicopterRotorSound(helicopter);
            ROTOR_SOUNDS.put(helicopter.m_19879_(), sound);
            minecraft.m_91106_().m_120367_(sound);
         }
      }

      Iterator<Entry<Integer, HelicopterRotorSound>> iterator = ROTOR_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         HelicopterRotorSound sound = iterator.next().getValue();
         if (sound.isFinished()) {
            minecraft.m_91106_().m_120399_(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllRotorSounds(Minecraft minecraft) {
      for (HelicopterRotorSound sound : ROTOR_SOUNDS.values()) {
         minecraft.m_91106_().m_120399_(sound);
      }

      ROTOR_SOUNDS.clear();
   }
}
