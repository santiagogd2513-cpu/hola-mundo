package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.CraneCargo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

public final class CraneCargoClient {
   private static final Map<Integer, CraneCargoClient.Cargo> CARGO = new HashMap<>();

   private CraneCargoClient() {
   }

   public static void receive(int entityId, byte[] data) {
      if (data.length == 0) {
         CARGO.remove(entityId);
      } else {
         CraneCargo.readPacket(data, (sx, sy, sz, ax, ay, az, ids, cells) -> {
            BlockState[] palette = new BlockState[ids.length];

            for (int i = 0; i < ids.length; i++) {
               palette[i] = i == 0 ? Blocks.f_50016_.m_49966_() : Block.m_49803_(ids[i]);
            }

            CARGO.put(entityId, new CraneCargoClient.Cargo(sx, sy, sz, ax, ay, az, palette, cells));
         });
      }
   }

   public static CraneCargoClient.Cargo get(int entityId) {
      return CARGO.get(entityId);
   }

   public static final class Cargo implements BlockAndTintGetter {
      public final double ax;
      public final double ay;
      public final double az;
      private final int sx;
      private final int sy;
      private final int sz;
      private final BlockState[] palette;
      private final int[] cells;
      private Map<RenderType, CraneCargoClient.Recorder> mesh;
      private int[] drawList;

      Cargo(int sx, int sy, int sz, double ax, double ay, double az, BlockState[] palette, int[] cells) {
         this.sx = sx;
         this.sy = sy;
         this.sz = sz;
         this.ax = ax;
         this.ay = ay;
         this.az = az;
         this.palette = palette;
         this.cells = cells;
      }

      private BlockState at(int x, int y, int z) {
         if (x >= 0 && y >= 0 && z >= 0 && x < this.sx && y < this.sy && z < this.sz) {
            int v = this.cells[(y * this.sz + z) * this.sx + x];
            return v < this.palette.length ? this.palette[v] : this.palette[0];
         } else {
            return this.palette[0];
         }
      }

      private void build() {
         this.mesh = new LinkedHashMap<>();
         Minecraft mc = Minecraft.m_91087_();
         PoseStack ps = new PoseStack();
         MutableBlockPos pos = new MutableBlockPos();

         for (int y = 0; y < this.sy; y++) {
            for (int z = 0; z < this.sz; z++) {
               for (int x = 0; x < this.sx; x++) {
                  BlockState s = this.at(x, y, z);
                  if (!s.m_60795_() && s.m_60799_() == RenderShape.MODEL) {
                     pos.m_122178_(x, y, z);
                     if (!this.hidden(x, y, z, pos)) {
                        CraneCargoClient.Recorder rec = this.mesh.computeIfAbsent(ItemBlockRenderTypes.m_109282_(s), k -> new CraneCargoClient.Recorder());
                        ps.m_85836_();
                        ps.m_252880_(x, y, z);

                        try {
                           mc.m_91289_().m_234355_(s, pos.m_7949_(), this, ps, rec, true, RandomSource.m_216335_(s.m_60726_(pos)));
                        } catch (RuntimeException var10) {
                        }

                        ps.m_85849_();
                     }
                  }
               }
            }
         }
      }

      private boolean hidden(int x, int y, int z, MutableBlockPos pos) {
         Direction[] var5 = Direction.values();
         int var6 = var5.length;
         int var7 = 0;

         while (var7 < var6) {
            Direction d = var5[var7];
            int nx = x + d.m_122429_();
            int ny = y + d.m_122430_();
            int nz = z + d.m_122431_();
            if (nx >= 0 && ny >= 0 && nz >= 0 && nx < this.sx && ny < this.sy && nz < this.sz) {
               BlockState n = this.at(nx, ny, nz);
               if (n.m_60815_() && n.m_60804_(this, new BlockPos(nx, ny, nz))) {
                  var7++;
                  continue;
               }

               return false;
            }

            return false;
         }

         return true;
      }

      private static RenderType entityType(RenderType chunk) {
         ResourceLocation atlas = InventoryMenu.f_39692_;
         if (chunk == RenderType.m_110466_()) {
            return RenderType.m_110473_(atlas);
         } else {
            return chunk == RenderType.m_110451_() ? RenderType.m_110446_(atlas) : RenderType.m_110452_(atlas);
         }
      }

      public void render(PoseStack ps, MultiBufferSource buffers, int light) {
         if (this.drawList == null) {
            ArrayList<Integer> l = new ArrayList<>();
            MutableBlockPos pos = new MutableBlockPos();

            for (int y = 0; y < this.sy; y++) {
               for (int z = 0; z < this.sz; z++) {
                  for (int x = 0; x < this.sx; x++) {
                     BlockState st = this.at(x, y, z);
                     if (!st.m_60795_() && st.m_60799_() == RenderShape.MODEL && !this.hidden(x, y, z, pos)) {
                        l.add((y * this.sz + z) * this.sx + x);
                     }
                  }
               }
            }

            this.drawList = l.stream().mapToInt(Integer::intValue).toArray();
         }

         BlockRenderDispatcher dispatcher = Minecraft.m_91087_().m_91289_();

         for (int index : this.drawList) {
            int xx = index % this.sx;
            int rest = index / this.sx;
            int z = rest % this.sz;
            int y = rest / this.sz;
            ps.m_85836_();
            ps.m_252880_(xx, y, z);
            dispatcher.m_110912_(this.at(xx, y, z), ps, buffers, light, OverlayTexture.f_118083_);
            ps.m_85849_();
         }
      }

      public BlockState m_8055_(BlockPos p) {
         return this.at(p.m_123341_(), p.m_123342_(), p.m_123343_());
      }

      public FluidState m_6425_(BlockPos p) {
         return this.m_8055_(p).m_60819_();
      }

      public BlockEntity m_7702_(BlockPos p) {
         return null;
      }

      public float m_7717_(Direction dir, boolean shade) {
         return Minecraft.m_91087_().f_91073_ != null ? Minecraft.m_91087_().f_91073_.m_7717_(dir, shade) : 1.0F;
      }

      public LevelLightEngine m_5518_() {
         return Minecraft.m_91087_().f_91073_.m_5518_();
      }

      public int m_6171_(BlockPos p, ColorResolver resolver) {
         LocalPlayer player = Minecraft.m_91087_().f_91074_;
         BlockPos var10001 = player != null ? player.m_20183_() : BlockPos.f_121853_;
         return Minecraft.m_91087_().f_91073_.m_6171_(var10001, resolver);
      }

      public int m_141928_() {
         return 512;
      }

      public int m_141937_() {
         return 0;
      }
   }

   private static final class Recorder implements VertexConsumer {
      float[] f = new float[36864];
      int[] c = new int[4096];
      int n;
      private float x;
      private float y;
      private float z;
      private float u;
      private float v;
      private float nx;
      private float ny;
      private float nz;
      private int col = -1;

      public VertexConsumer m_5483_(double x, double y, double z) {
         this.x = (float)x;
         this.y = (float)y;
         this.z = (float)z;
         return this;
      }

      public VertexConsumer m_6122_(int r, int g, int b, int a) {
         this.col = a << 24 | r << 16 | g << 8 | b;
         return this;
      }

      public VertexConsumer m_7421_(float u, float v) {
         this.u = u;
         this.v = v;
         return this;
      }

      public VertexConsumer m_7122_(int u, int v) {
         return this;
      }

      public VertexConsumer m_7120_(int u, int v) {
         return this;
      }

      public VertexConsumer m_5601_(float x, float y, float z) {
         this.nx = x;
         this.ny = y;
         this.nz = z;
         return this;
      }

      public void m_5752_() {
         if ((this.n + 1) * 9 > this.f.length) {
            this.f = Arrays.copyOf(this.f, this.f.length * 2);
            this.c = Arrays.copyOf(this.c, this.c.length * 2);
         }

         int i = this.n * 9;
         this.f[i] = this.x;
         this.f[i + 1] = this.y;
         this.f[i + 2] = this.z;
         this.f[i + 3] = this.u;
         this.f[i + 4] = this.v;
         this.f[i + 5] = this.nx;
         this.f[i + 6] = this.ny;
         this.f[i + 7] = this.nz;
         this.c[this.n] = this.col;
         this.n++;
      }

      public void m_7404_(int r, int g, int b, int a) {
      }

      public void m_141991_() {
      }
   }
}
