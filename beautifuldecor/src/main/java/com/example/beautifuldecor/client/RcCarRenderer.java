package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.RcCarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class RcCarRenderer extends EntityRenderer<RcCarEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/rc_car.png");
   private final RcCarModel model;

   public RcCarRenderer(Context context) {
      super(context);
      this.model = new RcCarModel(context.bakeLayer(RcCarModel.LAYER));
      this.shadowRadius = 0.35F;
   }

   public void render(RcCarEntity car, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      poseStack.translate(0.0, -0.7505, 0.0);
      poseStack.scale(0.5F, 0.5F, 0.5F);
      this.model.pose(car.getWheelRot(partialTick), car.getSteer(partialTick));
      this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      poseStack.popPose();
      super.render(car, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(RcCarEntity car) {
      return TEXTURE;
   }
}
