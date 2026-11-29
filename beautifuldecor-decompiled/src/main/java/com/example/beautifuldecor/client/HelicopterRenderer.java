package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.HelicopterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class HelicopterRenderer extends EntityRenderer<HelicopterEntity> {
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/helicopter_glow.png");
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/helicopter.png");
   private static final ResourceLocation[] SKINS = new ResourceLocation[]{
      null,
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/helicopter_police.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/helicopter_fire.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/helicopter_news.png")
   };
   private static final double TILT_CENTER = 1.3;
   private final HelicopterModel model;

   public HelicopterRenderer(Context context) {
      super(context);
      this.model = new HelicopterModel(context.m_174023_(HelicopterModel.LAYER));
      this.f_114477_ = 1.6F;
   }

   public void render(HelicopterEntity helicopter, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      int skin = helicopter.getSkin();
      ResourceLocation texture = skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(helicopter, TEXTURE);
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      float pitch = helicopter.getPitchVisual(partialTick);
      float roll = helicopter.getRollVisual(partialTick);
      if (pitch != 0.0F || roll != 0.0F) {
         poseStack.m_85837_(0.0, 1.3, 0.0);
         poseStack.m_252781_(Axis.f_252529_.m_252977_(-pitch));
         poseStack.m_252781_(Axis.f_252403_.m_252977_(roll));
         poseStack.m_85837_(0.0, -1.3, 0.0);
      }

      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85837_(0.0, -1.501, 0.0);
      this.model.pose(helicopter.getRotorAngle(partialTick), helicopter.getTailAngle(partialTick));
      this.model.setSkin(skin);
      this.model.showGlass(false);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110458_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      if (helicopter.isLightOn() || helicopter.isSirenOn()) {
         this.model.setBarPhase(helicopter.isSirenOn() ? helicopter.f_19797_ / 5 % 2 : -1);
         this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110488_(GLOW)), 15728880, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      this.model.showGlass(true);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110470_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 0.38F);
      poseStack.m_85849_();
      super.m_7392_(helicopter, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(HelicopterEntity helicopter) {
      int skin = helicopter.getSkin();
      return skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(helicopter, TEXTURE);
   }
}
