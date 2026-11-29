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
            Minecraft minecraft = Minecraft.getInstance();
            Vec3 cam = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            BufferSource buffers = minecraft.renderBuffers().bufferSource();
            VertexConsumer lines = buffers.getBuffer(RenderType.lines());
            double x1 = zone.minX() - cam.x;
            double y1 = zone.minY() - cam.y;
            double z1 = zone.minZ() - cam.z;
            double x2 = x1 + zone.sizeX();
            double y2 = y1 + zone.sizeY();
            double z2 = z1 + zone.sizeZ();
            LevelRenderer.renderLineBox(poseStack, lines, x1, y1, z1, x2, y2, z2, 0.22F, 0.74F, 0.97F, 1.0F);
            LevelRenderer.renderLineBox(poseStack, lines, x1, y1, z1, x2, y1 + 1.0, z2, 0.98F, 0.75F, 0.14F, 1.0F);
            buffers.endBatch(RenderType.lines());
         }
      }
   }
}
