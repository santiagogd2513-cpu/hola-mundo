package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.VolquetaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class VolquetaRenderer extends EntityRenderer<VolquetaEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/volqueta.png");
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/volqueta_glow.png");
   private final VolquetaModel model;

   public VolquetaRenderer(Context context) {
      super(context);
      this.model = new VolquetaModel(context.bakeLayer(VolquetaModel.LAYER));
      this.shadowRadius = 1.8F;
   }

   public void render(VolquetaEntity car, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      ResourceLocation texture = VehiclePaintTextures.textureFor(car, TEXTURE);
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      VehicleRollRender.pitch(poseStack, car, partialTick);
      VehicleRollRender.apply(poseStack, car, partialTick);
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      poseStack.translate(0.0, -1.501, 0.0);
      this.model.pose(car.getWheelRot(partialTick), car.getSteer(partialTick));
      this.model.setSkin(0);
      this.model.setTilt(car.getTilt(partialTick));
      this.model.setLoad(car.getLoadKind(), car.getFill());
      this.model.showGlass(false);
      this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      if (car.isLightOn()) {
         this.model.setBarPhase(-1);
         this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.eyes(GLOW)), 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      this.model.showGlass(true);
      this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityTranslucentCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 0.38F);
      poseStack.popPose();
      super.render(car, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(VolquetaEntity car) {
      return VehiclePaintTextures.textureFor(car, TEXTURE);
   }
}
