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
      this.cargo = new TrailerCargoModel(context.m_174023_(TrailerCargoModel.LAYER));
      this.logs = new TrailerLogsModel(context.m_174023_(TrailerLogsModel.LAYER));
      this.tank = new TrailerTankModel(context.m_174023_(TrailerTankModel.LAYER));
      this.carrier = new TrailerCarrierModel(context.m_174023_(TrailerCarrierModel.LAYER));
      this.f_114477_ = 0.0F;
   }

   private static ResourceLocation tex(String name) {
      return ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/" + name + ".png");
   }

   public boolean shouldRender(TrailerEntity trailer, Frustum frustum, double x, double y, double z) {
      return true;
   }

   public void render(TrailerEntity trailer, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      int kind = Math.max(0, Math.min(3, trailer.getKind()));
      poseStack.m_85836_();
      poseStack.m_252781_(Axis.f_252436_.m_252977_(180.0F - entityYaw));
      float pitch = trailer.getPitch(partialTick);
      if (Math.abs(pitch) > 0.05F) {
         poseStack.m_252781_(Axis.f_252529_.m_252977_(-pitch));
      }

      if (kind == 1) {
         this.renderLogs(trailer, poseStack, bufferSource, packedLight);
      }

      poseStack.m_85836_();
      poseStack.m_85841_(-1.0F, -1.0F, 1.0F);
      poseStack.m_85837_(0.0, -1.501, 0.0);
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
      model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110458_(TEXTURES[kind])), packedLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      SemiTruckEntity tractor = trailer.getTractor();
      if (tractor != null && tractor.isLightOn()) {
         model.m_7695_(poseStack, bufferSource.m_6299_(RenderType.m_110488_(GLOWS[kind])), 15728880, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      poseStack.m_85849_();
      poseStack.m_85849_();
      super.m_7392_(trailer, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   private void renderLogs(TrailerEntity trailer, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      BlockState[] pile = trailer.getPileStates();
      if (pile.length != 0) {
         BlockRenderDispatcher renderer = Minecraft.m_91087_().m_91289_();

         for (int i = 0; i < pile.length; i++) {
            int col = i % 5;
            int row = i / 5 % 22;
            int layer = i / 110;
            poseStack.m_85836_();
            poseStack.m_85837_(-1.25 + col * 0.5, 1.1875 + layer * 0.5, 0.5 + row * 0.5);
            poseStack.m_85841_(0.5F, 0.5F, 0.5F);
            renderer.m_110912_(pile[i], poseStack, bufferSource, packedLight, OverlayTexture.f_118083_);
            poseStack.m_85849_();
         }
      }
   }

   public ResourceLocation getTextureLocation(TrailerEntity trailer) {
      return TEXTURES[Math.max(0, Math.min(3, trailer.getKind()))];
   }
}
