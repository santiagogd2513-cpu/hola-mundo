package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.PickupEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class PickupRenderer extends EntityRenderer<PickupEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/ford_f150.png");
   private static final ResourceLocation[] SKINS = new ResourceLocation[]{
      null,
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/ford_f150_police.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/ford_f150_delivery.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/ford_f150_construction.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/ford_f150_fire.png"),
      ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/ford_f150_tow.png")
   };
   private static final ResourceLocation CRANE_TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/ford_f150_crane_parts.png");
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/ford_f150_glow.png");
   private final PickupModel model;
   private final CranePartsModel craneModel;

   public PickupRenderer(Context context) {
      super(context);
      this.model = new PickupModel(context.bakeLayer(PickupModel.LAYER));
      this.craneModel = new CranePartsModel(context.bakeLayer(CranePartsModel.LAYER));
      this.shadowRadius = 1.3F;
   }

   public void render(PickupEntity truck, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      int skin = truck.getSkin();
      ResourceLocation texture = skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(truck, TEXTURE);
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      VehicleRollRender.pitch(poseStack, truck, partialTick);
      VehicleRollRender.apply(poseStack, truck, partialTick);
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      poseStack.translate(0.0, -1.501, 0.0);
      this.model.pose(truck.getWheelRot(partialTick), truck.getSteer(partialTick));
      this.model.setSkin(skin);
      this.model.showGlass(false);
      this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      if (skin == 5) {
         this.craneModel.renderAll(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(CRANE_TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
         if (truck.isSirenOn() && truck.tickCount / 5 % 2 == 0) {
            this.craneModel.renderBeacon(poseStack, bufferSource.getBuffer(RenderType.eyes(CRANE_TEXTURE)), 15728880, OverlayTexture.NO_OVERLAY);
         }
      }

      if (truck.isLightOn() || truck.isSirenOn() && skin != 5) {
         this.model.setBarPhase(truck.isSirenOn() && skin != 5 ? truck.tickCount / 5 % 2 : -1);
         this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.eyes(GLOW)), 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      this.model.showGlass(true);
      this.model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityTranslucentCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 0.38F);
      poseStack.popPose();
      super.render(truck, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(PickupEntity truck) {
      int skin = truck.getSkin();
      return skin > 0 && skin < SKINS.length ? SKINS[skin] : VehiclePaintTextures.textureFor(truck, TEXTURE);
   }
}
