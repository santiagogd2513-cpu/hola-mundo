package com.example.beautifuldecor.plan;

import io.netty.buffer.Unpooled;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

public final class PlanClipboard {
   public final int sx;
   public final int sy;
   public final int sz;
   public final BlockPos offset;
   public final List<BlockState> palette;
   public final int[] ids;
   public final Map<Integer, CompoundTag> blockEntities;
   public final List<CompoundTag> entities;

   public PlanClipboard(int sx, int sy, int sz, BlockPos offset, List<BlockState> palette, int[] ids, Map<Integer, CompoundTag> blockEntities) {
      this(sx, sy, sz, offset, palette, ids, blockEntities, new ArrayList<>());
   }

   public PlanClipboard(
      int sx, int sy, int sz, BlockPos offset, List<BlockState> palette, int[] ids, Map<Integer, CompoundTag> blockEntities, List<CompoundTag> entities
   ) {
      this.sx = sx;
      this.sy = sy;
      this.sz = sz;
      this.offset = offset;
      this.palette = palette;
      this.ids = ids;
      this.blockEntities = blockEntities;
      this.entities = entities;
   }

   public int volume() {
      return this.ids.length;
   }

   public int solidCount() {
      int n = 0;
      boolean[] air = new boolean[this.palette.size()];

      for (int i = 0; i < air.length; i++) {
         air[i] = this.palette.get(i).m_60795_();
      }

      for (int id : this.ids) {
         if (!air[id]) {
            n++;
         }
      }

      return n;
   }

   public byte[] toBytes() throws IOException {
      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
      buf.m_130130_(this.sx);
      buf.m_130130_(this.sy);
      buf.m_130130_(this.sz);
      buf.m_130064_(this.offset);
      buf.m_130130_(this.palette.size());

      for (BlockState state : this.palette) {
         buf.m_130079_(NbtUtils.m_129202_(state));
      }

      for (int id : this.ids) {
         buf.m_130130_(id);
      }

      byte[] raw = new byte[buf.readableBytes()];
      buf.readBytes(raw);
      buf.release();
      ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length / 4 + 64);

      try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
         gz.write(raw);
      }

      return out.toByteArray();
   }

   public static PlanClipboard fromBytes(byte[] gzipped) throws IOException {
      byte[] raw;
      try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(gzipped))) {
         raw = in.readAllBytes();
      }

      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(raw));
      int sx = buf.m_130242_();
      int sy = buf.m_130242_();
      int sz = buf.m_130242_();
      BlockPos offset = buf.m_130135_();
      int paletteSize = buf.m_130242_();
      ArrayList palette = new ArrayList(paletteSize);

      for (int ids = 0; ids < paletteSize; ids++) {
         CompoundTag tag = buf.m_130260_();
         palette.add(NbtUtils.m_247651_(BuiltInRegistries.f_256975_.m_255303_(), tag == null ? new CompoundTag() : tag));
      }

      int[] ids = new int[sx * sy * sz];

      for (int i = 0; i < ids.length; i++) {
         ids[i] = buf.m_130242_();
      }

      return new PlanClipboard(sx, sy, sz, offset, palette, ids, new HashMap<>());
   }

   public PlanClipboard transformed(int quarterTurns, boolean mirror) {
      int turns = (quarterTurns % 4 + 4) % 4;
      if (turns == 0 && !mirror) {
         return this;
      } else {
         Rotation rot = switch (turns) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
         };
         List<BlockState> newPalette = new ArrayList<>(this.palette.size());

         for (BlockState s : this.palette) {
            BlockState r = mirror ? s.m_60715_(Mirror.LEFT_RIGHT) : s;
            newPalette.add(r.m_60717_(rot));
         }

         int nsx = turns % 2 == 0 ? this.sx : this.sz;
         int nsz = turns % 2 == 0 ? this.sz : this.sx;
         int[] newIds = new int[this.ids.length];
         Map<Integer, CompoundTag> newBes = new HashMap<>();

         for (int y = 0; y < this.sy; y++) {
            for (int z = 0; z < this.sz; z++) {
               for (int x = 0; x < this.sx; x++) {
                  int i = (y * this.sz + z) * this.sx + x;
                  int cx = x;
                  int cz = mirror ? this.sz - 1 - z : z;
                  int w = this.sx;
                  int d = this.sz;

                  for (int k = 0; k < turns; k++) {
                     int ncx = d - 1 - cz;
                     int ncz = cx;
                     cx = ncx;
                     cz = ncz;
                     int tmp = w;
                     w = d;
                     d = tmp;
                  }

                  int j = (y * nsz + cz) * nsx + cx;
                  newIds[j] = this.ids[i];
                  CompoundTag be = this.blockEntities.get(i);
                  if (be != null) {
                     newBes.put(j, be);
                  }
               }
            }
         }

         List<CompoundTag> newEntities = new ArrayList<>(this.entities.size());

         for (CompoundTag e : this.entities) {
            CompoundTag c = e.m_6426_();
            if (c.m_128425_("Pos", 9) && c.m_128437_("Pos", 6).size() == 3) {
               double px = c.m_128437_("Pos", 6).m_128772_(0);
               double py = c.m_128437_("Pos", 6).m_128772_(1);
               double pz = c.m_128437_("Pos", 6).m_128772_(2);
               double w = this.sx;
               double d = this.sz;
               if (mirror) {
                  pz = d - pz;
               }

               for (int k = 0; k < turns; k++) {
                  double npx = d - pz;
                  double npz = px;
                  px = npx;
                  pz = npz;
                  double tmp = w;
                  w = d;
                  d = tmp;
               }

               ListTag pos = new ListTag();
               pos.add(DoubleTag.m_128500_(px));
               pos.add(DoubleTag.m_128500_(py));
               pos.add(DoubleTag.m_128500_(pz));
               c.m_128365_("Pos", pos);
            }

            if (c.m_128425_("Rotation", 9) && c.m_128437_("Rotation", 5).size() == 2) {
               float yaw = c.m_128437_("Rotation", 5).m_128775_(0);
               float pitch = c.m_128437_("Rotation", 5).m_128775_(1);
               if (mirror) {
                  yaw = 180.0F - yaw;
               }

               yaw += 90.0F * turns;
               ListTag r = new ListTag();
               r.add(FloatTag.m_128566_(yaw));
               r.add(FloatTag.m_128566_(pitch));
               c.m_128365_("Rotation", r);
            }

            newEntities.add(c);
         }

         return new PlanClipboard(nsx, this.sy, nsz, this.offset, newPalette, newIds, newBes, newEntities);
      }
   }

   public static final class Builder {
      private final int sx;
      private final int sy;
      private final int sz;
      private final BlockPos offset;
      private final List<BlockState> palette = new ArrayList<>();
      private final Map<BlockState, Integer> lookup = new HashMap<>();
      private final int[] ids;
      private final Map<Integer, CompoundTag> bes = new HashMap<>();
      public final List<CompoundTag> entities = new ArrayList<>();

      public Builder(int sx, int sy, int sz, BlockPos offset) {
         this.sx = sx;
         this.sy = sy;
         this.sz = sz;
         this.offset = offset;
         this.ids = new int[sx * sy * sz];
      }

      public void set(int index, BlockState state, CompoundTag blockEntity) {
         Integer id = this.lookup.get(state);
         if (id == null) {
            id = this.palette.size();
            this.palette.add(state);
            this.lookup.put(state, id);
         }

         this.ids[index] = id;
         if (blockEntity != null) {
            this.bes.put(index, blockEntity);
         }
      }

      public void setBlockEntity(int index, CompoundTag blockEntity) {
         this.bes.put(index, blockEntity);
      }

      public PlanClipboard build() {
         if (this.palette.isEmpty()) {
            this.palette.add(Blocks.f_50016_.m_49966_());
         }

         return new PlanClipboard(this.sx, this.sy, this.sz, this.offset, this.palette, this.ids, this.bes, this.entities);
      }
   }
}
