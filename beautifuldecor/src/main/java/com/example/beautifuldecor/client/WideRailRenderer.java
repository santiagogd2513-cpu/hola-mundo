package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.WideRailBlock;
import com.example.beautifuldecor.block.entity.WideRailBlockEntity;
import com.example.beautifuldecor.entity.WideArc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

public class WideRailRenderer implements BlockEntityRenderer<WideRailBlockEntity> {
   private static final double STEP = 0.25;
   private static final String[] PREFIX = new String[]{"freight_rail", "passenger_rail", "metro_rail"};
   private static final double HALF = 0.7175;

   public WideRailRenderer(Context context) {
   }

   private static TextureAtlasSprite sprite(String name) {
      return (TextureAtlasSprite)Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(new ResourceLocation("beautifuldecor", "block/" + name));
   }

   public void render(WideRailBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      WideArc.Piece piece = be.piece();
      BlockState state = be.getBlockState();
      if (piece != null && state.getBlock() instanceof WideRailBlock wide) {
         String var27 = PREFIX[Math.max(0, Math.min(2, wide.family()))];
         VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
         Matrix4f m = pose.last().pose();
         TextureAtlasSprite ballast = sprite(var27 + "_ballast");
         TextureAtlasSprite tie = sprite(var27 + "_tie");
         TextureAtlasSprite steel = sprite(var27 + "_steel");
         double len = piece.length();
         int n = Math.max(1, (int)Math.ceil(len / 0.25));
         double[] a = new double[3];
         double[] b = new double[3];
         double[] t = new double[2];

         for (int pitch = 0; pitch < n; pitch++) {
            double s0 = len * pitch / n;
            double s1 = len * (pitch + 1) / n;
            ribbon(vc, m, piece, ballast, s0, s1, -1.5, 1.5, 0.0625, light, a, b, t);
            ribbon(vc, m, piece, steel, s0, s1, -0.770625, -0.664375, 0.25, light, a, b, t);
            ribbon(vc, m, piece, steel, s0, s1, 0.664375, 0.770625, 0.25, light, a, b, t);
         }

         double pitch = 0.25;

         for (double c = pitch / 2.0; c < len; c += pitch) {
            ribbon(vc, m, piece, tie, Math.max(0.0, c - 0.0625), Math.min(len, c + 0.0625), -1.3, 1.3, 0.15625, light, a, b, t);
         }
      }
   }

   private static void ribbon(
      VertexConsumer vc,
      Matrix4f m,
      WideArc.Piece piece,
      TextureAtlasSprite sp,
      double s0,
      double s1,
      double w0,
      double w1,
      double y,
      int light,
      double[] a,
      double[] b,
      double[] t
   ) {
      piece.point(s0, a);
      piece.tangent(s0, t);
      double nax = -t[1];
      double naz = t[0];
      piece.point(s1, b);
      piece.tangent(s1, t);
      double nbx = -t[1];
      double nbz = t[0];
      float u0 = sp.getU0();
      float u1 = sp.getU1();
      float v0 = sp.getV0();
      float v1 = sp.getV1();
      vertex(vc, m, a[0] + nax * w0, y, a[2] + naz * w0, u0, v0, light);
      vertex(vc, m, a[0] + nax * w1, y, a[2] + naz * w1, u1, v0, light);
      vertex(vc, m, b[0] + nbx * w1, y, b[2] + nbz * w1, u1, v1, light);
      vertex(vc, m, b[0] + nbx * w0, y, b[2] + nbz * w0, u0, v1, light);
   }

   private static void vertex(VertexConsumer vc, Matrix4f m, double x, double y, double z, float u, float v, int light) {
      vc.vertex(m, (float)x, (float)y, (float)z)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(0.0F, 1.0F, 0.0F)
         .endVertex();
   }
}
