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
      this.model = new CraneModel(context.m_174023_(CraneModel.LAYER));
      this.f_114477_ = 2.0F;
   }

   public boolean shouldRender(CraneEntity crane, Frustum frustum, double x, double y, double z) {
      return true;
   }

   private static void draw(ModelPart part, PoseStack ps, VertexConsumer vc, int light) {
      part.m_104306_(ps, vc, light, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 1.0F);
   }

   private static void place(ModelPart p, float x, float y, float z, float sx, float sy, float sz) {
      p.m_104227_(x, y, z);
      p.f_233553_ = sx;
      p.f_233554_ = sy;
      p.f_233555_ = sz;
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
      BlockPos headPos = BlockPos.m_274561_(crane.m_20185_(), crane.m_20186_() + 50.0, crane.m_20189_());
      BlockPos hookPos = BlockPos.m_274561_(
         crane.m_20185_() - Mth.m_14031_((float)yaw) * trolley, crane.m_20186_() + 50.0 - rope, crane.m_20189_() + Mth.m_14089_((float)yaw) * trolley
      );
      int headLight = LevelRenderer.m_109541_(crane.m_9236_(), headPos);
      int hookLight = LevelRenderer.m_109541_(crane.m_9236_(), hookPos);
      VertexConsumer solid = buffers.m_6299_(RenderType.m_110458_(TEXTURE));
      ps.m_85836_();
      ps.m_85841_(-1.0F, -1.0F, 1.0F);
      draw(m.base, ps, solid, packedLight);

      for (int i = 0; i < 50; i++) {
         ps.m_85836_();
         ps.m_85837_(0.0, -i, 0.0);
         draw(m.towerSeg, ps, solid, i < 3 ? packedLight : headLight);
         ps.m_85849_();
      }

      ps.m_85849_();
      ps.m_85836_();
      ps.m_252781_(Axis.f_252436_.m_252977_(180.0F - slew));
      ps.m_85841_(-1.0F, -1.0F, 1.0F);
      ps.m_85837_(0.0, -50.0, 0.0);
      draw(m.head, ps, solid, headLight);
      place(m.panel, 36.0F, -14.0F, -18.0F, 0.5F, 0.5F, 1.0F);
      draw(m.panel, ps, solid, headLight);
      place(m.console, 36.0F, -26.0F, -18.0F, 1.0F, 1.0F, 1.0F);
      draw(m.console, ps, solid, headLight);
      this.drawScreen(ps, buffers);
      float a1 = (float)Math.atan2(74.0, 650.0);
      place(m.pendantF, 0.0F, -88.0F, 0.0F, 1.0F, 1.0F, (float)Math.hypot(74.0, 650.0) / 16.0F);
      m.pendantF.f_104203_ = a1;
      draw(m.pendantF, ps, solid, headLight);
      float a2 = (float)Math.atan2(74.0, 200.0);
      place(m.pendantB, 0.0F, -88.0F, 0.0F, 1.0F, 1.0F, (float)Math.hypot(74.0, 200.0) / 16.0F);
      m.pendantB.f_104203_ = -a2;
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
         draw(m.lamps, ps, buffers.m_6299_(RenderType.m_110488_(TEXTURE)), 15728880);
      } else {
         draw(m.lamps, ps, solid, headLight);
      }

      m.glass.m_104306_(ps, buffers.m_6299_(RenderType.m_110473_(TEXTURE)), headLight, OverlayTexture.f_118083_, 1.0F, 1.0F, 1.0F, 0.3F);
      ps.m_85849_();
      CraneCargoClient.Cargo cargo = CraneCargoClient.get(crane.m_19879_());
      if (cargo != null) {
         ps.m_85836_();
         ps.m_85837_(-Mth.m_14031_((float)yaw) * trolley + cargo.ax, 50.0 - rope + cargo.ay, Mth.m_14089_((float)yaw) * trolley + cargo.az);
         cargo.render(ps, buffers, hookLight);
         ps.m_85849_();
      }

      super.m_7392_(crane, entityYaw, partial, ps, buffers, packedLight);
   }

   private void drawScreen(PoseStack ps, MultiBufferSource buffers) {
      Pose pose = ps.m_85850_();
      ResourceLocation feed = CameraFeedManager.isRendering() ? null : CameraFeedManager.craneTexture();
      quad(buffers.m_6299_(RenderType.m_110458_(BLACK)), pose, 36.0F, -37.0F, -18.0F, 13.0F, 6.0F, 0.0F, 0.0F, 1.0F, 1.0F);
      if (feed != null) {
         quad(buffers.m_6299_(RenderType.m_110458_(feed)), pose, 36.0F, -37.0F, -17.9F, 12.0F, 4.8F, 0.0F, 1.0F, 1.0F, 0.0F);
      }
   }

   private static void quad(VertexConsumer vc, Pose pose, float cx, float cy, float z, float hw, float hh, float u0, float v0, float u1, float v1) {
      float xl = (cx + hw) / 16.0F;
      float xr = (cx - hw) / 16.0F;
      float yt = (cy - hh) / 16.0F;
      float yb = (cy + hh) / 16.0F;
      float zz = z / 16.0F;
      int full = 15728880;
      vc.m_252986_(pose.m_252922_(), xl, yt, zz)
         .m_6122_(255, 255, 255, 255)
         .m_7421_(u0, v0)
         .m_86008_(OverlayTexture.f_118083_)
         .m_85969_(full)
         .m_252939_(pose.m_252943_(), 0.0F, 0.0F, 1.0F)
         .m_5752_();
      vc.m_252986_(pose.m_252922_(), xl, yb, zz)
         .m_6122_(255, 255, 255, 255)
         .m_7421_(u0, v1)
         .m_86008_(OverlayTexture.f_118083_)
         .m_85969_(full)
         .m_252939_(pose.m_252943_(), 0.0F, 0.0F, 1.0F)
         .m_5752_();
      vc.m_252986_(pose.m_252922_(), xr, yb, zz)
         .m_6122_(255, 255, 255, 255)
         .m_7421_(u1, v1)
         .m_86008_(OverlayTexture.f_118083_)
         .m_85969_(full)
         .m_252939_(pose.m_252943_(), 0.0F, 0.0F, 1.0F)
         .m_5752_();
      vc.m_252986_(pose.m_252922_(), xr, yt, zz)
         .m_6122_(255, 255, 255, 255)
         .m_7421_(u1, v0)
         .m_86008_(OverlayTexture.f_118083_)
         .m_85969_(full)
         .m_252939_(pose.m_252943_(), 0.0F, 0.0F, 1.0F)
         .m_5752_();
   }

   public ResourceLocation getTextureLocation(CraneEntity crane) {
      return TEXTURE;
   }
}
