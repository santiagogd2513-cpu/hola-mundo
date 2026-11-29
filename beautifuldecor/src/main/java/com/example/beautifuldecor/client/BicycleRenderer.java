package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.BicycleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class BicycleRenderer extends EntityRenderer<BicycleEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bicycle.png");
   private static final ResourceLocation[] SKINS = new ResourceLocation[]{
      null,
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bicycle_mountain.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bicycle_racing.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bicycle_delivery.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bicycle_police.png")
   };
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bicycle_glow.png");
   private final BicycleModel model;

   public BicycleRenderer(Context context) {
      super(context);
      this.model = new BicycleModel(context.bakeLayer(BicycleModel.LAYER));
      this.shadowRadius = 0.45F;
   }

   public void render(BicycleEntity bike, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      int skin = bike.getSkin();
      ResourceLocation texture = skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(bike, TEXTURE);
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      VehicleRollRender.pitch(poseStack, bike, partialTick);
      float lean = bike.getLean(partialTick);
      if (lean != 0.0F) {
         poseStack.mulPose(Axis.ZP.rotationDegrees(lean));
      }

      poseStack.scale(-1.0F, -1.0F, 1.0F);
      poseStack.translate(0.0, -1.501, 0.0);
      this.model.pose(bike.getWheelRot(partialTick), bike.getSteer(partialTick), bike.isParked());
      this.model.setSkin(skin);
      this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      if (bike.isLightOn()) {
         this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.eyes(GLOW)), 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      poseStack.popPose();
      super.render(bike, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(BicycleEntity bike) {
      int skin = bike.getSkin();
      return skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(bike, TEXTURE);
   }
}
