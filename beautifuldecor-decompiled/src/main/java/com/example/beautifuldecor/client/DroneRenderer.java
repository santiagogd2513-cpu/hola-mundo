package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.DroneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class DroneRenderer extends EntityRenderer<DroneEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/drone.png");
   private final DroneModel model;

   public DroneRenderer(Context context) {
      super(context);
      this.model = new DroneModel(context.m_174023_(DroneModel.LAYER));
      this.f_114477_ = 0.25F;
   }

   public void render(DroneEntity drone, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85837_(0.0, -1.501, 0.0);
      this.model.setupAnim(drone, 0.0F, 0.0F, drone.f_19797_ + partialTick, entityYaw, drone.m_146909_());
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110452_(TEXTURE)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      poseStack.m_85849_();
      super.m_7392_(drone, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(DroneEntity drone) {
      return TEXTURE;
   }
}
