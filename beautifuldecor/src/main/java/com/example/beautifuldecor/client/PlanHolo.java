package com.example.beautifuldecor.client;

import com.example.beautifuldecor.plan.PlanClipboard;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class PlanHolo {
   public static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "plan_holo_atlas");
   private static final int LIGHT = 15728880;
   private static final float ALPHA = 0.8F;
   private static final float[] SHADE = new float[]{0.55F, 1.0F, 0.78F, 0.78F, 0.66F, 0.66F};
   private static boolean dirty = true;
   private static boolean ready;
   @Nullable
   private static PlanClipboard preparedFor;
   public static boolean[] opaque = new boolean[0];
   public static boolean[] hasNull = new boolean[0];
   public static boolean[] modeled = new boolean[0];
   private static List<BakedQuad>[][] quads = newQuads(0);

   private PlanHolo() {
   }

   private static List<BakedQuad>[][] newQuads(int n) {
      return new List[n][7];
   }

   @SubscribeEvent
   public static void onReload(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)rm -> {
         dirty = true;
         preparedFor = null;
      });
   }

   public static void prepare(PlanClipboard v) {
      if (preparedFor != v) {
         preparedFor = v;
         int n = v.palette.size();
         opaque = new boolean[n];
         hasNull = new boolean[n];
         modeled = new boolean[n];
         quads = newQuads(n);
         Minecraft mc = Minecraft.getInstance();
         RandomSource rnd = RandomSource.create(42L);

         for (int p = 0; p < n; p++) {
            BlockState s = v.palette.get(p);
            if (!s.isAir()) {
               opaque[p] = s.canOcclude() && s.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
               if (s.getRenderShape() == RenderShape.MODEL) {
                  try {
                     BakedModel model = mc.getBlockRenderer().getBlockModel(s);
                     int total = 0;

                     for (int d = 0; d < 7; d++) {
                        Direction dir = d == 6 ? null : Direction.from3DDataValue(d);
                        List<BakedQuad> list = model.getQuads(s, dir, rnd, ModelData.EMPTY, null);
                        quads[p][d] = list;
                        total += list.size();
                     }

                     modeled[p] = total > 0;
                     hasNull[p] = !quads[p][6].isEmpty();
                  } catch (RuntimeException ignored) {
                     modeled[p] = false;
                  }
               }
            }
         }
      }
   }

   public static boolean ensureTexture() {
      if (!dirty) {
         return ready;
      } else {
         dirty = false;
         ready = false;

         try {
            Minecraft mc = Minecraft.getInstance();
            AbstractTexture atlas = mc.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
            RenderSystem.bindTexture(atlas.getId());
            int w = GlStateManager._getTexLevelParameter(3553, 0, 4096);
            int h = GlStateManager._getTexLevelParameter(3553, 0, 4097);
            if (w <= 0 || h <= 0) {
               return false;
            }

            NativeImage img = new NativeImage(w, h, false);
            img.downloadTexture(0, false);

            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  int c = img.getPixelRGBA(x, y);
                  int a = c >>> 24;
                  if (a != 0) {
                     float lum = (0.299F * (c & 0xFF) + 0.587F * (c >> 8 & 0xFF) + 0.114F * (c >> 16 & 0xFF)) / 255.0F;
                     float t = Math.max(0.0F, Math.min(1.0F, (lum - 0.1F) * 1.35F));
                     int r = (int)(12.0F + t * 168.0F);
                     int g = (int)(62.0F + t * 178.0F);
                     int b = (int)(165.0F + t * 90.0F);
                     img.setPixelRGBA(x, y, a << 24 | b << 16 | g << 8 | r);
                  }
               }
            }

            mc.getTextureManager().register(TEX, new DynamicTexture(img));
            ready = true;
         } catch (RuntimeException ignored) {
            ready = false;
         }

         return ready;
      }
   }

   public static void cell(VertexConsumer vc, Matrix4f m, int pid, int mask, float bx, float by, float bz) {
      List<BakedQuad>[] q = quads[pid];

      for (int d = 0; d < 6; d++) {
         if ((mask & 1 << d) != 0 && q[d] != null) {
            for (BakedQuad quad : q[d]) {
               emit(vc, m, quad, bx, by, bz);
            }
         }
      }

      if (q[6] != null) {
         for (BakedQuad quad : q[6]) {
            emit(vc, m, quad, bx, by, bz);
         }
      }
   }

   private static void emit(VertexConsumer vc, Matrix4f m, BakedQuad quad, float bx, float by, float bz) {
      int[] vd = quad.getVertices();
      Direction dir = quad.getDirection();
      float sh = quad.isShade() ? SHADE[dir.get3DDataValue()] : 1.0F;

      for (int j = 0; j < 4; j++) {
         int o = j * 8;
         float x = Float.intBitsToFloat(vd[o]);
         float y = Float.intBitsToFloat(vd[o + 1]);
         float z = Float.intBitsToFloat(vd[o + 2]);
         float u = Float.intBitsToFloat(vd[o + 4]);
         float v = Float.intBitsToFloat(vd[o + 5]);
         vc.vertex(m, bx + x, by + y, bz + z)
            .color(sh, sh, sh, 0.8F)
            .uv(u, v)
            .uv2(15728880)
            .normal(dir.getStepX(), dir.getStepY(), dir.getStepZ())
            .endVertex();
      }
   }
}
