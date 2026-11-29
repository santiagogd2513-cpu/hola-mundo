package com.example.beautifuldecor.client;

import com.example.beautifuldecor.elevator.ElevatorZone;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class ElevatorOverlay {
   private static final long DURATION_MS = 20000L;
   private static ElevatorZone zone;
   private static long expiresAt;

   private ElevatorOverlay() {
   }

   public static void show(ElevatorZone newZone) {
      zone = newZone;
      expiresAt = System.currentTimeMillis() + 20000L;
   }

   public static void clear() {
      zone = null;
   }

   @SubscribeEvent
   public static void onRender(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && zone != null) {
         if (System.currentTimeMillis() > expiresAt) {
            zone = null;
         } else {
            Minecraft minecraft = Minecraft.m_91087_();
            Vec3 cam = event.getCamera().m_90583_();
            PoseStack poseStack = event.getPoseStack();
            BufferSource buffers = minecraft.m_91269_().m_110104_();
            VertexConsumer lines = buffers.m_6299_(RenderType.m_110504_());
            double x1 = zone.minX() - cam.f_82479_;
            double y1 = zone.minY() - cam.f_82480_;
            double z1 = zone.minZ() - cam.f_82481_;
            double x2 = x1 + zone.sizeX();
            double y2 = y1 + zone.sizeY();
            double z2 = z1 + zone.sizeZ();
            LevelRenderer.m_109608_(poseStack, lines, x1, y1, z1, x2, y2, z2, 0.22F, 0.74F, 0.97F, 1.0F);
            LevelRenderer.m_109608_(poseStack, lines, x1, y1, z1, x2, y1 + 1.0, z2, 0.98F, 0.75F, 0.14F, 1.0F);
            buffers.m_109912_(RenderType.m_110504_());
         }
      }
   }
}
