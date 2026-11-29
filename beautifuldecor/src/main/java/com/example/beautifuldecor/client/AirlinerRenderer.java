package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.AirlinerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class AirlinerRenderer extends EntityRenderer<AirlinerEntity> {
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/airliner_glow.png");
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/airliner.png");
   private final AirlinerModel model;

   public AirlinerRenderer(Context context) {
      super(context);
      this.model = new AirlinerModel(context.bakeLayer(AirlinerModel.LAYER));
      this.shadowRadius = 4.0F;
   }

   public void render(AirlinerEntity airliner, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      ResourceLocation texture = VehiclePaintTextures.textureFor(airliner, TEXTURE);
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      float pitch = airliner.getPitchVisual(partialTick);
      if (pitch != 0.0F) {
         poseStack.translate(0.0, 0.0, 1.5);
         poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
         poseStack.translate(0.0, 0.0, -1.5);
      }

      poseStack.scale(-1.0F, -1.0F, 1.0F);
      poseStack.scale(4.0F, 4.0F, 4.0F);
      poseStack.translate(0.0, -1.501, 0.0);
      this.model.pose(airliner.getFanAngle(partialTick), airliner.getWheelAngle(partialTick), airliner.getGearPosition(partialTick));
      this.model.showGlass(false);
      this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      if (airliner.isLightOn()) {
         this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.eyes(GLOW)), 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      this.model.showGlass(true);
      this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityTranslucentCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 0.38F);
      poseStack.popPose();
      super.render(airliner, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(AirlinerEntity airliner) {
      return VehiclePaintTextures.textureFor(airliner, TEXTURE);
   }
}
