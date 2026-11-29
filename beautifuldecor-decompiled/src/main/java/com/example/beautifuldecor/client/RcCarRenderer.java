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
      this.model = new RcCarModel(context.m_174023_(RcCarModel.LAYER));
      this.f_114477_ = 0.35F;
   }

   public void render(RcCarEntity car, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85837_(0.0, -0.7505, 0.0);
      poseStack.m_85841_(0.5F, 0.5F, 0.5F);
      this.model.pose(car.getWheelRot(partialTick), car.getSteer(partialTick));
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110458_(TEXTURE)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      poseStack.m_85849_();
      super.m_7392_(car, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(RcCarEntity car) {
      return TEXTURE;
   }
}
