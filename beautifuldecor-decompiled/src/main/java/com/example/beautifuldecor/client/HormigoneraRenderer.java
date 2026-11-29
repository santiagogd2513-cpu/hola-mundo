package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.HormigoneraEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class HormigoneraRenderer extends EntityRenderer<HormigoneraEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/hormigonera.png");
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/hormigonera_glow.png");
   private final HormigoneraModel model;

   public HormigoneraRenderer(Context context) {
      super(context);
      this.model = new HormigoneraModel(context.m_174023_(HormigoneraModel.LAYER));
      this.f_114477_ = 1.8F;
   }

   public void render(HormigoneraEntity car, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      ResourceLocation texture = VehiclePaintTextures.textureFor(car, TEXTURE);
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      VehicleRollRender.pitch(poseStack, car, partialTick);
      VehicleRollRender.apply(poseStack, car, partialTick);
      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85837_(0.0, -1.501, 0.0);
      this.model.pose(car.getWheelRot(partialTick), car.getSteer(partialTick));
      this.model.setSkin(0);
      this.model.setDrum(car.getDrumRot(partialTick));
      this.model.showGlass(false);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110458_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      if (car.isLightOn()) {
         this.model.setBarPhase(-1);
         this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110488_(GLOW)), 15728880, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      this.model.showGlass(true);
      this.model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110470_(texture)), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 0.38F);
      poseStack.m_85849_();
      super.m_7392_(car, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(HormigoneraEntity car) {
      return VehiclePaintTextures.textureFor(car, TEXTURE);
   }
}
