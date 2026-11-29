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
      this.head = SecurityCameraModel.head(context.bakeLayer(SecurityCameraModel.LAYER));
   }

   public void render(SecurityCameraBlockEntity camera, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
      try {
         this.draw(camera, partialTick, pose, buffer, light);
      } catch (Throwable ignored) {
      }
   }

   private void draw(SecurityCameraBlockEntity camera, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
      if (camera.getLevel() != null && camera.getBlockState().getBlock() instanceof SecurityCameraBlock block) {
         float var19 = camera.currentYaw(camera.getLevel(), partialTick);
         Vec3 pivot = camera.pivot();
         double px = pivot.x - camera.getBlockPos().getX();
         double py = pivot.y - camera.getBlockPos().getY();
         double pz = pivot.z - camera.getBlockPos().getZ();
         this.head.xRot = (float)Math.toRadians(camera.pitch());
         pose.pushPose();

         try {
            pose.translate(px, py, pz);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - var19));
            pose.scale(-1.0F, -1.0F, 1.0F);
            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(block.isWhite() ? WHITE : BLACK));
            this.head.render(pose, vc, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
         } finally {
            pose.popPose();
         }
      }
   }

   public int getViewDistance() {
      return 64;
   }
}
