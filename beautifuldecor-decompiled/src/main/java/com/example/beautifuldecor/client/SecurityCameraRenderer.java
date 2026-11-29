package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.SecurityCameraBlock;
import com.example.beautifuldecor.block.entity.SecurityCameraBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class SecurityCameraRenderer implements BlockEntityRenderer<SecurityCameraBlockEntity> {
   private static final ResourceLocation BLACK = new ResourceLocation("beautifuldecor", "textures/block/security_camera_head_black.png");
   private static final ResourceLocation WHITE = new ResourceLocation("beautifuldecor", "textures/block/security_camera_head_white.png");
   private final ModelPart head;

   public SecurityCameraRenderer(Context context) {
      this.head = SecurityCameraModel.head(context.m_173582_(SecurityCameraModel.LAYER));
   }

   public void render(SecurityCameraBlockEntity camera, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
      try {
         this.draw(camera, partialTick, pose, buffer, light);
      } catch (Throwable var8) {
      }
   }

   private void draw(SecurityCameraBlockEntity camera, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
      if (camera.m_58904_() != null && camera.m_58900_().m_60734_() instanceof SecurityCameraBlock block) {
         float var19 = camera.currentYaw(camera.m_58904_(), partialTick);
         Vec3 pivot = camera.pivot();
         double px = pivot.f_82479_ - camera.m_58899_().m_123341_();
         double py = pivot.f_82480_ - camera.m_58899_().m_123342_();
         double pz = pivot.f_82481_ - camera.m_58899_().m_123343_();
         this.head.f_104203_ = (float)Math.toRadians(camera.pitch());
         pose.m_85836_();

         try {
            pose.m_85837_(px, py, pz);
            pose.m_252781_(Axis.f_252436_.m_252977_(180.0F - var19));
            pose.m_85841_(-1.0F, -1.0F, 1.0F);
            VertexConsumer vc = buffer.m_6299_(RenderType.m_110458_(block.isWhite() ? WHITE : BLACK));
            this.head.m_104306_(pose, vc, light, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
         } finally {
            pose.m_85849_();
         }
      }
   }

   public int m_142163_() {
      return 64;
   }
}
