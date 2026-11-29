package com.example.beautifuldecor.client;

import com.example.beautifuldecor.item.PlanToolItem;
import com.example.beautifuldecor.plan.PlanClipboard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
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
public final class PlanRenderer {
   private static final float[] SELECTION = new float[]{0.1F, 0.45F, 1.0F};
   private static final float[] CORNER_A = new float[]{0.2F, 1.0F, 0.95F};
   private static final float[] CORNER_B = new float[]{0.8F, 0.88F, 1.0F};
   private static final float[] PASTE_BOX = new float[]{0.45F, 1.0F, 0.55F};
   private static final float[] REPLACED = new float[]{1.0F, 0.62F, 0.1F};
   private static final float[] REMOVED = new float[]{1.0F, 0.22F, 0.22F};
   private static final float[] HOLO = new float[]{0.2F, 0.62F, 1.0F};
   private static final float[] SHAPE = new float[]{0.25F, 1.0F, 0.75F};
   private static final long SHELL_CAP = 30000L;

   private PlanRenderer() {
   }

   static boolean holdingTool(Minecraft mc) {
      return mc.player != null && (mc.player.getMainHandItem().getItem() instanceof PlanToolItem || mc.player.getOffhandItem().getItem() instanceof PlanToolItem);
   }

   @SubscribeEvent
   public static void onRender(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         boolean holding = holdingTool(mc);
         if (holding || PlanClient.preview) {
            BlockPos a = PlanClient.a;
            BlockPos b = PlanClient.b;
            boolean showPreview = PlanClient.preview && PlanClient.view() != null;
            if (a != null || b != null || showPreview) {
               Vec3 cam = event.getCamera().getPosition();
               PoseStack pose = event.getPoseStack();
               BufferSource buffers = mc.renderBuffers().bufferSource();
               VertexConsumer faces = buffers.getBuffer(PlanRenderTypes.FACES);
               if (a != null && b != null) {
                  shell(
                     pose,
                     faces,
                     cam,
                     Math.min(a.getX(), b.getX()),
                     Math.min(a.getY(), b.getY()),
                     Math.min(a.getZ(), b.getZ()),
                     Math.max(a.getX(), b.getX()) + 1,
                     Math.max(a.getY(), b.getY()) + 1,
                     Math.max(a.getZ(), b.getZ()) + 1,
                     HOLO,
                     0.2F
                  );
               }

               if (a != null) {
                  cellFaces(pose, faces, cam, a.getX(), a.getY(), a.getZ(), 63, CORNER_A, 0.55F);
               }

               if (b != null) {
                  cellFaces(pose, faces, cam, b.getX(), b.getY(), b.getZ(), 63, CORNER_B, 0.55F);
               }

               if (showPreview) {
                  PlanClient.ensureShape();
                  PlanClipboard v = PlanClient.view();
                  BlockPos o = PlanClient.pasteOrigin();
                  if (v != null && o != null) {
                     int[] cells = PlanClient.shapeCells;
                     byte[] masks = PlanClient.shapeMasks;
                     boolean tex = PlanHolo.ensureTexture();
                     VertexConsumer holo = tex ? buffers.getBuffer(PlanRenderTypes.HOLO_BLOCKS) : null;
                     Matrix4f m = pose.last().pose();

                     for (int k = 0; k < cells.length; k++) {
                        int i = cells[k];
                        if (!PlanProgress.isDone(v, i)) {
                           int x = i % v.sx;
                           int t2 = i / v.sx;
                           int z = t2 % v.sz;
                           int y = t2 / v.sz;
                           int pid = v.ids[i];
                           if (tex && PlanHolo.modeled[pid]) {
                              PlanHolo.cell(
                                 holo,
                                 m,
                                 pid,
                                 masks[k],
                                 (float)(o.getX() + x - cam.x),
                                 (float)(o.getY() + y - cam.y),
                                 (float)(o.getZ() + z - cam.z)
                              );
                           } else {
                              cellFaces(pose, faces, cam, o.getX() + x, o.getY() + y, o.getZ() + z, masks[k], SHAPE, 0.3F);
                           }
                        }
                     }
                  }
               }

               buffers.endBatch(PlanRenderTypes.HOLO_BLOCKS);
               buffers.endBatch(PlanRenderTypes.FACES);
               VertexConsumer thick = buffers.getBuffer(PlanRenderTypes.LINES_THROUGH);
               if (a != null && b != null) {
                  box(
                     pose,
                     thick,
                     cam,
                     Math.min(a.getX(), b.getX()),
                     Math.min(a.getY(), b.getY()),
                     Math.min(a.getZ(), b.getZ()),
                     Math.max(a.getX(), b.getX()) + 1,
                     Math.max(a.getY(), b.getY()) + 1,
                     Math.max(a.getZ(), b.getZ()) + 1,
                     SELECTION,
                     0.0
                  );
               }

               if (a != null) {
                  cell(pose, thick, cam, a, CORNER_A, 0.04);
               }

               if (b != null) {
                  cell(pose, thick, cam, b, CORNER_B, 0.04);
               }

               if (showPreview) {
                  PlanClipboard c = PlanClient.view();
                  BlockPos o = PlanClient.pasteOrigin();
                  if (o != null) {
                     box(
                        pose,
                        thick,
                        cam,
                        o.getX(),
                        o.getY(),
                        o.getZ(),
                        o.getX() + c.sx,
                        o.getY() + c.sy,
                        o.getZ() + c.sz,
                        PASTE_BOX,
                        0.0
                     );
                  }
               }

               buffers.endBatch(PlanRenderTypes.LINES_THROUGH);
               if (showPreview && PlanClient.shown != null) {
                  VertexConsumer thin = buffers.getBuffer(PlanRenderTypes.LINES_THIN);
                  cells(pose, thin, cam, PlanClient.shown.replacedList, REPLACED);
                  cells(pose, thin, cam, PlanClient.shown.removedList, REMOVED);
                  buffers.endBatch(PlanRenderTypes.LINES_THIN);
               }
            }
         }
      }
   }

   private static void shell(PoseStack pose, VertexConsumer vc, Vec3 cam, int x1, int y1, int z1, int x2, int y2, int z2, float[] c, float alpha) {
      int w = x2 - x1;
      int h = y2 - y1;
      int d = z2 - z1;
      long count = 2L * (w * h + w * d + h * d);
      if (count > 30000L) {
         for (int face = 0; face < 6; face++) {
            quad(pose, vc, cam, x1, y1, z1, x2, y2, z2, face, c, alpha);
         }
      } else {
         for (int x = x1; x < x2; x++) {
            for (int z = z1; z < z2; z++) {
               quad(pose, vc, cam, x, y1, z, x + 1, y1 + 1, z + 1, 0, c, alpha);
               quad(pose, vc, cam, x, y2 - 1, z, x + 1, y2, z + 1, 1, c, alpha);
            }
         }

         for (int x = x1; x < x2; x++) {
            for (int y = y1; y < y2; y++) {
               quad(pose, vc, cam, x, y, z1, x + 1, y + 1, z1 + 1, 2, c, alpha);
               quad(pose, vc, cam, x, y, z2 - 1, x + 1, y + 1, z2, 3, c, alpha);
            }
         }

         for (int z = z1; z < z2; z++) {
            for (int y = y1; y < y2; y++) {
               quad(pose, vc, cam, x1, y, z, x1 + 1, y + 1, z + 1, 4, c, alpha);
               quad(pose, vc, cam, x2 - 1, y, z, x2, y + 1, z + 1, 5, c, alpha);
            }
         }
      }
   }

   private static void cellFaces(PoseStack pose, VertexConsumer vc, Vec3 cam, int x, int y, int z, int mask, float[] c, float alpha) {
      for (int face = 0; face < 6; face++) {
         if ((mask & 1 << face) != 0) {
            quad(pose, vc, cam, x, y, z, x + 1, y + 1, z + 1, face, c, alpha);
         }
      }
   }

   private static void quad(
      PoseStack pose, VertexConsumer vc, Vec3 cam, double x1, double y1, double z1, double x2, double y2, double z2, int face, float[] c, float a
   ) {
      double e = 0.004;
      double ax = x1 - cam.x - e;
      double ay = y1 - cam.y - e;
      double az = z1 - cam.z - e;
      double bx = x2 - cam.x + e;
      double by = y2 - cam.y + e;
      double bz = z2 - cam.z + e;
      Matrix4f m = pose.last().pose();
      switch (face) {
         case 0:
            quadV(vc, m, ax, ay, az, bx, ay, az, bx, ay, bz, ax, ay, bz, c, a);
            break;
         case 1:
            quadV(vc, m, ax, by, az, ax, by, bz, bx, by, bz, bx, by, az, c, a);
            break;
         case 2:
            quadV(vc, m, ax, ay, az, ax, by, az, bx, by, az, bx, ay, az, c, a);
            break;
         case 3:
            quadV(vc, m, ax, ay, bz, bx, ay, bz, bx, by, bz, ax, by, bz, c, a);
            break;
         case 4:
            quadV(vc, m, ax, ay, az, ax, ay, bz, ax, by, bz, ax, by, az, c, a);
            break;
         default:
            quadV(vc, m, bx, ay, az, bx, by, az, bx, by, bz, bx, ay, bz, c, a);
      }
   }

   private static void quadV(
      VertexConsumer vc,
      Matrix4f m,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      double x4,
      double y4,
      double z4,
      float[] c,
      float a
   ) {
      vc.vertex(m, (float)x1, (float)y1, (float)z1).color(c[0], c[1], c[2], a).endVertex();
      vc.vertex(m, (float)x2, (float)y2, (float)z2).color(c[0], c[1], c[2], a).endVertex();
      vc.vertex(m, (float)x3, (float)y3, (float)z3).color(c[0], c[1], c[2], a).endVertex();
      vc.vertex(m, (float)x4, (float)y4, (float)z4).color(c[0], c[1], c[2], a).endVertex();
   }

   private static void cells(PoseStack pose, VertexConsumer vc, Vec3 cam, LongArrayList list, float[] color) {
      for (int i = 0; i < list.size(); i++) {
         cell(pose, vc, cam, BlockPos.of(list.getLong(i)), color, 0.12);
      }
   }

   private static void cell(PoseStack pose, VertexConsumer vc, Vec3 cam, BlockPos pos, float[] color, double inset) {
      box(pose, vc, cam, pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1, color, inset);
   }

   private static void box(
      PoseStack pose, VertexConsumer vc, Vec3 cam, double x1, double y1, double z1, double x2, double y2, double z2, float[] c, double inset
   ) {
      LevelRenderer.renderLineBox(
         pose,
         vc,
         x1 + inset - cam.x,
         y1 + inset - cam.y,
         z1 + inset - cam.z,
         x2 - inset - cam.x,
         y2 - inset - cam.y,
         z2 - inset - cam.z,
         c[0],
         c[1],
         c[2],
         1.0F
      );
   }
}
