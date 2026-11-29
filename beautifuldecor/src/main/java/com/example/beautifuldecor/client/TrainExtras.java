package com.example.beautifuldecor.client;

import com.example.beautifuldecor.ad.AdBrands;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class TrainExtras {
   private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/block/white_concrete.png");
   private static final int FULL_BRIGHT = 15728880;
   private static final float DOOR_W = 1.5F;
   private static final long TV_MILLIS = 6000L;

   private TrainExtras() {
   }

   private static float doorZ(TrainCarEntity.Variant v) {
      return switch (v) {
         case COACH_LOW, METRO_CAR -> 8.875F;
         case COACH_MID -> 8.625F;
         case COACH_HIGH -> 9.0F;
         default -> 0.0F;
      };
   }

   static void draw(TrainCarEntity car, TrainCarEntity.Variant v, PoseStack poseStack, MultiBufferSource buffers, int light, float partialTick) {
      Pose pose = poseStack.last();
      if (v.isCoach()) {
         drawDoors(car, v, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), light, partialTick);
         int tvs = car.tvMask();
         if (tvs != 0) {
            drawTvs(car, tvs, pose, buffers, light);
         }
      }

      double[] lb = TrainCarEntity.lightButton(v.id);
      if (lb != null) {
         boolean on = car.lightsOn();
         box(
            pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)),
            on ? 15728880 : light,
            (float)lb[0] - 0.07F,
            (float)lb[1] - 0.07F,
            (float)lb[2] - 0.07F,
            (float)lb[0] + 0.07F,
            (float)lb[1] + 0.07F,
            (float)lb[2] + 0.07F,
            on ? 255 : 120,
            on ? 236 : 104,
            on ? 120 : 40
         );
      }

      double[] btn = TrainCarEntity.doorButton(v.id);
      if (btn != null) {
         VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
         boolean open = car.doorsOpen();
         int r = open ? 60 : 255;
         int g = open ? 230 : 190;
         int b = open ? 90 : 40;

         for (int s = -1; s <= 1; s += 2) {
            float x = (float)(s * Math.abs(btn[0]));
            box(pose, vc, 15728880, x - 0.09F, (float)btn[1] - 0.09F, (float)btn[2] - 0.09F, x + 0.09F, (float)btn[1] + 0.09F, (float)btn[2] + 0.09F, r, g, b);
         }
      }
   }

   private static void drawDoors(TrainCarEntity car, TrainCarEntity.Variant v, Pose pose, VertexConsumer vc, int light, float partialTick) {
      float p = car.doorProgress(partialTick);
      float zc = doorZ(v);
      float y0 = 1.45F;
      float y1 = 4.05F;

      for (int side = -1; side <= 1; side += 2) {
         for (int end = -1; end <= 1; end += 2) {
            float z = zc * end;
            float xo = 1.5F * side;
            float xf = 1.64F * side;
            float xl = 1.7F * side;
            if (p > 0.02F) {
               box(pose, vc, light, Math.min(xo, xf), y0, z - 0.75F, Math.max(xo, xf), y1, z + 0.75F, 26, 28, 36);
            }

            float w = 1.5F * (1.0F - 0.82F * p);
            float zEnd = z + end * 1.5F / 2.0F;
            float za = zEnd - end * w;
            float lo = Math.min(za, zEnd);
            float hi = Math.max(za, zEnd);
            float xa = Math.min(xf, xl);
            float xb = Math.max(xf, xl);
            box(pose, vc, light, xa, y0, lo, xb, y1, hi, 206, 210, 220);
            float margin = Math.min(0.12F, w / 4.0F);
            if (w > 0.4F) {
               float xw = side > 0 ? xb : xa;
               box(pose, vc, light, Math.min(xw, xw + 0.02F * side), 2.7F, lo + margin, Math.max(xw, xw + 0.02F * side), 3.9F, hi - margin, 60, 90, 130);
            }
         }
      }
   }

   private static void drawTvs(TrainCarEntity car, int mask, Pose pose, MultiBufferSource buffers, int light) {
      long millis = System.currentTimeMillis();
      int start = Math.floorMod(car.getId(), AdBrands.count());
      ResourceLocation poster = new ResourceLocation("beautifuldecor", AdBrands.posterPath(AdBrands.brand(AdBrands.posterIndex(start, millis))));
      VertexConsumer frame = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
      VertexConsumer screen = buffers.getBuffer(RenderType.entityCutoutNoCull(poster));
      float zWall = 9.82F;

      for (int bit = 0; bit < 2; bit++) {
         if ((mask & 1 << bit) != 0) {
            float cx = bit == 0 ? 0.85F : -0.85F;
            float cy = 3.25F;
            box(pose, frame, light, cx - 0.48F, cy - 0.28F, zWall - 0.1F, cx + 0.48F, cy + 0.28F, zWall, 22, 22, 26);
            float zs = zWall - 0.105F;
            float hx = 0.42F;
            float hy = 0.23F;
            screenQuad(pose, screen, cx - hx, cy - hy, cx + hx, cy + hy, zs);
         }
      }
   }

   private static void screenQuad(Pose pose, VertexConsumer vc, float x0, float y0, float x1, float y1, float z) {
      float v0 = 0.24F;
      float v1 = 0.76F;
      vertex(pose, vc, 15728880, x1, y0, z, 0.0F, v1, 0.0F, 0.0F, -1.0F, 255, 255, 255);
      vertex(pose, vc, 15728880, x0, y0, z, 1.0F, v1, 0.0F, 0.0F, -1.0F, 255, 255, 255);
      vertex(pose, vc, 15728880, x0, y1, z, 1.0F, v0, 0.0F, 0.0F, -1.0F, 255, 255, 255);
      vertex(pose, vc, 15728880, x1, y1, z, 0.0F, v0, 0.0F, 0.0F, -1.0F, 255, 255, 255);
   }

   private static void box(Pose pose, VertexConsumer vc, int light, float x0, float y0, float z0, float x1, float y1, float z1, int r, int g, int b) {
      face(pose, vc, light, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1.0F, 0.0F, 0.0F, r, g, b);
      face(pose, vc, light, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1.0F, 0.0F, 0.0F, r, g, b);
      face(pose, vc, light, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0.0F, 1.0F, 0.0F, r, g, b);
      face(pose, vc, light, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0.0F, -1.0F, 0.0F, r, g, b);
      face(pose, vc, light, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0.0F, 0.0F, 1.0F, r, g, b);
      face(pose, vc, light, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0.0F, 0.0F, -1.0F, r, g, b);
   }

   private static void face(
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
