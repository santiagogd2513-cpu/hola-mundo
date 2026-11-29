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
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getBlockEntity(camPos) instanceof SecurityCameraBlockEntity) {
               CameraFeedManager.Feed f = FEEDS.get(camPos.asLong());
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
         if (Minecraft.useShaderTransparency()) {
            return "Gráficos Fabuloso";
         } else {
            for (String id : new String[]{"oculus", "iris"}) {
               if (ModList.get().isLoaded(id)) {
                  return id;
               }
            }

            return null;
         }
      } catch (Throwable ignored) {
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
      } catch (Throwable ignored) {
      }

      return false;
   }

   public static void onRenderTick(Minecraft mc, float partialTick) {
      if (!broken) {
         try {
            tickInner(mc, partialTick);
         } catch (Throwable e) {
            fail(mc, e);
         }
      }
   }

   private static void tickInner(Minecraft mc, float partialTick) {
      ClientLevel level = mc.level;
      LocalPlayer me = mc.player;
      if (level != null && me != null) {
         long now = System.currentTimeMillis();
         long dt = lastFrameAt == 0L ? 16L : Math.min(500L, now - lastFrameAt);
         lastFrameAt = now;
         frameMs = (frameMs * 7L + dt) / 8L;
         if (!mc.isPaused() && unsupportedReason() == null) {
            Map<Long, Double> wanted = new HashMap<>();
            Map<Long, BlockPos> positions = new HashMap<>();
            Vec3 eye = me.getEyePosition();
            Vec3 look = me.getLookAngle();

            for (SecurityMonitorBlockEntity monitor : SecurityMonitorBlockEntity.CLIENT) {
               BlockPos cam = monitor.getCamera();
               if (cam != null && !monitor.isRemoved()) {
                  BlockPos mp = monitor.getBlockPos();
                  Vec3 center = Vec3.atCenterOf(mp).add(Vec3.atLowerCornerOf(monitor.facing().getCounterClockWise().getNormal()).scale(0.5));
                  Vec3 to = center.subtract(eye);
                  double dist = to.length();
                  if (!(dist > 22.0) && !(dist < 0.01)) {
                     Vec3 toN = to.scale(1.0 / dist);
                     if (!(toN.dot(look) < 0.15)) {
                        Vec3 faceDir = Vec3.atLowerCornerOf(monitor.facing().getNormal());
                        if (!(toN.dot(faceDir) > 0.05)) {
                           BlockEntity be = level.getBlockEntity(cam);
                           if (be instanceof SecurityCameraBlockEntity) {
                              wanted.merge(cam.asLong(), dist, Math::min);
                              positions.put(cam.asLong(), cam);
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

            Iterator<Long> keyIt = chosen.iterator();

            while (true) {
               CameraFeedManager.Feed f;
               while (true) {
                  if (!keyIt.hasNext()) {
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

                        BlockEntity be = level.getBlockEntity(due.camPos);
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

                  long keyx = keyIt.next();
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
      f.raw = new TextureTarget(320, 128, true, Minecraft.ON_OSX);
      f.out = new TextureTarget(320, 128, false, Minecraft.ON_OSX);
      f.shared = sharedRenderer();
      if (f.shared) {
         f.renderer = mc.levelRenderer;
      } else {
         f.renderer = new LevelRenderer(mc, mc.getEntityRenderDispatcher(), mc.getBlockEntityRenderDispatcher(), mc.renderBuffers());
         f.renderer.setLevel(level);
      }

      f.texture = new ResourceLocation("beautifuldecor", "camera_feed/" + counter++);
      mc.getTextureManager().register(f.texture, new CameraFeedManager.TargetTexture(f.out.getColorTextureId()));
      f.lastDirty = System.currentTimeMillis();
      return f;
   }

   private static void closeFeed(Minecraft mc, CameraFeedManager.Feed f) {
      try {
         if (f.renderer != null && !f.shared) {
            f.renderer.setLevel(null);
         }
      } catch (Throwable ignored) {
      }

      try {
         if (mc.level != null) {
            mc.getEntityRenderDispatcher().setLevel(mc.level);
         }
      } catch (Throwable ignored) {
      }

      try {
         if (f.texture != null) {
            mc.getTextureManager().release(f.texture);
         }
      } catch (Throwable ignored) {
      }

      try {
         if (f.raw != null) {
            f.raw.destroyBuffers();
         }

         if (f.out != null) {
            f.out.destroyBuffers();
         }
      } catch (Throwable ignored) {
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
      closeAll(Minecraft.getInstance());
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
      } catch (Throwable ignored) {
      }
   }

   private static void renderFeed(Minecraft mc, CameraFeedManager.Feed f, SecurityCameraBlockEntity cam, float partial, long now) {
      ClientLevel level = mc.level;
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
      if (me.getVehicle() instanceof CraneEntity crane) {
         if (craneFeed != null && craneFeed.level != level) {
            closeFeed(mc, craneFeed);
            craneFeed = null;
         }

         if (craneFeed == null) {
            craneFeed = createFeed(mc, -1L, BlockPos.ZERO, level);
         }

         craneFeed.lastWanted = now;
         if (now - craneFeed.lastRender >= Math.max(interval, 83L)) {
            craneFeed.lastRender = now;
            Vec3 hook = crane.hookVisual(partial);
            craneFeed.night = false;
            renderAt(mc, craneFeed, hook.add(0.0, -0.6, 0.0), crane.visual(0, partial), 90.0F, 80.0F, partial, now);
         }
      } else {
         if (craneFeed != null && now - craneFeed.lastWanted > 2000L) {
            closeFeed(mc, craneFeed);
            craneFeed = null;
         }
      }
   }

   private static void renderAt(Minecraft mc, CameraFeedManager.Feed f, Vec3 lens, float yaw, float pitch, float fov, float partial, long now) {
      ClientLevel level = mc.level;
      if (!f.shared && now - f.lastDirty > 5000L) {
         f.lastDirty = now;
         int x = (int)Math.floor(lens.x);
         int y = (int)Math.floor(lens.y);
         int z = (int)Math.floor(lens.z);
         f.renderer.setBlocksDirty(x - 64, y - 24, z - 64, x + 64, y + 24, z + 64);
      }

      if (dummy == null || dummy.level() != level) {
         dummy = new Marker(EntityType.MARKER, level);
      }

      dummy.setPos(lens.x, lens.y, lens.z);
      dummy.xo = lens.x;
      dummy.yo = lens.y;
      dummy.zo = lens.z;
      dummy.xOld = lens.x;
      dummy.yOld = lens.y;
      dummy.zOld = lens.z;
      dummy.setYRot(yaw);
      dummy.setXRot(pitch);
      dummy.yRotO = yaw;
      dummy.xRotO = pitch;
      if (camera == null) {
         camera = new Camera();
      }

      rendering = true;
      mc.getProfiler().push("beautifuldecor_camera_feed");
      RenderSystem.backupProjectionMatrix();

      try {
         camera.setup(level, dummy, false, false, 1.0F);
         Matrix4f projection = new Matrix4f().setPerspective((float)Math.toRadians(fov), 2.5F, 0.05F, mc.gameRenderer.getDepthFar());
         PoseStack view = new PoseStack();
         view.mulPose(Axis.XP.rotationDegrees(camera.getXRot()));
         view.mulPose(Axis.YP.rotationDegrees(camera.getYRot() + 180.0F));
         RenderSystem.setInverseViewRotationMatrix(new Matrix3f(view.last().normal()).invert());
         f.raw.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
         f.raw.clear(Minecraft.ON_OSX);
         f.raw.bindWrite(true);
         RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
         f.renderer.prepareCullFrustum(view, camera.getPosition(), projection);
         f.renderer.renderLevel(view, partial, Util.getNanos(), false, camera, mc.gameRenderer, mc.gameRenderer.lightTexture(), projection);
         mc.getProfiler().pop();
         mc.getProfiler().push("beautifuldecor_camera_filter");
         postProcess(f);
         f.frames++;
      } finally {
         mc.getProfiler().pop();
         rendering = false;
         restoreState(mc);
         RenderSystem.restoreProjectionMatrix();
      }
   }

   private static void postProcess(CameraFeedManager.Feed f) {
      f.out.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
      f.out.clear(Minecraft.ON_OSX);
      f.out.bindWrite(true);
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.disableBlend();
      RenderSystem.colorMask(true, true, true, false);
      Matrix4f ortho = new Matrix4f().setOrtho(0.0F, 320.0F, 128.0F, 0.0F, 1000.0F, 3000.0F);
      RenderSystem.setProjectionMatrix(ortho, VertexSorting.ORTHOGRAPHIC_Z);
      PoseStack mv = RenderSystem.getModelViewStack();
      mv.pushPose();
      mv.setIdentity();
      mv.translate(0.0F, 0.0F, -2000.0F);
      RenderSystem.applyModelViewMatrix();
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderTexture(0, f.raw.getColorTextureId());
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
      mv.popPose();
      RenderSystem.applyModelViewMatrix();
   }

   private static void drawFullQuad() {
      BufferBuilder b = Tesselator.getInstance().getBuilder();
      b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      b.vertex(0.0, 128.0, 0.0).uv(0.0F, 0.0F).endVertex();
      b.vertex(320.0, 128.0, 0.0).uv(1.0F, 0.0F).endVertex();
      b.vertex(320.0, 0.0, 0.0).uv(1.0F, 1.0F).endVertex();
      b.vertex(0.0, 0.0, 0.0).uv(0.0F, 1.0F).endVertex();
      BufferUploader.drawWithShader(b.end());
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

         while (!mv.clear()) {
            mv.popPose();
         }

         mv.setIdentity();
         RenderSystem.applyModelViewMatrix();
         FogRenderer.setupNoFog();
         mc.getMainRenderTarget().bindWrite(true);
      } catch (Throwable ignored) {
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
         this.id = glId;
      }

      public void load(ResourceManager manager) {
      }

      public void releaseId() {
      }

      public void close() {
      }
   }

   public record View(CameraFeedManager.Status status, ResourceLocation texture, boolean night, String detail) {
   }
}
