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
      this.palette.add(Blocks.AIR.defaultBlockState());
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
               pos.set(x0 + x, y0 + y, z0 + z);
               BlockState state = level.getBlockState(pos);
               if (!state.isAir() && !(state.getBlock() instanceof LiquidBlock) && !(state.getDestroySpeed(level, pos) < 0.0F)) {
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
                  if (state.hasBlockEntity()) {
                     BlockEntity be = level.getBlockEntity(pos);
                     if (be != null) {
                        c.blockData.put(i, be.saveWithoutMetadata());
                     }
                  }
               }
            }
         }
      }

      return c;
   }

   public static int topOf(ServerLevel level, int x0, int z0, int sx, int sz) {
      int top = level.getMinBuildHeight();

      for (int x = 0; x < sx; x++) {
         for (int z = 0; z < sz; z++) {
            top = Math.max(top, level.getHeight(Types.WORLD_SURFACE, x0 + x, z0 + z));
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
               out.writeInt(Block.getId(s));
            }

            writeRuns(out, this.cells);
         }

         return raw.toByteArray();
      } catch (IOException ignored) {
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
      } catch (IOException ignored) {
      }
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putInt("Sx", this.sx);
      tag.putInt("Sy", this.sy);
      tag.putInt("Sz", this.sz);
      tag.putDouble("Ax", this.ax);
      tag.putDouble("Ay", this.ay);
      tag.putDouble("Az", this.az);
      tag.putInt("Wx", this.wx);
      tag.putInt("Wy", this.wy);
      tag.putInt("Wz", this.wz);
      ListTag pal = new ListTag();

      for (BlockState s : this.palette) {
         pal.add(NbtUtils.writeBlockState(s));
      }

      tag.put("Palette", pal);

      try {
         ByteArrayOutputStream raw = new ByteArrayOutputStream();

         try (DataOutputStream out = new DataOutputStream(raw)) {
            writeRuns(out, this.cells);
         }

         tag.putByteArray("Cells", raw.toByteArray());
      } catch (IOException ignored) {
      }

      ListTag be = new ListTag();

      for (Entry<Integer, CompoundTag> e : this.blockData.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.putInt("I", e.getKey());
         t.put("D", (Tag)e.getValue());
         be.add(t);
      }

      tag.put("Data", be);
      return tag;
   }

   public static CraneCargo load(CompoundTag tag) {
      CraneCargo c = new CraneCargo();
      c.sx = tag.getInt("Sx");
      c.sy = tag.getInt("Sy");
      c.sz = tag.getInt("Sz");
      c.ax = tag.getDouble("Ax");
      c.ay = tag.getDouble("Ay");
      c.az = tag.getDouble("Az");
      c.wx = tag.getInt("Wx");
      c.wy = tag.getInt("Wy");
      c.wz = tag.getInt("Wz");
      c.palette.clear();

      for (Tag t : tag.getList("Palette", 10)) {
         c.palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag)t));
      }

      try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(tag.getByteArray("Cells")))) {
         c.cells = readRuns(in, c.sx * c.sy * c.sz);
      } catch (IOException ignored) {
         c.cells = new int[c.sx * c.sy * c.sz];
      }

      for (int v : c.cells) {
         if (v != 0) {
            c.count++;
         }
      }

      for (Tag t : tag.getList("Data", 10)) {
         CompoundTag e = (CompoundTag)t;
         c.blockData.put(e.getInt("I"), e.getCompound("D"));
      }

      return c;
   }

   public interface ClientView {
      void set(int var1, int var2, int var3, double var4, double var6, double var8, int[] var10, int[] var11);
   }
}
