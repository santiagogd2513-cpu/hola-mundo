package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.SecurityMonitorBlock;
import com.example.beautifuldecor.block.entity.SecurityCameraBlockEntity;
import com.example.beautifuldecor.block.entity.SecurityMonitorBlockEntity;
import com.example.beautifuldecor.camera.CameraClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

public class SecurityMonitorRenderer implements BlockEntityRenderer<SecurityMonitorBlockEntity> {
   private static final ResourceLocation BLACK = new ResourceLocation("minecraft", "textures/block/black_concrete.png");
   private static final ResourceLocation NOISE = new ResourceLocation("beautifuldecor", "textures/block/camera_noise.png");
   private static final int FULL_BRIGHT = 15728880;
   private static final float X_LEFT = 15.0F;
   private static final float X_RIGHT = -15.0F;
   private static final int WHITE = -1;
   private static final int GREEN = -8585334;
   private static final int RED = -50384;

   public SecurityMonitorRenderer(Context context) {
   }

   public void render(SecurityMonitorBlockEntity monitor, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
      try {
         draw(monitor, pose, buffer);
      } catch (Throwable var8) {
      }
   }

   private static void draw(SecurityMonitorBlockEntity monitor, PoseStack pose, MultiBufferSource buffer) {
      BlockPos camPos = monitor.getCamera();
      BlockState state = monitor.m_58900_();
      Level level = monitor.m_58904_();
      if (camPos != null && level != null && state.m_60734_() instanceof SecurityMonitorBlock block) {
         boolean wall = block.isWall();
         float yBottom = wall ? 1.5F : 4.0F;
         float yTop = wall ? 14.5F : 15.0F;
         float zFront = (wall ? 13.8F : 5.8F) - 0.05F;
         float yaw = (180.0F + ((Direction)state.m_61143_(SecurityMonitorBlock.FACING)).m_122435_()) % 360.0F;
         pose.m_85836_();

         try {
            pose.m_85837_(0.5, 0.0, 0.5);
            pose.m_252781_(Axis.f_252436_.m_252977_(-yaw));
            pose.m_85837_(-0.5, 0.0, -0.5);
            Matrix4f m = pose.m_85850_().m_252922_();
            Font font = Minecraft.m_91087_().f_91062_;
            if (!CameraFeedManager.isRendering()) {
               CameraFeedManager.View view = CameraFeedManager.view(camPos);
               String name = cameraName(level, camPos);
               if (view.status() == CameraFeedManager.Status.LIVE && view.texture() != null) {
                  quad(buffer.m_6299_(RenderType.m_110497_(view.texture())), m, yTop, yBottom, zFront, 0.0F, 1.0F, 1.0F, 0.0F, 255, 255, 255);
                  liveOverlay(pose, buffer, font, level, camPos, name, view.night(), yTop, yBottom, zFront - 0.05F);
                  return;
               }

               quad(buffer.m_6299_(RenderType.m_110497_(BLACK)), m, yTop, yBottom, zFront, 0.0F, 0.0F, 1.0F, 1.0F, 0, 0, 0);
               long slot = System.currentTimeMillis() / 100L;
               float ou = (float)(slot * 37L % 50L) / 100.0F;
               float ov = (float)(slot * 59L % 50L) / 100.0F;
               quad(buffer.m_6299_(RenderType.m_110497_(NOISE)), m, yTop, yBottom, zFront - 0.03F, ou, ov, ou + 0.5F, ov + 0.5F, 150, 150, 150);

               String title = Component.m_237115_(switch (view.status()) {
                  case CONNECTING -> "gui.beautifuldecor.camera.connecting";
                  case STANDBY -> "gui.beautifuldecor.camera.standby";
                  case UNAVAILABLE -> "gui.beautifuldecor.camera.unavailable";
                  default -> "gui.beautifuldecor.camera.no_signal";
               }).getString();
               float cy = (yTop + yBottom) / 2.0F;
               centered(pose, buffer, font, title, cy + 1.2F, zFront - 0.1F, 0.0095F, -1);
               String small = !view.detail().isEmpty() ? view.detail() : name;
               centered(pose, buffer, font, font.m_92834_(small, 190), cy - 1.6F, zFront - 0.1F, 0.0055F, -3618616);
               return;
            }

            quad(buffer.m_6299_(RenderType.m_110497_(BLACK)), m, yTop, yBottom, zFront, 0.0F, 0.0F, 1.0F, 1.0F, 0, 0, 0);
         } finally {
            pose.m_85849_();
         }
      }
   }

   private static String cameraName(Level level, BlockPos camPos) {
      if (level.m_7702_(camPos) instanceof SecurityCameraBlockEntity cam && !cam.getCameraName().isEmpty()) {
         return cam.getCameraName();
      } else {
         CameraClientRegistry.Entry e = CameraClientRegistry.get(camPos.m_121878_());
         return e == null ? "" : e.name();
      }
   }

   private static void liveOverlay(
      PoseStack pose, MultiBufferSource buffer, Font font, Level level, BlockPos camPos, String name, boolean night, float yTop, float yBottom, float z
   ) {
      int color = night ? -8585334 : -1;
      float top = yTop - 0.7F;
      text(pose, buffer, font, font.m_92834_(name, 150), 14.2F, top, z, 0.0065F, color);
      String clock = CameraClock.format(level.m_46468_());
      float clockScale = 0.0065F;
      float clockWidth = font.m_92895_(clock) * clockScale * 16.0F;
      text(pose, buffer, font, clock, -14.2F + clockWidth, top, z, clockScale, color);
      if (System.currentTimeMillis() / 700L % 2L == 0L) {
         float dotWidth = font.m_92895_("●") * clockScale * 16.0F;
         text(pose, buffer, font, "●", -14.2F + clockWidth + dotWidth + 0.5F, top, z, clockScale, -50384);
      }

      String coords = camPos.m_123341_() + ", " + camPos.m_123342_() + ", " + camPos.m_123343_();
      text(pose, buffer, font, coords, 14.2F, yBottom + 1.1F, z, 0.0042F, color);
      if (night) {
         String nv = "NV";
         float w = font.m_92895_(nv) * 0.005F * 16.0F;
         text(pose, buffer, font, nv, -14.2F + w, yBottom + 1.2F, z, 0.005F, -8585334);
      }
   }

   private static void quad(VertexConsumer vc, Matrix4f m, float yTop, float yBottom, float z, float u0, float v0, float u1, float v1, int r, int g, int b) {
      float zz = z / 16.0F;
      float xl = 0.9375F;
      float xr = -0.9375F;
      vc.m_252986_(m, xl, yTop / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(u0, v0).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xl, yBottom / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(u0, v1).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xr, yBottom / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(u1, v1).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xr, yTop / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(u1, v0).m_85969_(15728880).m_5752_();
   }

   private static void text(PoseStack pose, MultiBufferSource buffer, Font font, String s, float x16, float y16, float z16, float scale, int color) {
      pose.m_85836_();

      try {
         pose.m_252880_(x16 / 16.0F, y16 / 16.0F, z16 / 16.0F);
         pose.m_252781_(Axis.f_252436_.m_252977_(180.0F));
         pose.m_85841_(scale, -scale, scale);
         font.m_271703_(s, 0.0F, 0.0F, color, false, pose.m_85850_().m_252922_(), buffer, DisplayMode.NORMAL, 0, 15728880);
      } finally {
         pose.m_85849_();
      }
   }

   private static void centered(PoseStack pose, MultiBufferSource buffer, Font font, String s, float y16, float z16, float scale, int color) {
      float width = font.m_92895_(s) * scale * 16.0F;
      text(pose, buffer, font, s, width / 2.0F, y16, z16, scale, color);
   }

   public boolean shouldRenderOffScreen(SecurityMonitorBlockEntity monitor) {
      return true;
   }

   public int m_142163_() {
      return 64;
   }
}
