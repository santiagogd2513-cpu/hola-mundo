package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.MotorcycleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class MotorcycleRenderer extends EntityRenderer<MotorcycleEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/motorcycle.png");
   private static final ResourceLocation[] SKINS = new ResourceLocation[]{
      null,
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/motorcycle_police.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/motorcycle_delivery.png")
   };
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/motorcycle_glow.png");
   private final MotorcycleModel model;

   public MotorcycleRenderer(Context context) {
      super(context);
      this.model = new MotorcycleModel(context.m_174023_(MotorcycleModel.LAYER));
      this.f_114477_ = 0.6F;
   }

   public void render(MotorcycleEntity moto, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      int skin = moto.getSkin();
      ResourceLocation texture = skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(moto, TEXTURE);
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      VehicleRollRender.pitch(poseStack, moto, partialTick);
      float lean = moto.getLean(partialTick);
      if (lean != 0.0F) {
         poseStack.m_252781_(Axis.f_252403_.m_252977_(lean));
      }

      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85837_(0.0, -1.501, 0.0);
      this.model.pose(moto.getWheelRot(partialTick), moto.getSteer(partialTick), moto.isParked());
      this.model.setSkin(skin);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110470_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      if (moto.isLightOn() || moto.isSirenOn()) {
         this.model.setBarPhase(moto.isSirenOn() ? moto.f_19797_ / 5 % 2 : -1);
         this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110488_(GLOW)), 15728880, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      poseStack.m_85849_();
      super.m_7392_(moto, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(MotorcycleEntity moto) {
      int skin = moto.getSkin();
      return skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(moto, TEXTURE);
   }
}
