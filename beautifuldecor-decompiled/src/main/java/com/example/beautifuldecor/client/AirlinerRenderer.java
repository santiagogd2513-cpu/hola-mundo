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
      this.model = new AirlinerModel(context.m_174023_(AirlinerModel.LAYER));
      this.f_114477_ = 4.0F;
   }

   public void render(AirlinerEntity airliner, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      ResourceLocation texture = VehiclePaintTextures.textureFor(airliner, TEXTURE);
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      float pitch = airliner.getPitchVisual(partialTick);
      if (pitch != 0.0F) {
         poseStack.m_85837_(0.0, 0.0, 1.5);
         poseStack.m_252781_(Axis.f_252529_.m_252977_(-pitch));
         poseStack.m_85837_(0.0, 0.0, -1.5);
      }

      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85841_(4.0F, 4.0F, 4.0F);
      poseStack.m_85837_(0.0, -1.501, 0.0);
      this.model.pose(airliner.getFanAngle(partialTick), airliner.getWheelAngle(partialTick), airliner.getGearPosition(partialTick));
      this.model.showGlass(false);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110458_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      if (airliner.isLightOn()) {
         this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110488_(GLOW)), 15728880, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      this.model.showGlass(true);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110470_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 0.38F);
      poseStack.m_85849_();
      super.m_7392_(airliner, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(AirlinerEntity airliner) {
      return VehiclePaintTextures.textureFor(airliner, TEXTURE);
   }
}
