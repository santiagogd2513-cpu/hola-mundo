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
      this.shadowRadius = 0.0F;
   }

   public ResourceLocation getTextureLocation(HoseEntity entity) {
      return WHITE;
   }

   public boolean shouldRender(HoseEntity entity, Frustum frustum, double x, double y, double z) {
      return true;
   }

   public void render(HoseEntity hose, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
      Entity e = hose.level().getEntity(hose.trailerId());
      Vec3 origin = hose.getPosition(partialTick);
      Vec3 a = new Vec3(0.0, 0.2, 0.0);
      BlockPos tb = hose.targetBlock();
      Vec3 b;
      if (tb != null) {
         b = (hose.level().getBlockEntity(tb) instanceof HoseTarget t ? t.hosePort(partialTick) : Vec3.atCenterOf(tb)).subtract(origin);
      } else if (e instanceof HoseTarget trailer) {
         b = trailer.hosePort(partialTick).subtract(origin);
      } else {
         b = a.add(0.0, -0.6, 0.0);
      }

      VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
      Pose pose = poseStack.last();
      double len = b.distanceTo(a);
      double sag = Math.min(2.6, 0.25 + len * 0.16);
      Vec3 mid = origin.add(a.add(b).scale(0.5));
      double ground = groundBelow(hose, mid.x, Math.min(origin.y + a.y, origin.y + b.y) + 0.3, mid.z);
      sag = Math.min(sag, Math.max(0.0, mid.y - ground - 0.08));
      Vec3 prev = null;

      for (int i = 0; i <= 18; i++) {
         double t = i / 18.0;
         Vec3 p = a.add(b.subtract(a).scale(t)).add(0.0, -sag * 4.0 * t * (1.0 - t), 0.0);
         if (prev != null) {
            tube(pose, vc, light, prev, p, 0.055F, 28, 28, 32);
         }

         prev = p;
      }

      blob(pose, vc, light, a, 0.11F, 214, 170, 60);
      blob(pose, vc, light, b, 0.1F, 200, 160, 60);
      if (hose.isFlowing()) {
         blob(pose, vc, 15728880, a.add(0.0, 0.0, 0.0), 0.05F, 255, 230, 140);
      }

      super.render(hose, entityYaw, partialTick, poseStack, buffers, light);
   }

   private static double groundBelow(HoseEntity hose, double x, double fromY, double z) {
      MutableBlockPos mp = new MutableBlockPos();
      int y0 = (int)Math.floor(fromY);

      for (int y = y0; y >= y0 - 8; y--) {
         mp.set(Mth.floor(x), y, Mth.floor(z));
         BlockState state = hose.level().getBlockState(mp);
         if (!state.getCollisionShape(hose.level(), mp).isEmpty()) {
            return y + state.getCollisionShape(hose.level(), mp).max(Axis.Y);
         }
      }

      return y0 - 8.0;
   }

   private static void blob(Pose pose, VertexConsumer vc, int light, Vec3 c, float r, int cr, int cg, int cb) {
      float x0 = (float)c.x - r;
      float y0 = (float)c.y - r;
      float z0 = (float)c.z - r;
      float x1 = (float)c.x + r;
      float y1 = (float)c.y + r;
      float z1 = (float)c.z + r;
      quad(pose, vc, light, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1.0F, 0.0F, 0.0F, cr, cg, cb);
      quad(pose, vc, light, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1.0F, 0.0F, 0.0F, cr, cg, cb);
      quad(pose, vc, light, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0.0F, 1.0F, 0.0F, cr, cg, cb);
      quad(pose, vc, light, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0.0F, -1.0F, 0.0F, cr, cg, cb);
      quad(pose, vc, light, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0.0F, 0.0F, 1.0F, cr, cg, cb);
      quad(pose, vc, light, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0.0F, 0.0F, -1.0F, cr, cg, cb);
   }

   private static void tube(Pose pose, VertexConsumer vc, int light, Vec3 p0, Vec3 p1, float r, int cr, int cg, int cb) {
      Vec3 d = p1.subtract(p0);
      if (!(d.lengthSqr() < 1.0E-8)) {
         d = d.normalize();
         Vec3 ref = Math.abs(d.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 u = d.cross(ref).normalize().scale(r);
         Vec3 v = d.cross(u).normalize().scale(r);
         Vec3[] c0 = new Vec3[]{p0.add(u).add(v), p0.subtract(u).add(v), p0.subtract(u).subtract(v), p0.add(u).subtract(v)};
         Vec3[] c1 = new Vec3[]{p1.add(u).add(v), p1.subtract(u).add(v), p1.subtract(u).subtract(v), p1.add(u).subtract(v)};

         for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            Vec3 n = c0[i].add(c0[j]).subtract(p0.scale(2.0)).normalize();
            quad(
               pose,
               vc,
               light,
               (float)c0[i].x,
               (float)c0[i].y,
               (float)c0[i].z,
               (float)c0[j].x,
               (float)c0[j].y,
               (float)c0[j].z,
               (float)c1[j].x,
               (float)c1[j].y,
               (float)c1[j].z,
               (float)c1[i].x,
               (float)c1[i].y,
               (float)c1[i].z,
               (float)n.x,
               (float)n.y,
               (float)n.z,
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
      vc.vertex(pose.pose(), x, y, z)
         .color(r, g, b, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(pose.normal(), nx, ny, nz)
         .endVertex();
   }
}
