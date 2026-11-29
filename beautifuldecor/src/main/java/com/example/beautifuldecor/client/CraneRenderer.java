package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.CraneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class CraneRenderer extends EntityRenderer<CraneEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/tower_crane.png");
   private final CraneModel model;
   private static final ResourceLocation BLACK = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/black_concrete.png");

   public CraneRenderer(Context context) {
      super(context);
      this.model = new CraneModel(context.bakeLayer(CraneModel.LAYER));
      this.shadowRadius = 2.0F;
   }

   public boolean shouldRender(CraneEntity crane, Frustum frustum, double x, double y, double z) {
      return true;
   }

   private static void draw(ModelPart part, PoseStack ps, VertexConsumer vc, int light) {
      part.render(ps, vc, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
   }

   private static void place(ModelPart p, float x, float y, float z, float sx, float sy, float sz) {
      p.setPos(x, y, z);
      p.xScale = sx;
      p.yScale = sy;
      p.zScale = sz;
   }

   public void render(CraneEntity crane, float entityYaw, float partial, PoseStack ps, MultiBufferSource buffers, int packedLight) {
      CraneModel m = this.model;
      float slew = crane.visual(0, partial);
      float trolley = crane.visual(1, partial);
      float rope = crane.visual(2, partial);
      float ox = crane.visual(3, partial);
      float oz = crane.visual(4, partial);
      float sink = crane.visual(5, partial);
      double yaw = slew * 0.017453292F;
      BlockPos headPos = BlockPos.containing(crane.getX(), crane.getY() + 50.0, crane.getZ());
      BlockPos hookPos = BlockPos.containing(
         crane.getX() - Mth.sin((float)yaw) * trolley, crane.getY() + 50.0 - rope, crane.getZ() + Mth.cos((float)yaw) * trolley
      );
      int headLight = LevelRenderer.getLightColor(crane.level(), headPos);
      int hookLight = LevelRenderer.getLightColor(crane.level(), hookPos);
      VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
      ps.pushPose();
      ps.scale(-1.0F, -1.0F, 1.0F);
      draw(m.base, ps, solid, packedLight);

      for (int i = 0; i < 50; i++) {
         ps.pushPose();
         ps.translate(0.0, -i, 0.0);
         draw(m.towerSeg, ps, solid, i < 3 ? packedLight : headLight);
         ps.popPose();
      }

      ps.popPose();
      ps.pushPose();
      ps.mulPose(Axis.YP.rotationDegrees(180.0F - slew));
      ps.scale(-1.0F, -1.0F, 1.0F);
      ps.translate(0.0, -50.0, 0.0);
      draw(m.head, ps, solid, headLight);
      place(m.panel, 36.0F, -14.0F, -18.0F, 0.5F, 0.5F, 1.0F);
      draw(m.panel, ps, solid, headLight);
      place(m.console, 36.0F, -26.0F, -18.0F, 1.0F, 1.0F, 1.0F);
      draw(m.console, ps, solid, headLight);
      this.drawScreen(ps, buffers);
      float a1 = (float)Math.atan2(74.0, 650.0);
      place(m.pendantF, 0.0F, -88.0F, 0.0F, 1.0F, 1.0F, (float)Math.hypot(74.0, 650.0) / 16.0F);
      m.pendantF.xRot = a1;
      draw(m.pendantF, ps, solid, headLight);
      float a2 = (float)Math.atan2(74.0, 200.0);
      place(m.pendantB, 0.0F, -88.0F, 0.0F, 1.0F, 1.0F, (float)Math.hypot(74.0, 200.0) / 16.0F);
      m.pendantB.xRot = -a2;
      draw(m.pendantB, ps, solid, headLight);
      float tz = -trolley * 16.0F;
      place(m.trolley, 0.0F, 0.0F, tz, 1.0F, 1.0F, 1.0F);
      draw(m.trolley, ps, solid, headLight);
      place(m.rope, 0.0F, 0.0F, tz, 1.0F, Math.max(rope, 0.01F), 1.0F);
      draw(m.rope, ps, solid, hookLight);
      float fy = rope * 16.0F;
      float plateH = 2.0F + sink;
      place(m.hook, 0.0F, fy, tz, 1.0F, 1.0F, 1.0F);
      draw(m.hook, ps, solid, hookLight);

      for (int s = -1; s <= 1; s += 2) {
         place(m.barX, 0.0F, fy, tz + s * oz * 8.0F, ox, 1.0F, 1.0F);
         if (s != 0) {
            draw(m.barX, ps, solid, hookLight);
            place(m.plateX, 0.0F, fy, tz + s * oz * 8.0F, ox, plateH, 1.0F);
            draw(m.plateX, ps, solid, hookLight);
            place(m.plateZ, s * ox * 8.0F, fy, tz, 1.0F, plateH, oz);
            draw(m.plateZ, ps, solid, hookLight);
            place(m.barZ, s * ox * 8.0F, fy, tz, 1.0F, 1.0F, oz);
            draw(m.barZ, ps, solid, hookLight);
         } else {
            draw(m.barX, ps, solid, hookLight);
            place(m.barZ, 0.0F, fy, tz, 1.0F, 1.0F, oz);
            draw(m.barZ, ps, solid, hookLight);
         }
      }

      if (crane.isLightOn()) {
         draw(m.lamps, ps, buffers.getBuffer(RenderType.eyes(TEXTURE)), 15728880);
      } else {
         draw(m.lamps, ps, solid, headLight);
      }

      m.glass.render(ps, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), headLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 0.3F);
      ps.popPose();
      CraneCargoClient.Cargo cargo = CraneCargoClient.get(crane.getId());
      if (cargo != null) {
         ps.pushPose();
         ps.translate(-Mth.sin((float)yaw) * trolley + cargo.ax, 50.0 - rope + cargo.ay, Mth.cos((float)yaw) * trolley + cargo.az);
         cargo.render(ps, buffers, hookLight);
         ps.popPose();
      }

      super.render(crane, entityYaw, partial, ps, buffers, packedLight);
   }

   private void drawScreen(PoseStack ps, MultiBufferSource buffers) {
      Pose pose = ps.last();
      ResourceLocation feed = CameraFeedManager.isRendering() ? null : CameraFeedManager.craneTexture();
      quad(buffers.getBuffer(RenderType.entityCutoutNoCull(BLACK)), pose, 36.0F, -37.0F, -18.0F, 13.0F, 6.0F, 0.0F, 0.0F, 1.0F, 1.0F);
      if (feed != null) {
         quad(buffers.getBuffer(RenderType.entityCutoutNoCull(feed)), pose, 36.0F, -37.0F, -17.9F, 12.0F, 4.8F, 0.0F, 1.0F, 1.0F, 0.0F);
      }
   }

   private static void quad(VertexConsumer vc, Pose pose, float cx, float cy, float z, float hw, float hh, float u0, float v0, float u1, float v1) {
      float xl = (cx + hw) / 16.0F;
      float xr = (cx - hw) / 16.0F;
      float yt = (cy - hh) / 16.0F;
      float yb = (cy + hh) / 16.0F;
      float zz = z / 16.0F;
      int full = 15728880;
      vc.vertex(pose.pose(), xl, yt, zz)
         .color(255, 255, 255, 255)
         .uv(u0, v0)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(full)
         .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
      vc.vertex(pose.pose(), xl, yb, zz)
         .color(255, 255, 255, 255)
         .uv(u0, v1)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(full)
         .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
      vc.vertex(pose.pose(), xr, yb, zz)
         .color(255, 255, 255, 255)
         .uv(u1, v1)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(full)
         .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
      vc.vertex(pose.pose(), xr, yt, zz)
         .color(255, 255, 255, 255)
         .uv(u1, v0)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(full)
         .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
   }

   public ResourceLocation getTextureLocation(CraneEntity crane) {
      return TEXTURE;
   }
}
