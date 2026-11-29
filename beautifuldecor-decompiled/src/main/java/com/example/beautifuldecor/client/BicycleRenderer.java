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
      this.model = new BicycleModel(context.m_174023_(BicycleModel.LAYER));
      this.f_114477_ = 0.45F;
   }

   public void render(BicycleEntity bike, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      int skin = bike.getSkin();
      ResourceLocation texture = skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(bike, TEXTURE);
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      VehicleRollRender.pitch(poseStack, bike, partialTick);
      float lean = bike.getLean(partialTick);
      if (lean != 0.0F) {
         poseStack.m_252781_(Axis.f_252403_.m_252977_(lean));
      }

      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85837_(0.0, -1.501, 0.0);
      this.model.pose(bike.getWheelRot(partialTick), bike.getSteer(partialTick), bike.isParked());
      this.model.setSkin(skin);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110458_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      if (bike.isLightOn()) {
         this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110488_(GLOW)), 15728880, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      poseStack.m_85849_();
      super.m_7392_(bike, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(BicycleEntity bike) {
      int skin = bike.getSkin();
      return skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(bike, TEXTURE);
   }
}
