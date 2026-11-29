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
         CameraFeedManager.onRenderTick(Minecraft.getInstance(), event.renderTickTime);
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         try {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            LocalPlayer me = mc.player;
            if (level == null || me == null || SecurityCameraBlockEntity.CLIENT.isEmpty()) {
               return;
            }

            for (SecurityCameraBlockEntity cam : new ArrayList<>(SecurityCameraBlockEntity.CLIENT)) {
               if (!cam.isRemoved() && cam.getLevel() == level) {
                  double d2 = cam.getBlockPos().distToCenterSqr(me.position());
                  if (!(d2 > 576.0) && cam.updateNight(level) && d2 <= 144.0) {
                     Vec3 p = cam.pivot();
                     level.playLocalSound(p.x, p.y, p.z, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.08F, 1.9F, false);
                  }
               }
            }
         } catch (Throwable ignored) {
         }
      }
   }

   @SubscribeEvent
   public static void onLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES && CameraFeedManager.isRendering()) {
         try {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            if (p == null || p.isInvisible() || p.isSpectator() || !event.getFrustum().isVisible(p.getBoundingBox())) {
               return;
            }

            float pt = event.getPartialTick();
            Vec3 cam = event.getCamera().getPosition();
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            dispatcher.render(
               p,
               Mth.lerp(pt, p.xOld, p.getX()) - cam.x,
               Mth.lerp(pt, p.yOld, p.getY()) - cam.y,
               Mth.lerp(pt, p.zOld, p.getZ()) - cam.z,
               Mth.lerp(pt, p.yRotO, p.getYRot()),
               pt,
               event.getPoseStack(),
               mc.renderBuffers().bufferSource(),
               dispatcher.getPackedLightCoords(p, pt)
            );
            mc.renderBuffers().bufferSource().endBatch();
         } catch (Throwable ignored) {
         }
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      CameraFeedManager.reset();
      CameraClientRegistry.reset();
   }
}
