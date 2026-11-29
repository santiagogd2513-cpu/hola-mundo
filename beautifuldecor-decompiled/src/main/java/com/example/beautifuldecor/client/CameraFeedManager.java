package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.entity.SecurityCameraBlockEntity;
import com.example.beautifuldecor.block.entity.SecurityMonitorBlockEntity;
import com.example.beautifuldecor.entity.CraneEntity;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class CameraFeedManager {
   public static final int W = 320;
   public static final int H = 128;
   public static final int MAX_LIVE = 24;
   private static final int MAX_FEEDS = 25;
   private static final int MAX_PER_FRAME = 4;
   private static final long FRAME_BUDGET_NS = 9000000L;
   private static final long GRACE_MS = 15000L;
   private static final long DIRTY_MS = 5000L;
   private static final int WARMUP_FRAMES = 12;
   private static final double MAX_DISTANCE = 22.0;
   private static final float FOV = 58.0F;
   private static final int NIGHT_GAIN_PASSES = 4;
   private static final Map<Long, CameraFeedManager.Feed> FEEDS = new HashMap<>();
   private static boolean broken;
   private static String brokenReason = "";
   private static boolean rendering;
   private static Marker dummy;
   private static Camera camera;
   private static long lastFrameAt;
   private static long frameMs = 16L;
   private static int counter;
   private static CameraFeedManager.Feed craneFeed;

   private CameraFeedManager() {
   }

   public static boolean isRendering() {
      return rendering;
   }

   public static boolean isBroken() {
      return broken;
   }

   public static CameraFeedManager.View view(BlockPos camPos) {
      if (broken) {
         return new CameraFeedManager.View(CameraFeedManager.Status.UNAVAILABLE, null, false, brokenReason);
      } else {
         String unsupported = unsupportedReason();
         if (unsupported != null) {
            return new CameraFeedManager.View(CameraFeedManager.Status.UNAVAILABLE, null, false, unsupported);
         } else {
            Minecraft mc = Minecraft.m_91087_();
            if (mc.f_91073_ != null && mc.f_91073_.m_7702_(camPos) instanceof SecurityCameraBlockEntity) {
               CameraFeedManager.Feed f = FEEDS.get(camPos.m_121878_());
               if (f == null) {
                  return new CameraFeedManager.View(CameraFeedManager.Status.STANDBY, null, false, "");
               } else {
                  return f.frames < 12
                     ? new CameraFeedManager.View(CameraFeedManager.Status.CONNECTING, null, false, "")
                     : new CameraFeedManager.View(CameraFeedManager.Status.LIVE, f.texture, f.night, "");
               }
            } else {
               return new CameraFeedManager.View(CameraFeedManager.Status.NO_SIGNAL, null, false, "");
            }
         }
      }
   }

   private static String unsupportedReason() {
      try {
         if (Minecraft.m_91085_()) {
            return "Gráficos Fabuloso";
         } else {
            for (String id : new String[]{"oculus", "iris"}) {
               if (ModList.get().isLoaded(id)) {
                  return id;
               }
            }

            return null;
         }
      } catch (Throwable var4) {
         return "";
      }
   }

   private static boolean sharedRenderer() {
      try {
         for (String id : new String[]{"embeddium", "rubidium", "sodium"}) {
            if (ModList.get().isLoaded(id)) {
               return true;
            }
         }
      } catch (Throwable var4) {
      }

      return false;
   }

   public static void onRenderTick(Minecraft mc, float partialTick) {
      if (!broken) {
         try {
            tickInner(mc, partialTick);
         } catch (Throwable var3) {
            fail(mc, var3);
         }
      }
   }

   private static void tickInner(Minecraft mc, float partialTick) {
      ClientLevel level = mc.f_91073_;
      LocalPlayer me = mc.f_91074_;
      if (level != null && me != null) {
         long now = System.currentTimeMillis();
         long dt = lastFrameAt == 0L ? 16L : Math.min(500L, now - lastFrameAt);
         lastFrameAt = now;
         frameMs = (frameMs * 7L + dt) / 8L;
         if (!mc.m_91104_() && unsupportedReason() == null) {
            Map<Long, Double> wanted = new HashMap<>();
            Map<Long, BlockPos> positions = new HashMap<>();
            Vec3 eye = me.m_146892_();
            Vec3 look = me.m_20154_();

            for (SecurityMonitorBlockEntity monitor : SecurityMonitorBlockEntity.CLIENT) {
               BlockPos cam = monitor.getCamera();
               if (cam != null && !monitor.m_58901_()) {
                  BlockPos mp = monitor.m_58899_();
                  Vec3 center = Vec3.m_82512_(mp).m_82549_(Vec3.m_82528_(monitor.facing().m_122428_().m_122436_()).m_82490_(0.5));
                  Vec3 to = center.m_82546_(eye);
                  double dist = to.m_82553_();
                  if (!(dist > 22.0) && !(dist < 0.01)) {
                     Vec3 toN = to.m_82490_(1.0 / dist);
                     if (!(toN.m_82526_(look) < 0.15)) {
                        Vec3 faceDir = Vec3.m_82528_(monitor.facing().m_122436_());
                        if (!(toN.m_82526_(faceDir) > 0.05)) {
                           BlockEntity be = level.m_7702_(cam);
                           if (be instanceof SecurityCameraBlockEntity) {
                              wanted.merge(cam.m_121878_(), dist, Math::min);
                              positions.put(cam.m_121878_(), cam);
                           }
                        }
                     }
                  }
               }
            }

            List<Long> chosen = new ArrayList<>(wanted.keySet());
            chosen.sort((a, b) -> Double.compare(wanted.get(a), wanted.get(b)));
            if (chosen.size() > 24) {
               chosen = new ArrayList<>(chosen.subList(0, 24));
            }

            Iterator<CameraFeedManager.Feed> it = FEEDS.values().iterator();

            while (it.hasNext()) {
               CameraFeedManager.Feed f = it.next();
               if (f.level != level || now - f.lastWanted > 15000L) {
                  closeFeed(mc, f);
                  it.remove();
               }
            }

            it = chosen.iterator();

            while (true) {
               CameraFeedManager.Feed f;
               while (true) {
                  if (!it.hasNext()) {
                     long interval = frameMs < 30L ? 62L : (frameMs < 50L ? 125L : 250L);
                     long started = System.nanoTime();

                     for (int n = 0; n < 4; n++) {
                        CameraFeedManager.Feed due = null;

                        for (long key : chosen) {
                           CameraFeedManager.Feed fx = FEEDS.get(key);
                           if (fx != null && now - fx.lastRender >= interval && (due == null || fx.lastRender < due.lastRender)) {
                              due = fx;
                           }
                        }

                        if (due == null) {
                           break;
                        }

                        BlockEntity be = level.m_7702_(due.camPos);
                        due.lastRender = now;
                        if (be instanceof SecurityCameraBlockEntity cam) {
                           renderFeed(mc, due, cam, partialTick, now);
                        }

                        if (System.nanoTime() - started > 9000000L) {
                           break;
                        }
                     }

                     tickCrane(mc, level, me, partialTick, now, interval);
                     return;
                  }

                  long keyx = (Long)it.next();
                  f = FEEDS.get(keyx);
                  if (f != null) {
                     break;
                  }

                  while (FEEDS.size() >= 25) {
                     CameraFeedManager.Feed oldest = null;

                     for (CameraFeedManager.Feed c : FEEDS.values()) {
                        if (!chosen.contains(c.key) && (oldest == null || c.lastWanted < oldest.lastWanted)) {
                           oldest = c;
                        }
                     }

                     if (oldest == null) {
                        break;
                     }

                     closeFeed(mc, oldest);
                     FEEDS.remove(oldest.key);
                  }

                  if (FEEDS.size() < 25) {
                     f = createFeed(mc, keyx, positions.get(keyx), level);
                     FEEDS.put(keyx, f);
                     break;
                  }
               }

               f.lastWanted = now;
            }
         }
      } else {
         closeAll(mc);
      }
   }

   private static CameraFeedManager.Feed createFeed(Minecraft mc, long key, BlockPos camPos, ClientLevel level) {
      CameraFeedManager.Feed f = new CameraFeedManager.Feed(key, camPos, level);
      f.raw = new TextureTarget(320, 128, true, Minecraft.f_91002_);
      f.out = new TextureTarget(320, 128, false, Minecraft.f_91002_);
      f.shared = sharedRenderer();
      if (f.shared) {
         f.renderer = mc.f_91060_;
      } else {
         f.renderer = new LevelRenderer(mc, mc.m_91290_(), mc.m_167982_(), mc.m_91269_());
         f.renderer.m_109701_(level);
      }

      f.texture = new ResourceLocation("beautifuldecor", "camera_feed/" + counter++);
      mc.m_91097_().m_118495_(f.texture, new CameraFeedManager.TargetTexture(f.out.m_83975_()));
      f.lastDirty = System.currentTimeMillis();
      return f;
   }

   private static void closeFeed(Minecraft mc, CameraFeedManager.Feed f) {
      try {
         if (f.renderer != null && !f.shared) {
            f.renderer.m_109701_(null);
         }
      } catch (Throwable var6) {
      }

      try {
         if (mc.f_91073_ != null) {
            mc.m_91290_().m_114406_(mc.f_91073_);
         }
      } catch (Throwable var5) {
      }

      try {
         if (f.texture != null) {
            mc.m_91097_().m_118513_(f.texture);
         }
      } catch (Throwable var4) {
      }

      try {
         if (f.raw != null) {
            f.raw.m_83930_();
         }

         if (f.out != null) {
            f.out.m_83930_();
         }
      } catch (Throwable var3) {
      }

      f.renderer = null;
      f.raw = null;
      f.out = null;
   }

   public static void closeAll(Minecraft mc) {
      if (!FEEDS.isEmpty() || craneFeed != null) {
         for (CameraFeedManager.Feed f : FEEDS.values()) {
            closeFeed(mc, f);
         }

         FEEDS.clear();
         if (craneFeed != null) {
            closeFeed(mc, craneFeed);
            craneFeed = null;
         }
      }
   }

   public static void reset() {
      closeAll(Minecraft.m_91087_());
      dummy = null;
      camera = null;
      lastFrameAt = 0L;
   }

   private static void fail(Minecraft mc, Throwable t) {
      broken = true;
      brokenReason = t.getClass().getSimpleName();
      System.err.println("[BeautifulDecor] Las cámaras de seguridad se apagaron por un error de dibujo: " + t);
      t.printStackTrace();
      rendering = false;
      restoreState(mc);

      try {
         closeAll(mc);
      } catch (Throwable var3) {
      }
   }

   private static void renderFeed(Minecraft mc, CameraFeedManager.Feed f, SecurityCameraBlockEntity cam, float partial, long now) {
      ClientLevel level = mc.f_91073_;
      float yaw = cam.currentYaw(level, partial);
      float pitch = cam.pitch();
      Vec3 lens = cam.lensPosition(yaw);
      cam.updateNight(level);
      f.night = cam.isNightVision();
      renderAt(mc, f, lens, yaw, pitch, 58.0F, partial, now);
   }

   public static ResourceLocation craneTexture() {
      CameraFeedManager.Feed f = craneFeed;
      return f != null && f.frames >= 12 && !broken ? f.texture : null;
   }

   private static void tickCrane(Minecraft mc, ClientLevel level, LocalPlayer me, float partial, long now, long interval) {
      if (me.m_20202_() instanceof CraneEntity crane) {
         if (craneFeed != null && craneFeed.level != level) {
            closeFeed(mc, craneFeed);
            craneFeed = null;
         }

         if (craneFeed == null) {
            craneFeed = createFeed(mc, -1L, BlockPos.f_121853_, level);
         }

         craneFeed.lastWanted = now;
         if (now - craneFeed.lastRender >= Math.max(interval, 83L)) {
            craneFeed.lastRender = now;
            Vec3 hook = crane.hookVisual(partial);
            craneFeed.night = false;
            renderAt(mc, craneFeed, hook.m_82520_(0.0, -0.6, 0.0), crane.visual(0, partial), 90.0F, 80.0F, partial, now);
         }
      } else {
         if (craneFeed != null && now - craneFeed.lastWanted > 2000L) {
            closeFeed(mc, craneFeed);
            craneFeed = null;
         }
      }
   }

   private static void renderAt(Minecraft mc, CameraFeedManager.Feed f, Vec3 lens, float yaw, float pitch, float fov, float partial, long now) {
      ClientLevel level = mc.f_91073_;
      if (!f.shared && now - f.lastDirty > 5000L) {
         f.lastDirty = now;
         int x = (int)Math.floor(lens.f_82479_);
         int y = (int)Math.floor(lens.f_82480_);
         int z = (int)Math.floor(lens.f_82481_);
         f.renderer.m_109494_(x - 64, y - 24, z - 64, x + 64, y + 24, z + 64);
      }

      if (dummy == null || dummy.m_9236_() != level) {
         dummy = new Marker(EntityType.f_147036_, level);
      }

      dummy.m_6034_(lens.f_82479_, lens.f_82480_, lens.f_82481_);
      dummy.f_19854_ = lens.f_82479_;
      dummy.f_19855_ = lens.f_82480_;
      dummy.f_19856_ = lens.f_82481_;
      dummy.f_19790_ = lens.f_82479_;
      dummy.f_19791_ = lens.f_82480_;
      dummy.f_19792_ = lens.f_82481_;
      dummy.m_146922_(yaw);
      dummy.m_146926_(pitch);
      dummy.f_19859_ = yaw;
      dummy.f_19860_ = pitch;
      if (camera == null) {
         camera = new Camera();
      }

      rendering = true;
      mc.m_91307_().m_6180_("beautifuldecor_camera_feed");
      RenderSystem.backupProjectionMatrix();

      try {
         camera.m_90575_(level, dummy, false, false, 1.0F);
         Matrix4f projection = new Matrix4f().setPerspective((float)Math.toRadians(fov), 2.5F, 0.05F, mc.f_91063_.m_172790_());
         PoseStack view = new PoseStack();
         view.m_252781_(Axis.f_252529_.m_252977_(camera.m_90589_()));
         view.m_252781_(Axis.f_252436_.m_252977_(camera.m_90590_() + 180.0F));
         RenderSystem.setInverseViewRotationMatrix(new Matrix3f(view.m_85850_().m_252943_()).invert());
         f.raw.m_83931_(0.0F, 0.0F, 0.0F, 1.0F);
         f.raw.m_83954_(Minecraft.f_91002_);
         f.raw.m_83947_(true);
         RenderSystem.setProjectionMatrix(projection, VertexSorting.f_276450_);
         f.renderer.m_253210_(view, camera.m_90583_(), projection);
         f.renderer.m_109599_(view, partial, Util.m_137569_(), false, camera, mc.f_91063_, mc.f_91063_.m_109154_(), projection);
         mc.m_91307_().m_7238_();
         mc.m_91307_().m_6180_("beautifuldecor_camera_filter");
         postProcess(f);
         f.frames++;
      } finally {
         mc.m_91307_().m_7238_();
         rendering = false;
         restoreState(mc);
         RenderSystem.restoreProjectionMatrix();
      }
   }

   private static void postProcess(CameraFeedManager.Feed f) {
      f.out.m_83931_(0.0F, 0.0F, 0.0F, 1.0F);
      f.out.m_83954_(Minecraft.f_91002_);
      f.out.m_83947_(true);
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.disableBlend();
      RenderSystem.colorMask(true, true, true, false);
      Matrix4f ortho = new Matrix4f().setOrtho(0.0F, 320.0F, 128.0F, 0.0F, 1000.0F, 3000.0F);
      RenderSystem.setProjectionMatrix(ortho, VertexSorting.f_276633_);
      PoseStack mv = RenderSystem.getModelViewStack();
      mv.m_85836_();
      mv.m_166856_();
      mv.m_252880_(0.0F, 0.0F, -2000.0F);
      RenderSystem.applyModelViewMatrix();
      RenderSystem.setShader(GameRenderer::m_172817_);
      RenderSystem.setShaderTexture(0, f.raw.m_83975_());
      if (f.night) {
         RenderSystem.setShaderColor(0.3F, 1.0F, 0.35F, 1.0F);
      } else {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }

      drawFullQuad();
      if (f.night) {
         RenderSystem.enableBlend();
         RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE);

         for (int i = 0; i < 4; i++) {
            drawFullQuad();
         }

         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
      }

      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      mv.m_85849_();
      RenderSystem.applyModelViewMatrix();
   }

   private static void drawFullQuad() {
      BufferBuilder b = Tesselator.m_85913_().m_85915_();
      b.m_166779_(Mode.QUADS, DefaultVertexFormat.f_85817_);
      b.m_5483_(0.0, 128.0, 0.0).m_7421_(0.0F, 0.0F).m_5752_();
      b.m_5483_(320.0, 128.0, 0.0).m_7421_(1.0F, 0.0F).m_5752_();
      b.m_5483_(320.0, 0.0, 0.0).m_7421_(1.0F, 1.0F).m_5752_();
      b.m_5483_(0.0, 0.0, 0.0).m_7421_(0.0F, 1.0F).m_5752_();
      BufferUploader.m_231202_(b.m_231175_());
   }

   private static void restoreState(Minecraft mc) {
      try {
         RenderSystem.colorMask(true, true, true, true);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
         RenderSystem.enableCull();
         RenderSystem.disableBlend();
         RenderSystem.defaultBlendFunc();
         PoseStack mv = RenderSystem.getModelViewStack();

         while (!mv.m_85851_()) {
            mv.m_85849_();
         }

         mv.m_166856_();
         RenderSystem.applyModelViewMatrix();
         FogRenderer.m_109017_();
         mc.m_91385_().m_83947_(true);
      } catch (Throwable var2) {
      }
   }

   private static final class Feed {
      final long key;
      final BlockPos camPos;
      final ClientLevel level;
      LevelRenderer renderer;
      boolean shared;
      TextureTarget raw;
      TextureTarget out;
      ResourceLocation texture;
      int frames;
      long lastRender;
      long lastWanted;
      long lastDirty;
      boolean night;

      Feed(long key, BlockPos camPos, ClientLevel level) {
         this.key = key;
         this.camPos = camPos;
         this.level = level;
      }
   }

   public static enum Status {
      LIVE,
      CONNECTING,
      NO_SIGNAL,
      STANDBY,
      UNAVAILABLE;
   }

   private static final class TargetTexture extends AbstractTexture {
      TargetTexture(int glId) {
         this.f_117950_ = glId;
      }

      public void m_6704_(ResourceManager manager) {
      }

      public void m_117964_() {
      }

      public void close() {
      }
   }

   public record View(CameraFeedManager.Status status, ResourceLocation texture, boolean night, String detail) {
   }
}
