package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.TelevisionBlock;
import com.example.beautifuldecor.block.entity.TelevisionBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

public class TelevisionRenderer implements BlockEntityRenderer<TelevisionBlockEntity> {
   private static final ResourceLocation BLACK = new ResourceLocation("minecraft", "textures/block/black_concrete.png");
   private static final int FULL_BRIGHT = 15728880;
   private static final float LAYER = 0.08F;

   public TelevisionRenderer(Context context) {
   }

   private static TelevisionRenderer.Screen screenOf(BlockState state) {
      ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.m_60734_());
      if (key == null) {
         return null;
      } else {
         String var2 = key.m_135815_();

         return switch (var2) {
            case "television" -> new TelevisionRenderer.Screen(0.0F, 16.0F, 3.5F, 13.5F, 6.9F);
            case "tv_modern" -> new TelevisionRenderer.Screen(0.3F, 15.7F, 4.8F, 13.2F, 7.0F);
            case "tv_crt" -> new TelevisionRenderer.Screen(2.6F, 10.8F, 3.2F, 11.8F, 2.3F);
            case "tv_retro" -> new TelevisionRenderer.Screen(2.8F, 10.0F, 5.2F, 12.2F, 2.4F);
            case "tv_big" -> new TelevisionRenderer.Screen(-31.0F, 15.0F, 5.0F, 31.0F, 7.0F);
            case "tv_cinema" -> new TelevisionRenderer.Screen(-47.0F, 15.0F, 5.0F, 31.0F, 7.0F);
            default -> null;
         };
      }
   }

   public void render(TelevisionBlockEntity tv, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
      try {
         draw(tv, pose, buffer);
      } catch (Throwable var8) {
         TvPlayback.fail(tv, var8);
      }
   }

   private static void draw(TelevisionBlockEntity tv, PoseStack pose, MultiBufferSource buffer) {
      TvPlayback.Session session = TvPlayback.sessionOf(tv);
      if (session != null && !session.crashed) {
         BlockState state = tv.m_58900_();
         if (state.m_60734_() instanceof TelevisionBlock) {
            TelevisionRenderer.Screen screen = screenOf(state);
            if (screen != null) {
               HsVideoPlayer video = session.video;
               String message = session.error;
               boolean showFrame = false;
               boolean loading = false;
               float progress = -1.0F;
               if (video != null) {
                  video.update();
                  int st = video.state();
                  if (st == 4) {
                     message = video.message();
                  } else if (video.hasFrame()) {
                     showFrame = true;
                  } else if (st != 0) {
                     loading = true;
                     progress = st == 1 ? video.loadProgress() : -1.0F;
                  }
               }

               if (showFrame || loading || message != null && !message.isEmpty()) {
                  float yaw = (180.0F + ((Direction)state.m_61143_(TelevisionBlock.FACING)).m_122435_()) % 360.0F;
                  pose.m_85836_();

                  try {
                     drawScreen(pose, buffer, screen, video, showFrame, loading, progress, message, yaw);
                  } finally {
                     pose.m_85849_();
                  }
               }
            }
         }
      }
   }

   private static void drawScreen(
      PoseStack pose,
      MultiBufferSource buffer,
      TelevisionRenderer.Screen screen,
      HsVideoPlayer video,
      boolean showFrame,
      boolean loading,
      float progress,
      String message,
      float yaw
   ) {
      pose.m_85837_(0.5, 0.0, 0.5);
      pose.m_252781_(Axis.f_252436_.m_252977_(-yaw));
      pose.m_85837_(-0.5, 0.0, -0.5);
      Matrix4f m = pose.m_85850_().m_252922_();
      quad(
         buffer.m_6299_(RenderType.m_110497_(BLACK)),
         m,
         screen.x1(),
         screen.x0(),
         screen.y1(),
         screen.y0(),
         screen.z() - 0.08F,
         0,
         0,
         0,
         0.0F,
         0.0F,
         1.0F,
         1.0F
      );
      if (showFrame) {
         float sw = screen.x1() - screen.x0();
         float sh = screen.y1() - screen.y0();
         float aspect = (float)video.videoWidth() / Math.max(1, video.videoHeight());
         float w = sw;
         float h = sh;
         if (sw / sh > aspect) {
            w = sh * aspect;
         } else {
            h = sw / aspect;
         }

         float cx = (screen.x0() + screen.x1()) / 2.0F;
         float cy = (screen.y0() + screen.y1()) / 2.0F;
         quad(
            buffer.m_6299_(RenderType.m_110497_(video.textureId())),
            m,
            cx + w / 2.0F,
            cx - w / 2.0F,
            cy + h / 2.0F,
            cy - h / 2.0F,
            screen.z() - 0.16F,
            255,
            255,
            255,
            0.0F,
            0.0F,
            1.0F,
            1.0F
         );
      } else {
         int color = -1;
         String text;
         if (loading) {
            text = Component.m_237115_(video.state() == 1 ? "gui.beautifuldecor.tv.loading" : "gui.beautifuldecor.tv.opening").getString();
            if (progress >= 0.0F && video.state() == 1) {
               text = text + " " + Math.round(progress * 100.0F) + "%";
            }
         } else {
            text = message;
            color = -36752;
         }

         drawText(pose, buffer, screen, text, color);
      }
   }

   private static void quad(
      VertexConsumer vc, Matrix4f m, float xLeft, float xRight, float yTop, float yBottom, float z, int r, int g, int b, float u0, float v0, float u1, float v1
   ) {
      float zz = z / 16.0F;
      vc.m_252986_(m, xLeft / 16.0F, yTop / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(u0, v0).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xLeft / 16.0F, yBottom / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(u0, v1).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xRight / 16.0F, yBottom / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(u1, v1).m_85969_(15728880).m_5752_();
      vc.m_252986_(m, xRight / 16.0F, yTop / 16.0F, zz).m_6122_(r, g, b, 255).m_7421_(u1, v0).m_85969_(15728880).m_5752_();
   }

   private static void drawText(PoseStack pose, MultiBufferSource buffer, TelevisionRenderer.Screen screen, String text, int color) {
      Font font = Minecraft.m_91087_().f_91062_;
      float sw = screen.x1() - screen.x0();
      float sh = screen.y1() - screen.y0();
      float scale = sh / 48.0F;
      int maxUnits = Math.max(20, Math.round(sw * 0.92F / scale));
      int maxLines = Math.max(1, (int)(sh * 0.9F / (9.0F * scale)));
      List<String> lines = wrap(font, text, maxUnits, maxLines);
      pose.m_85836_();

      try {
         pose.m_85837_((screen.x0() + screen.x1()) / 32.0, (screen.y0() + screen.y1()) / 32.0, (screen.z() - 0.24F) / 16.0);
         pose.m_252781_(Axis.f_252436_.m_252977_(180.0F));
         float s = scale / 16.0F;
         pose.m_85841_(s, -s, s);
         Matrix4f m = pose.m_85850_().m_252922_();
         float y = -lines.size() * 9.0F / 2.0F;

         for (String line : lines) {
            font.m_271703_(line, -font.m_92895_(line) / 2.0F, y, color, false, m, buffer, DisplayMode.NORMAL, 0, 15728880);
            y += 9.0F;
         }
      } finally {
         pose.m_85849_();
      }
   }

   private static List<String> wrap(Font font, String text, int maxUnits, int maxLines) {
      List<String> lines = new ArrayList<>();
      StringBuilder line = new StringBuilder();

      for (String word : text.trim().split("\\s+")) {
         String w = word;

         while (font.m_92895_(w) > maxUnits && w.length() > 1) {
            int cut = w.length() - 1;

            while (cut > 1 && font.m_92895_(w.substring(0, cut)) > maxUnits) {
               cut--;
            }

            if (line.length() > 0) {
               lines.add(line.toString());
               line.setLength(0);
            }

            lines.add(w.substring(0, cut));
            w = w.substring(cut);
         }

         String joined = line.length() == 0 ? w : line + " " + w;
         if (font.m_92895_(joined) <= maxUnits) {
            line.setLength(0);
            line.append(joined);
         } else {
            if (line.length() > 0) {
               lines.add(line.toString());
            }

            line.setLength(0);
            line.append(w);
         }
      }

      if (line.length() > 0) {
         lines.add(line.toString());
      }

      if (lines.size() > maxLines) {
         lines = new ArrayList<>(lines.subList(0, maxLines));
         String last = lines.get(maxLines - 1);

         while (last.length() > 1 && font.m_92895_(last + "…") > maxUnits) {
            last = last.substring(0, last.length() - 1);
         }

         lines.set(maxLines - 1, last + "…");
      }

      return lines;
   }

   private record Screen(float x0, float x1, float y0, float y1, float z) {
   }
}
