package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.SemiTruckEntity;
import com.example.beautifuldecor.entity.TrailerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

public class TrailerRenderer extends EntityRenderer<TrailerEntity> {
   private static final ResourceLocation[] TEXTURES = new ResourceLocation[]{
      tex("trailer_cargo"), tex("trailer_logs"), tex("trailer_tank"), tex("trailer_carrier")
   };
   private static final ResourceLocation[] GLOWS = new ResourceLocation[]{
      tex("trailer_cargo_glow"), tex("trailer_logs_glow"), tex("trailer_tank_glow"), tex("trailer_carrier_glow")
   };
   private final TrailerCargoModel cargo;
   private final TrailerLogsModel logs;
   private final TrailerTankModel tank;
   private final TrailerCarrierModel carrier;

   public TrailerRenderer(Context context) {
      super(context);
      this.cargo = new TrailerCargoModel(context.bakeLayer(TrailerCargoModel.LAYER));
      this.logs = new TrailerLogsModel(context.bakeLayer(TrailerLogsModel.LAYER));
      this.tank = new TrailerTankModel(context.bakeLayer(TrailerTankModel.LAYER));
      this.carrier = new TrailerCarrierModel(context.bakeLayer(TrailerCarrierModel.LAYER));
      this.shadowRadius = 0.0F;
   }

   private static ResourceLocation tex(String name) {
      return ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/" + name + ".png");
   }

   public boolean shouldRender(TrailerEntity trailer, Frustum frustum, double x, double y, double z) {
      return true;
   }

   public void render(TrailerEntity trailer, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      int kind = Math.max(0, Math.min(3, trailer.getKind()));
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      float pitch = trailer.getPitch(partialTick);
      if (Math.abs(pitch) > 0.05F) {
         poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
      }

      if (kind == 1) {
         this.renderLogs(trailer, poseStack, bufferSource, packedLight);
      }

      poseStack.pushPose();
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      poseStack.translate(0.0, -1.501, 0.0);
      float wheel = trailer.getWheelRot(partialTick);
      boolean legs = !trailer.isCoupled();

      EntityModel model = switch (kind) {
         case 1 -> {
            this.logs.pose(wheel, legs);
            yield this.logs;
         }
         case 2 -> {
            this.tank.pose(wheel, legs);
            yield this.tank;
         }
         case 3 -> {
            this.carrier.pose(wheel, legs, trailer.getRampLow(partialTick), trailer.getRampHigh(partialTick));
            yield this.carrier;
         }
         default -> {
            this.cargo.pose(wheel, legs);
            yield this.cargo;
         }
      };
      model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURES[kind])), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      SemiTruckEntity tractor = trailer.getTractor();
      if (tractor != null && tractor.isLightOn()) {
         model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.eyes(GLOWS[kind])), 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      poseStack.popPose();
      poseStack.popPose();
      super.render(trailer, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   private void renderLogs(TrailerEntity trailer, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      BlockState[] pile = trailer.getPileStates();
      if (pile.length != 0) {
         BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();

         for (int i = 0; i < pile.length; i++) {
            int col = i % 5;
            int row = i / 5 % 22;
            int layer = i / 110;
            poseStack.pushPose();
            poseStack.translate(-1.25 + col * 0.5, 1.1875 + layer * 0.5, 0.5 + row * 0.5);
            poseStack.scale(0.5F, 0.5F, 0.5F);
            renderer.renderSingleBlock(pile[i], poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
         }
      }
   }

   public ResourceLocation getTextureLocation(TrailerEntity trailer) {
      return TEXTURES[Math.max(0, Math.min(3, trailer.getKind()))];
   }
}
