package com.example.beautifuldecor.entity;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class CraneCargo {
   public int sx;
   public int sy;
   public int sz;
   public double ax;
   public double ay;
   public double az;
   public int wx;
   public int wy;
   public int wz;
   public final List<BlockState> palette = new ArrayList<>();
   public int[] cells;
   public final Map<Integer, CompoundTag> blockData = new HashMap<>();
   public int count;

   public CraneCargo() {
      this.palette.add(Blocks.f_50016_.m_49966_());
   }

   public int index(int x, int y, int z) {
      return (y * this.sz + z) * this.sx + x;
   }

   public static CraneCargo capture(ServerLevel level, int x0, int y0, int z0, int sx, int sy, int sz, int maxBlocks) {
      CraneCargo c = new CraneCargo();
      c.sx = sx;
      c.sy = sy;
      c.sz = sz;
      c.wx = x0;
      c.wy = y0;
      c.wz = z0;
      c.cells = new int[sx * sy * sz];
      Map<BlockState, Integer> ids = new HashMap<>();
      MutableBlockPos pos = new MutableBlockPos();

      for (int y = 0; y < sy; y++) {
         for (int z = 0; z < sz; z++) {
            for (int x = 0; x < sx; x++) {
               pos.m_122178_(x0 + x, y0 + y, z0 + z);
               BlockState state = level.m_8055_(pos);
               if (!state.m_60795_() && !(state.m_60734_() instanceof LiquidBlock) && !(state.m_60800_(level, pos) < 0.0F)) {
                  if (++c.count > maxBlocks) {
                     return null;
                  }

                  Integer id = ids.get(state);
                  if (id == null) {
                     id = c.palette.size();
                     c.palette.add(state);
                     ids.put(state, id);
                  }

                  int i = c.index(x, y, z);
                  c.cells[i] = id;
                  if (state.m_155947_()) {
                     BlockEntity be = level.m_7702_(pos);
                     if (be != null) {
                        c.blockData.put(i, be.m_187482_());
                     }
                  }
               }
            }
         }
      }

      return c;
   }

   public static int topOf(ServerLevel level, int x0, int z0, int sx, int sz) {
      int top = level.m_141937_();

      for (int x = 0; x < sx; x++) {
         for (int z = 0; z < sz; z++) {
            top = Math.max(top, level.m_6924_(Types.WORLD_SURFACE, x0 + x, z0 + z));
         }
      }

      return top;
   }

   public BlockPos worldPos(int i, int ox, int oy, int oz) {
      int x = i % this.sx;
      int z = i / this.sx % this.sz;
      int y = i / (this.sx * this.sz);
      return new BlockPos(ox + x, oy + y, oz + z);
   }

   public byte[] toPacket() {
      try {
         ByteArrayOutputStream raw = new ByteArrayOutputStream();

         try (DataOutputStream out = new DataOutputStream(new DeflaterOutputStream(raw, new Deflater(6)))) {
            out.writeShort(this.sx);
            out.writeShort(this.sy);
            out.writeShort(this.sz);
            out.writeDouble(this.ax);
            out.writeDouble(this.ay);
            out.writeDouble(this.az);
            out.writeInt(this.palette.size());

            for (BlockState s : this.palette) {
               out.writeInt(Block.m_49956_(s));
            }

            writeRuns(out, this.cells);
         }

         return raw.toByteArray();
      } catch (IOException var7) {
         return new byte[0];
      }
   }

   private static void writeRuns(DataOutputStream out, int[] cells) throws IOException {
      List<int[]> runs = new ArrayList<>();
      int i = 0;

      while (i < cells.length) {
         int j = i;

         while (j < cells.length && cells[j] == cells[i]) {
            j++;
         }

         runs.add(new int[]{cells[i], j - i});
         i = j;
      }

      out.writeInt(runs.size());

      for (int[] r : runs) {
         out.writeInt(r[0]);
         out.writeInt(r[1]);
      }
   }

   private static int[] readRuns(DataInputStream in, int total) throws IOException {
      int[] cells = new int[total];
      int n = in.readInt();
      int at = 0;

      for (int k = 0; k < n; k++) {
         int v = in.readInt();
         int len = in.readInt();

         for (int q = 0; q < len && at < total; q++) {
            cells[at++] = v;
         }
      }

      return cells;
   }

   public static void readPacket(byte[] data, CraneCargo.ClientView view) {
      try (DataInputStream in = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(data)))) {
         int sx = in.readShort();
         int sy = in.readShort();
         int sz = in.readShort();
         double ax = in.readDouble();
         double ay = in.readDouble();
         double az = in.readDouble();
         int n = in.readInt();
         int[] ids = new int[n];

         for (int i = 0; i < n; i++) {
            ids[i] = in.readInt();
         }

         view.set(sx, sy, sz, ax, ay, az, ids, readRuns(in, sx * sy * sz));
      } catch (IOException var17) {
      }
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.m_128405_("Sx", this.sx);
      tag.m_128405_("Sy", this.sy);
      tag.m_128405_("Sz", this.sz);
      tag.m_128347_("Ax", this.ax);
      tag.m_128347_("Ay", this.ay);
      tag.m_128347_("Az", this.az);
      tag.m_128405_("Wx", this.wx);
      tag.m_128405_("Wy", this.wy);
      tag.m_128405_("Wz", this.wz);
      ListTag pal = new ListTag();

      for (BlockState s : this.palette) {
         pal.add(NbtUtils.m_129202_(s));
      }

      tag.m_128365_("Palette", pal);

      try {
         ByteArrayOutputStream raw = new ByteArrayOutputStream();

         try (DataOutputStream out = new DataOutputStream(raw)) {
            writeRuns(out, this.cells);
         }

         tag.m_128382_("Cells", raw.toByteArray());
      } catch (IOException var9) {
      }

      ListTag be = new ListTag();

      for (Entry<Integer, CompoundTag> e : this.blockData.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.m_128405_("I", e.getKey());
         t.m_128365_("D", (Tag)e.getValue());
         be.add(t);
      }

      tag.m_128365_("Data", be);
      return tag;
   }

   public static CraneCargo load(CompoundTag tag) {
      CraneCargo c = new CraneCargo();
      c.sx = tag.m_128451_("Sx");
      c.sy = tag.m_128451_("Sy");
      c.sz = tag.m_128451_("Sz");
      c.ax = tag.m_128459_("Ax");
      c.ay = tag.m_128459_("Ay");
      c.az = tag.m_128459_("Az");
      c.wx = tag.m_128451_("Wx");
      c.wy = tag.m_128451_("Wy");
      c.wz = tag.m_128451_("Wz");
      c.palette.clear();

      for (Tag t : tag.m_128437_("Palette", 10)) {
         c.palette.add(NbtUtils.m_247651_(BuiltInRegistries.f_256975_.m_255303_(), (CompoundTag)t));
      }

      try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(tag.m_128463_("Cells")))) {
         c.cells = readRuns(in, c.sx * c.sy * c.sz);
      } catch (IOException var8) {
         c.cells = new int[c.sx * c.sy * c.sz];
      }

      for (int v : c.cells) {
         if (v != 0) {
            c.count++;
         }
      }

      for (Tag t : tag.m_128437_("Data", 10)) {
         CompoundTag e = (CompoundTag)t;
         c.blockData.put(e.m_128451_("I"), e.m_128469_("D"));
      }

      return c;
   }

   public interface ClientView {
      void set(int var1, int var2, int var3, double var4, double var6, double var8, int[] var10, int[] var11);
   }
}
