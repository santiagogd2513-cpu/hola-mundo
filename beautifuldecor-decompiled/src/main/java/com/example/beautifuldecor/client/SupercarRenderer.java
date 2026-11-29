package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.SupercarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class SupercarRenderer extends EntityRenderer<SupercarEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bugotti_chillon.png");
   private static final ResourceLocation[] SKINS = new ResourceLocation[]{
      null,
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bugotti_chillon_racing.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bugotti_chillon_police.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bugotti_chillon_street.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bugotti_chillon_taxi.png")
   };
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/bugotti_chillon_glow.png");
   private final SupercarModel model;

   public SupercarRenderer(Context context) {
      super(context);
      this.model = new SupercarModel(context.m_174023_(SupercarModel.LAYER));
      this.f_114477_ = 1.4F;
   }

   public void render(SupercarEntity car, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      int skin = car.getSkin();
      ResourceLocation texture = skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(car, TEXTURE);
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      VehicleRollRender.pitch(poseStack, car, partialTick);
      VehicleRollRender.apply(poseStack, car, partialTick);
      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85837_(0.0, -1.501, 0.0);
      this.model.pose(car.getWheelRot(partialTick), car.getSteer(partialTick));
      this.model.setSkin(skin);
      this.model.showGlass(false);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110458_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      if (car.isLightOn() || car.isSirenOn()) {
         this.model.setBarPhase(car.isSirenOn() ? car.f_19797_ / 5 % 2 : -1);
         this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110488_(GLOW)), 15728880, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      this.model.showGlass(true);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110470_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 0.38F);
      poseStack.m_85849_();
      super.m_7392_(car, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(SupercarEntity car) {
      int skin = car.getSkin();
      return skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(car, TEXTURE);
   }
}
