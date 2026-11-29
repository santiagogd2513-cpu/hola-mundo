package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.TrainCarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class TrainCarRenderer extends EntityRenderer<TrainCarEntity> {
   private static final ResourceLocation[] TEXTURES = new ResourceLocation[TrainCarEntity.Variant.values().length];
   private static final ResourceLocation[] CARGO = new ResourceLocation[TrainCarEntity.Variant.values().length];
   private static final ResourceLocation[] GLOW;
   private final TrainCarModel[] models = new TrainCarModel[TrainCarEntity.Variant.values().length];
   private static final float FLOOR = 1.375F;
   private static final int LAYERS = 6;
   private static final float TILE = 1.0F;
   private static int tintR;
   private static int tintG;
   private static int tintB;

   public TrainCarRenderer(Context context) {
      super(context);

      for (TrainCarEntity.Variant v : TrainCarEntity.Variant.values()) {
         this.models[v.ordinal()] = new TrainCarModel(context.bakeLayer(TrainCarModel.layer(v.id)), v.id);
      }

      this.shadowRadius = 0.0F;
   }

   public void render(TrainCarEntity car, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      TrainCarEntity.Variant variant = car.variant();
      TrainCarModel model = this.models[variant.ordinal()];
      ResourceLocation texture = VehiclePaintTextures.textureFor(car, TEXTURES[variant.ordinal()]);
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      float pitch = car.getPitchVisual(partialTick);
      if (pitch != 0.0F) {
         poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
      }

      float roll = car.getRollOver(partialTick);
      if (Math.abs(roll) > 0.1F) {
         double edge = roll > 0.0F ? -1.5 : 1.5;
         poseStack.translate(edge, 0.0, 0.0);
         poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
         poseStack.translate(-edge, 0.0, 0.0);
      }

      if (CARGO[variant.ordinal()] != null) {
         float fill = car.fillFraction();
         if (fill > 0.0F) {
            float[] m = mound(variant);
            setTint(variant, car.cargoKind());
            poseStack.pushPose();
            poseStack.translate(0.0, 0.0, m[0]);
            drawCargo(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(CARGO[variant.ordinal()])), packedLight, fill, m[3], m[1], m[2], car.getId());
            poseStack.popPose();
         }
      }

      TrainExtras.draw(car, variant, poseStack, bufferSource, packedLight, partialTick);
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      poseStack.scale(2.0F, 2.0F, 2.0F);
      poseStack.translate(0.0, -1.501, 0.0);
      model.pose(car.getWheelAngle(partialTick));
      model.showGlass(false);
      model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      if (variant.hasGlass()) {
         model.showGlass(true);
         model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityTranslucentCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 0.38F);
      }

      if (car.lightsOn() && GLOW[variant.ordinal()] != null) {
         model.showGlass(false);
         model.renderToBuffer(
            poseStack, bufferSource.getBuffer(RenderType.eyes(GLOW[variant.ordinal()])), 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F
         );
      }

      poseStack.popPose();
      super.render(car, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   public ResourceLocation getTextureLocation(TrainCarEntity car) {
      return VehiclePaintTextures.textureFor(car, TEXTURES[car.variant().ordinal()]);
   }

   private static float[] mound(TrainCarEntity.Variant variant) {
      return switch (variant) {
         case COAL_WAGON -> new float[]{0.0F, 1.34F, 6.8F, 3.1F};
         case FOOD_WAGON -> new float[]{0.0F, 1.34F, 6.8F, 2.3F};
         case STEAM_CLASSIC, STEAM_MODERN -> new float[]{-8.375F, 1.3F, 2.45F, 2.0F};
         default -> new float[]{0.0F, 1.34F, 6.8F, 3.6F};
      };
   }

   private static void drawCargo(PoseStack poseStack, VertexConsumer vc, int light, float fill, float maxHeight, float halfX, float halfZ, int seed) {
      Pose pose = poseStack.last();
      float over = Math.max(0.0F, Math.min(1.0F, fill - 1.0F));
      float h = fill <= 1.0F ? fill * maxHeight : maxHeight * (1.0F + 0.5F * over);
      float t = maxHeight / 6.0F;
      float widen = 1.0F + 0.1F * over;

      for (int j = 0; j < 12; j++) {
         float y0 = j * t;
         if (h <= y0) {
            break;
         }

         float y1 = Math.min(h, (j + 1) * t);
         float frac = Math.min(1.0F, j / 5.0F * (1.0F - 0.5F * over));
         float shrink = 0.32F * (float)Math.pow(frac, 1.5);
         float hx = halfX * widen * (1.0F - shrink);
         float hz = (halfZ + 0.4F * over) * (1.0F - shrink * 0.8F);
         box(pose, vc, light, -hx, 1.375F + y0, -hz, hx, 1.375F + y1, hz, seed + j * 31);
      }
   }

   private static void box(Pose pose, VertexConsumer vc, int light, float x0, float y0, float z0, float x1, float y1, float z1, int seed) {
      for (float x = x0; x < x1 - 1.0E-4F; x++) {
         float xe = Math.min(x + 1.0F, x1);

         for (float z = z0; z < z1 - 1.0E-4F; z++) {
            float ze = Math.min(z + 1.0F, z1);
            int k = hash(seed, (int)(x * 8.0F), (int)(z * 8.0F));
            quad(pose, vc, light, x, y1, z, xe, y1, z, xe, y1, ze, x, y1, ze, 0.0F, 1.0F, 0.0F, k);
         }
      }

      for (float y = y0; y < y1 - 1.0E-4F; y++) {
         float ye = Math.min(y + 1.0F, y1);

         for (float z = z0; z < z1 - 1.0E-4F; z++) {
            float ze = Math.min(z + 1.0F, z1);
            int k = hash(seed, (int)(y * 8.0F), (int)(z * 8.0F) + 77);
            quad(pose, vc, light, x1, y, z, x1, y, ze, x1, ye, ze, x1, ye, z, 1.0F, 0.0F, 0.0F, k);
            quad(pose, vc, light, x0, y, z, x0, y, ze, x0, ye, ze, x0, ye, z, -1.0F, 0.0F, 0.0F, k + 1);
         }

         for (float x = x0; x < x1 - 1.0E-4F; x++) {
            float xe = Math.min(x + 1.0F, x1);
            int k = hash(seed, (int)(y * 8.0F) + 99, (int)(x * 8.0F));
            quad(pose, vc, light, x, y, z1, xe, y, z1, xe, ye, z1, x, ye, z1, 0.0F, 0.0F, 1.0F, k);
            quad(pose, vc, light, x, y, z0, xe, y, z0, xe, ye, z0, x, ye, z0, 0.0F, 0.0F, -1.0F, k + 1);
         }
      }
   }

   private static void setTint(TrainCarEntity.Variant variant, String kind) {
      tintB = 255;
      tintG = 255;
      tintR = 255;
      if (variant.cargo == TrainCarEntity.Cargo.MINERAL) {
         if (kind.isEmpty()) {
            tintR = 140;
            tintG = 143;
            tintB = 150;
         } else {
            String p = kind.substring(kind.indexOf(58) + 1);
            int[] c = null;
            if (p.contains("gold")) {
               c = new int[]{255, 205, 40};
            } else if (p.contains("copper")) {
               c = new int[]{235, 125, 80};
            } else if (p.contains("iron")) {
               c = new int[]{235, 235, 235};
            } else if (p.contains("diamond")) {
               c = new int[]{90, 245, 235};
            } else if (p.contains("emerald")) {
               c = new int[]{40, 235, 110};
            } else if (p.contains("redstone")) {
               c = new int[]{235, 30, 30};
            } else if (p.contains("lapis")) {
               c = new int[]{50, 90, 235};
            } else if (p.contains("coal")) {
               c = new int[]{70, 70, 76};
            } else if (p.contains("quartz")) {
               c = new int[]{250, 245, 235};
            } else if (p.contains("netherite")) {
               c = new int[]{110, 85, 80};
            } else if (p.contains("amethyst")) {
               c = new int[]{185, 130, 245};
            } else if (p.contains("glowstone")) {
               c = new int[]{255, 220, 120};
            }

            if (c == null) {
               c = new int[]{140, 143, 150};
            }

            tintR = c[0];
            tintG = c[1];
            tintB = c[2];
         }
      }
   }

   private static int hash(int a, int b, int c) {
      int h = a * 73856093 ^ b * 19349663 ^ c * 83492791;
      return (h ^ h >>> 13) & 3;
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
      int variant
   ) {
      float u0 = (variant & 1) * 0.5F;
      float v0 = (variant >> 1 & 1) * 0.5F;
      float u1 = u0 + 0.5F;
      float v1 = v0 + 0.5F;
      vertex(pose, vc, light, ax, ay, az, u0, v1, nx, ny, nz);
      vertex(pose, vc, light, bx, by, bz, u1, v1, nx, ny, nz);
      vertex(pose, vc, light, cx, cy, cz, u1, v0, nx, ny, nz);
      vertex(pose, vc, light, dx, dy, dz, u0, v0, nx, ny, nz);
   }

   private static void vertex(Pose pose, VertexConsumer vc, int light, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
      vc.vertex(pose.pose(), x, y, z)
         .color(tintR, tintG, tintB, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(pose.normal(), nx, ny, nz)
         .endVertex();
   }

   static {
      for (TrainCarEntity.Variant v : TrainCarEntity.Variant.values()) {
         TEXTURES[v.ordinal()] = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/" + v.id + ".png");

         String cargo = switch (v.cargo) {
            case COAL -> "cargo_coal";
            case FOOD -> "cargo_food";
            case MINERAL -> "cargo_mineral_light";
            default -> null;
         };
         CARGO[v.ordinal()] = cargo == null ? null : ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/" + cargo + ".png");
      }

      GLOW = new ResourceLocation[TrainCarEntity.Variant.values().length];

      for (TrainCarEntity.Variant v : TrainCarEntity.Variant.values()) {
         if (TrainCarEntity.lightButton(v.id) != null) {
            GLOW[v.ordinal()] = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/" + v.id + "_glow.png");
         }
      }

      tintR = 255;
      tintG = 255;
      tintB = 255;
   }
}
