package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.HoseEntity;
import com.example.beautifuldecor.entity.HoseTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class HoseRenderer extends EntityRenderer<HoseEntity> {
   private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/block/white_concrete.png");
   private static final int SEGMENTS = 18;
   private static final float RADIUS = 0.055F;

   public HoseRenderer(Context context) {
      super(context);
      this.f_114477_ = 0.0F;
   }

   public ResourceLocation getTextureLocation(HoseEntity entity) {
      return WHITE;
   }

   public boolean shouldRender(HoseEntity entity, Frustum frustum, double x, double y, double z) {
      return true;
   }

   public void render(HoseEntity hose, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
      Entity e = hose.m_9236_().m_6815_(hose.trailerId());
      Vec3 origin = hose.m_20318_(partialTick);
      Vec3 a = new Vec3(0.0, 0.2, 0.0);
      BlockPos tb = hose.targetBlock();
      Vec3 b;
      if (tb != null) {
         b = (hose.m_9236_().m_7702_(tb) instanceof HoseTarget t ? t.hosePort(partialTick) : Vec3.m_82512_(tb)).m_82546_(origin);
      } else if (e instanceof HoseTarget trailer) {
         b = trailer.hosePort(partialTick).m_82546_(origin);
      } else {
         b = a.m_82520_(0.0, -0.6, 0.0);
      }

      VertexConsumer vc = buffers.m_6299_(RenderType.m_110458_(WHITE));
      Pose pose = poseStack.m_85850_();
      double len = b.m_82554_(a);
      double sag = Math.min(2.6, 0.25 + len * 0.16);
      Vec3 mid = origin.m_82549_(a.m_82549_(b).m_82490_(0.5));
      double ground = groundBelow(hose, mid.f_82479_, Math.min(origin.f_82480_ + a.f_82480_, origin.f_82480_ + b.f_82480_) + 0.3, mid.f_82481_);
      sag = Math.min(sag, Math.max(0.0, mid.f_82480_ - ground - 0.08));
      Vec3 prev = null;

      for (int i = 0; i <= 18; i++) {
         double t = i / 18.0;
         Vec3 p = a.m_82549_(b.m_82546_(a).m_82490_(t)).m_82520_(0.0, -sag * 4.0 * t * (1.0 - t), 0.0);
         if (prev != null) {
            tube(pose, vc, light, prev, p, 0.055F, 28, 28, 32);
         }

         prev = p;
      }

      blob(pose, vc, light, a, 0.11F, 214, 170, 60);
      blob(pose, vc, light, b, 0.1F, 200, 160, 60);
      if (hose.isFlowing()) {
         blob(pose, vc, 15728880, a.m_82520_(0.0, 0.0, 0.0), 0.05F, 255, 230, 140);
      }

      super.m_7392_(hose, entityYaw, partialTick, poseStack, buffers, light);
   }

   private static double groundBelow(HoseEntity hose, double x, double fromY, double z) {
      MutableBlockPos mp = new MutableBlockPos();
      int y0 = (int)Math.floor(fromY);

      for (int y = y0; y >= y0 - 8; y--) {
         mp.m_122178_(Mth.m_14107_(x), y, Mth.m_14107_(z));
         BlockState state = hose.m_9236_().m_8055_(mp);
         if (!state.m_60812_(hose.m_9236_(), mp).m_83281_()) {
            return y + state.m_60812_(hose.m_9236_(), mp).m_83297_(Axis.Y);
         }
      }

      return y0 - 8.0;
   }

   private static void blob(Pose pose, VertexConsumer vc, int light, Vec3 c, float r, int cr, int cg, int cb) {
      float x0 = (float)c.f_82479_ - r;
      float y0 = (float)c.f_82480_ - r;
      float z0 = (float)c.f_82481_ - r;
      float x1 = (float)c.f_82479_ + r;
      float y1 = (float)c.f_82480_ + r;
      float z1 = (float)c.f_82481_ + r;
      quad(pose, vc, light, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1.0F, 0.0F, 0.0F, cr, cg, cb);
      quad(pose, vc, light, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1.0F, 0.0F, 0.0F, cr, cg, cb);
      quad(pose, vc, light, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0.0F, 1.0F, 0.0F, cr, cg, cb);
      quad(pose, vc, light, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0.0F, -1.0F, 0.0F, cr, cg, cb);
      quad(pose, vc, light, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0.0F, 0.0F, 1.0F, cr, cg, cb);
      quad(pose, vc, light, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0.0F, 0.0F, -1.0F, cr, cg, cb);
   }

   private static void tube(Pose pose, VertexConsumer vc, int light, Vec3 p0, Vec3 p1, float r, int cr, int cg, int cb) {
      Vec3 d = p1.m_82546_(p0);
      if (!(d.m_82556_() < 1.0E-8)) {
         d = d.m_82541_();
         Vec3 ref = Math.abs(d.f_82480_) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 u = d.m_82537_(ref).m_82541_().m_82490_(r);
         Vec3 v = d.m_82537_(u).m_82541_().m_82490_(r);
         Vec3[] c0 = new Vec3[]{p0.m_82549_(u).m_82549_(v), p0.m_82546_(u).m_82549_(v), p0.m_82546_(u).m_82546_(v), p0.m_82549_(u).m_82546_(v)};
         Vec3[] c1 = new Vec3[]{p1.m_82549_(u).m_82549_(v), p1.m_82546_(u).m_82549_(v), p1.m_82546_(u).m_82546_(v), p1.m_82549_(u).m_82546_(v)};

         for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            Vec3 n = c0[i].m_82549_(c0[j]).m_82546_(p0.m_82490_(2.0)).m_82541_();
            quad(
               pose,
               vc,
               light,
               (float)c0[i].f_82479_,
               (float)c0[i].f_82480_,
               (float)c0[i].f_82481_,
               (float)c0[j].f_82479_,
               (float)c0[j].f_82480_,
               (float)c0[j].f_82481_,
               (float)c1[j].f_82479_,
               (float)c1[j].f_82480_,
               (float)c1[j].f_82481_,
               (float)c1[i].f_82479_,
               (float)c1[i].f_82480_,
               (float)c1[i].f_82481_,
               (float)n.f_82479_,
               (float)n.f_82480_,
               (float)n.f_82481_,
               cr,
               cg,
               cb
            );
         }
      }
   }

   private static void quad(
      Pose pose,
      VertexConsumer vc,
      int light,
      float ax,
      float ay,
      float az,
      float bx,
      float by,
      float bz,
      float cx,
      float cy,
      float cz,
      float dx,
      float dy,
      float dz,
      float nx,
      float ny,
      float nz,
      int r,
      int g,
      int b
   ) {
      vertex(pose, vc, light, ax, ay, az, 0.0F, 1.0F, nx, ny, nz, r, g, b);
      vertex(pose, vc, light, bx, by, bz, 1.0F, 1.0F, nx, ny, nz, r, g, b);
      vertex(pose, vc, light, cx, cy, cz, 1.0F, 0.0F, nx, ny, nz, r, g, b);
      vertex(pose, vc, light, dx, dy, dz, 0.0F, 0.0F, nx, ny, nz, r, g, b);
   }

   private static void vertex(
      Pose pose, VertexConsumer vc, int light, float x, float y, float z, float u, float v, float nx, float ny, float nz, int r, int g, int b
   ) {
      vc.m_252986_(pose.m_252922_(), x, y, z)
         .m_6122_(r, g, b, 255)
         .m_7421_(u, v)
         .m_86008_(OverlayTexture.f_118083_)
         .m_85969_(light)
         .m_252939_(pose.m_252943_(), nx, ny, nz)
         .m_5752_();
   }
}
