package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.VehicleEntity;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class HeadlightBeams {
   private static final double MAX_DIST = 96.0;
   private static final float LENGTH = 13.0F;
   private static final float R_START = 0.16F;
   private static final float R_END = 2.6F;
   private static final float FLATTEN = 0.55F;
   private static final float TILT = 0.06981317F;
   private static final int SEGMENTS = 12;
   private static final int RINGS = 5;

   private HeadlightBeams() {
   }

   @SubscribeEvent
   public static void onRender(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91073_ != null) {
            float pt = event.getPartialTick();
            float strength = beamStrength(mc, pt);
            if (!(strength <= 0.01F)) {
               Vec3 cam = event.getCamera().m_90583_();
               BufferSource buffers = mc.m_91269_().m_110104_();
               VertexConsumer vc = null;
               PoseStack pose = event.getPoseStack();

               for (Entity e : mc.f_91073_.m_104735_()) {
                  if (e instanceof VehicleEntity v && v.isLightOn() && !(e.m_20238_(cam) > 9216.0)) {
                     if (vc == null) {
                        vc = buffers.m_6299_(HeadlightBeams.Types.BEAM);
                     }

                     Vec3 pos = e.m_20318_(pt);
                     float yaw = e.m_5675_(pt) * 0.017453292F;
                     double fx = -Mth.m_14031_(yaw);
                     double fz = Mth.m_14089_(yaw);
                     double rx = Mth.m_14089_(yaw);
                     double rz = Mth.m_14031_(yaw);

                     for (double[] o : v.headlightOffsets()) {
                        double bx = pos.f_82479_ + rx * o[0] + fx * o[2] - cam.f_82479_;
                        double by = pos.f_82480_ + o[1] - cam.f_82480_;
                        double bz = pos.f_82481_ + rz * o[0] + fz * o[2] - cam.f_82481_;
                        drawCone(pose.m_85850_().m_252922_(), vc, (float)bx, (float)by, (float)bz, (float)fx, (float)fz, (float)rx, (float)rz, strength);
                     }
                  }
               }

               if (vc != null) {
                  buffers.m_109912_(HeadlightBeams.Types.BEAM);
               }
            }
         }
      }
   }

   private static float beamStrength(Minecraft mc, float pt) {
      float dark = 1.0F - Mth.m_14036_((mc.f_91073_.m_104805_(pt) - 0.2F) / 0.8F, 0.0F, 1.0F);
      float rain = mc.f_91073_.m_46722_(pt);
      return Mth.m_14036_(dark * 1.15F + rain * 0.35F, 0.06F, 1.0F);
   }

   private static void drawCone(Matrix4f m, VertexConsumer vc, float bx, float by, float bz, float fx, float fz, float rx, float rz, float strength) {
      float cosT = Mth.m_14089_(0.06981317F);
      float sinT = Mth.m_14031_(0.06981317F);
      float dx = fx * cosT;
      float dy = -sinT;
      float dz = fz * cosT;
      float ux = rx;
      float uy = 0.0F;
      float uz = rz;
      float vx = dy * rz - dz * uy;
      float vy = dz * rx - dx * rz;
      float vz = dx * uy - dy * rx;

      for (int k = 0; k < 5; k++) {
         float t0 = k / 5.0F;
         float t1 = (k + 1) / 5.0F;
         float a0 = alphaAt(t0) * strength;
         float a1 = alphaAt(t1) * strength;
         float r0 = Mth.m_14179_(t0, 0.16F, 2.6F);
         float r1 = Mth.m_14179_(t1, 0.16F, 2.6F);
         float c0x = bx + dx * 13.0F * t0;
         float c0y = by + dy * 13.0F * t0;
         float c0z = bz + dz * 13.0F * t0;
         float c1x = bx + dx * 13.0F * t1;
         float c1y = by + dy * 13.0F * t1;
         float c1z = bz + dz * 13.0F * t1;

         for (int j = 0; j < 12; j++) {
            float ang0 = j * 6.2831855F / 12.0F;
            float ang1 = (j + 1) * 6.2831855F / 12.0F;
            float ca = Mth.m_14089_(ang0);
            float sa = Mth.m_14031_(ang0) * 0.55F;
            float cb = Mth.m_14089_(ang1);
            float sb = Mth.m_14031_(ang1) * 0.55F;
            vertex(vc, m, c0x, c0y, c0z, ux, uy, uz, vx, vy, vz, ca, sa, r0, a0);
            vertex(vc, m, c1x, c1y, c1z, ux, uy, uz, vx, vy, vz, ca, sa, r1, a1);
            vertex(vc, m, c1x, c1y, c1z, ux, uy, uz, vx, vy, vz, cb, sb, r1, a1);
            vertex(vc, m, c0x, c0y, c0z, ux, uy, uz, vx, vy, vz, cb, sb, r0, a0);
         }
      }
   }

   private static float alphaAt(float t) {
      float f = 1.0F - t;
      return 0.2F * f * f;
   }

   private static void vertex(
      VertexConsumer vc,
      Matrix4f m,
      float cx,
      float cy,
      float cz,
      float ux,
      float uy,
      float uz,
      float vx,
      float vy,
      float vz,
      float cu,
      float cv,
      float r,
      float alpha
   ) {
      float x = cx + (ux * cu + vx * cv) * r;
      float y = cy + (uy * cu + vy * cv) * r;
      float z = cz + (uz * cu + vz * cv) * r;
      vc.m_252986_(m, x, y, z).m_85950_(1.0F, 0.94F, 0.82F, alpha).m_5752_();
   }

   private static final class Types extends RenderType {
      static final RenderType BEAM = m_173215_(
         "beautifuldecor_headlight_beam",
         DefaultVertexFormat.f_85815_,
         Mode.QUADS,
         8192,
         false,
         true,
         CompositeState.m_110628_().m_173292_(f_173104_).m_110685_(f_110136_).m_110687_(f_110115_).m_110661_(f_110110_).m_110663_(f_110113_).m_110691_(false)
      );

      private Types(String name, VertexFormat format, Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
         super(name, format, mode, size, crumbling, sort, setup, clear);
      }
   }
}
