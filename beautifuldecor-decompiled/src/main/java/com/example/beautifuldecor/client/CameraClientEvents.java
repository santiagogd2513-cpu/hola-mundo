package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.entity.SecurityCameraBlockEntity;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class CameraClientEvents {
   private static final double CHECK_RANGE = 24.0;
   private static final double CLICK_RANGE = 12.0;

   private CameraClientEvents() {
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         CameraFeedManager.onRenderTick(Minecraft.m_91087_(), event.renderTickTime);
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         try {
            Minecraft mc = Minecraft.m_91087_();
            ClientLevel level = mc.f_91073_;
            LocalPlayer me = mc.f_91074_;
            if (level == null || me == null || SecurityCameraBlockEntity.CLIENT.isEmpty()) {
               return;
            }

            for (SecurityCameraBlockEntity cam : new ArrayList<>(SecurityCameraBlockEntity.CLIENT)) {
               if (!cam.m_58901_() && cam.m_58904_() == level) {
                  double d2 = cam.m_58899_().m_203193_(me.m_20182_());
                  if (!(d2 > 576.0) && cam.updateNight(level) && d2 <= 144.0) {
                     Vec3 p = cam.pivot();
                     level.m_7785_(p.f_82479_, p.f_82480_, p.f_82481_, SoundEvents.f_12444_, SoundSource.BLOCKS, 0.08F, 1.9F, false);
                  }
               }
            }
         } catch (Throwable var9) {
         }
      }
   }

   @SubscribeEvent
   public static void onLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES && CameraFeedManager.isRendering()) {
         try {
            Minecraft mc = Minecraft.m_91087_();
            LocalPlayer p = mc.f_91074_;
            if (p == null || p.m_20145_() || p.m_5833_() || !event.getFrustum().m_113029_(p.m_20191_())) {
               return;
            }

            float pt = event.getPartialTick();
            Vec3 cam = event.getCamera().m_90583_();
            EntityRenderDispatcher dispatcher = mc.m_91290_();
            dispatcher.m_114384_(
               p,
               Mth.m_14139_(pt, p.f_19790_, p.m_20185_()) - cam.f_82479_,
               Mth.m_14139_(pt, p.f_19791_, p.m_20186_()) - cam.f_82480_,
               Mth.m_14139_(pt, p.f_19792_, p.m_20189_()) - cam.f_82481_,
               Mth.m_14179_(pt, p.f_19859_, p.m_146908_()),
               pt,
               event.getPoseStack(),
               mc.m_91269_().m_110104_(),
               dispatcher.m_114394_(p, pt)
            );
            mc.m_91269_().m_110104_().m_109911_();
         } catch (Throwable var6) {
         }
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      CameraFeedManager.reset();
      CameraClientRegistry.reset();
   }
}
