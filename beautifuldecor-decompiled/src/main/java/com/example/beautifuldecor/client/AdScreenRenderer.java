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
      } catch (Throwable var8) {
      }
   }

   private static void draw(AdScreenBlockEntity screen, PoseStack pose, MultiBufferSource buffer) {
      if (screen.isOn()) {
         BlockState state = screen.m_58900_();
         if (state.m_60734_() instanceof AdScreenBlock block) {
            int var25 = block.width();
            int h = block.height();
            boolean ceiling = state.m_61138_(AdTvBlock.CEILING) && (Boolean)state.m_61143_(AdTvBlock.CEILING);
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

            float yaw = (180.0F + ((Direction)state.m_61143_(AdScreenBlock.FACING)).m_122435_()) % 360.0F;
            float xLeft = 15.4F;
            float xRight = 16.0F - 16.0F * var25 + 0.6F;
            float yBottom = bezelBottom + 0.6F;
            float yTop = bezelTop - 0.6F;
            pose.m_85836_();

            try {
               pose.m_85837_(0.5, 0.0, 0.5);
               pose.m_252781_(Axis.f_252436_.m_252977_(-yaw));
               pose.m_85837_(-0.5, 0.0, -0.5);
               Matrix4f m = pose.m_85850_().m_252922_();
               quad(buffer.m_6299_(RenderType.m_110497_(BLACK)), m, 16.0F, 16.0F - 16.0F * var25, bezelTop, bezelBottom, frontZ - 0.08F, 0, 0, 0);
               if (session != null && session.news) {
                  if (session.lottery) {
                     LotteryScreenRenderer.draw(buffer, m, xLeft, xRight, yTop, yBottom, frontZ, 0.08F, System.currentTimeMillis() - session.newsStartMs);
                  } else {
                     NewsScreenRenderer.draw(buffer, m, xLeft, xRight, yTop, yBottom, frontZ, 0.08F, System.currentTimeMillis() - session.newsStartMs);
                  }
               } else if (var25 == h) {
                  quad(buffer.m_6299_(RenderType.m_110497_(tex)), m, xLeft, xRight, yTop, yBottom, frontZ - 0.16F, 255, 255, 255);
               } else {
                  quad(buffer.m_6299_(RenderType.m_110497_(tex)), m, xLeft, xRight, yTop, yBottom, frontZ - 0.16F, 70, 70, 70);
                  float side = yTop - yBottom;
                  float c = (xLeft + xRight) / 2.0F;
                  quad(buffer.m_6299_(RenderType.m_110497_(tex)), m, c + side / 2.0F, c - side / 2.0F, yTop, yBottom, frontZ - 0.24F, 255, 255, 255);
               }
            } finally {
               pose.m_85849_();
            }
         }
      }
   }

   private static void quad(VertexConsumer vc, Matrix4f m, float xLeft, float xRight, float yTop, float yBottom, float z, int r, int g, int b) {
      float zz = z / 16.0F;
      vc.m_252986_(m, xLeft / 16.0F, yTop / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(0.0F, 0.0F).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xLeft / 16.0F, yBottom / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(0.0F, 1.0F).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xRight / 16.0F, yBottom / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(1.0F, 1.0F).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xRight / 16.0F, yTop / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(1.0F, 0.0F).m_85969_(15728880).m_5752_();
   }

   public boolean shouldRenderOffScreen(AdScreenBlockEntity screen) {
      return true;
   }

   public int m_142163_() {
      return 256;
   }
}
