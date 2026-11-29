package com.example.beautifuldecor.client;

import com.example.beautifuldecor.ad.AdBrands;
import com.example.beautifuldecor.block.AdScreenBlock;
import com.example.beautifuldecor.block.AdTvBlock;
import com.example.beautifuldecor.block.entity.AdScreenBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

public class AdScreenRenderer implements BlockEntityRenderer<AdScreenBlockEntity> {
   private static final ResourceLocation BLACK = new ResourceLocation("minecraft", "textures/block/black_concrete.png");
   private static final int FULL_BRIGHT = 15728880;
   private static final float LAYER = 0.08F;
   private static final float FRONT_Z = 13.0F;
   private static final float MARGIN = 0.6F;
   private static final Map<String, ResourceLocation> POSTERS = new HashMap<>();

   public AdScreenRenderer(Context context) {
   }

   private static ResourceLocation poster(int index) {
      return POSTERS.computeIfAbsent(AdBrands.brand(index), b -> new ResourceLocation("beautifuldecor", AdBrands.posterPath(b)));
   }

   public void render(AdScreenBlockEntity screen, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
      try {
         draw(screen, pose, buffer);
      } catch (Throwable ignored) {
      }
   }

   private static void draw(AdScreenBlockEntity screen, PoseStack pose, MultiBufferSource buffer) {
      if (screen.isOn()) {
         BlockState state = screen.getBlockState();
         if (state.getBlock() instanceof AdScreenBlock block) {
            int var25 = block.width();
            int h = block.height();
            boolean ceiling = state.hasProperty(AdTvBlock.CEILING) && (Boolean)state.getValue(AdTvBlock.CEILING);
            float frontZ = ceiling ? 6.5F : 13.0F;
            float bezelTop = ceiling ? 14.0F : 16.0F * h;
            float bezelBottom = ceiling ? 2.0F : 0.0F;
            AdPlayback.Session session = AdPlayback.sessionOf(screen);
            boolean video = session != null && session.video.hasFrame();
            ResourceLocation tex;
            if (video) {
               tex = session.video.textureId();
            } else {
               int start = session != null ? session.index : AdPlayback.startIndexOf(screen);
               int index = session != null ? session.index : AdBrands.posterIndex(start, System.currentTimeMillis());
               tex = poster(index);
            }

            float yaw = (180.0F + ((Direction)state.getValue(AdScreenBlock.FACING)).toYRot()) % 360.0F;
            float xLeft = 15.4F;
            float xRight = 16.0F - 16.0F * var25 + 0.6F;
            float yBottom = bezelBottom + 0.6F;
            float yTop = bezelTop - 0.6F;
            pose.pushPose();

            try {
               pose.translate(0.5, 0.0, 0.5);
               pose.mulPose(Axis.YP.rotationDegrees(-yaw));
               pose.translate(-0.5, 0.0, -0.5);
               Matrix4f m = pose.last().pose();
               quad(buffer.getBuffer(RenderType.text(BLACK)), m, 16.0F, 16.0F - 16.0F * var25, bezelTop, bezelBottom, frontZ - 0.08F, 0, 0, 0);
               if (session != null && session.news) {
                  if (session.lottery) {
                     LotteryScreenRenderer.draw(buffer, m, xLeft, xRight, yTop, yBottom, frontZ, 0.08F, System.currentTimeMillis() - session.newsStartMs);
                  } else {
                     NewsScreenRenderer.draw(buffer, m, xLeft, xRight, yTop, yBottom, frontZ, 0.08F, System.currentTimeMillis() - session.newsStartMs);
                  }
               } else if (var25 == h) {
                  quad(buffer.getBuffer(RenderType.text(tex)), m, xLeft, xRight, yTop, yBottom, frontZ - 0.16F, 255, 255, 255);
               } else {
                  quad(buffer.getBuffer(RenderType.text(tex)), m, xLeft, xRight, yTop, yBottom, frontZ - 0.16F, 70, 70, 70);
                  float side = yTop - yBottom;
                  float c = (xLeft + xRight) / 2.0F;
                  quad(buffer.getBuffer(RenderType.text(tex)), m, c + side / 2.0F, c - side / 2.0F, yTop, yBottom, frontZ - 0.24F, 255, 255, 255);
               }
            } finally {
               pose.popPose();
            }
         }
      }
   }

   private static void quad(VertexConsumer vc, Matrix4f m, float xLeft, float xRight, float yTop, float yBottom, float z, int r, int g, int b) {
      float zz = z / 16.0F;
      vc.vertex(m, xLeft / 16.0F, yTop / 16.0F, zz).color(r, g, b, 255).uv(0.0F, 0.0F).uv2(15728880).endVertex();
      vc.vertex(m, xLeft / 16.0F, yBottom / 16.0F, zz).color(r, g, b, 255).uv(0.0F, 1.0F).uv2(15728880).endVertex();
      vc.vertex(m, xRight / 16.0F, yBottom / 16.0F, zz).color(r, g, b, 255).uv(1.0F, 1.0F).uv2(15728880).endVertex();
      vc.vertex(m, xRight / 16.0F, yTop / 16.0F, zz).color(r, g, b, 255).uv(1.0F, 0.0F).uv2(15728880).endVertex();
   }

   public boolean shouldRenderOffScreen(AdScreenBlockEntity screen) {
      return true;
   }

   public int getViewDistance() {
      return 256;
   }
}
