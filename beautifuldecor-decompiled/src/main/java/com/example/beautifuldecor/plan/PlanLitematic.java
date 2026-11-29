package com.example.beautifuldecor.plan;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class PlanLitematic {
   private PlanLitematic() {
   }

   static PlanClipboard read(File file) throws IOException {
      CompoundTag root = NbtIo.m_128937_(file);
      CompoundTag regionsTag = root.m_128469_("Regions");
      List<PlanLitematic.Region> regions = new ArrayList<>();
      int x0 = 2147483647;
      int y0 = 2147483647;
      int z0 = 2147483647;
      int x1 = -2147483648;
      int y1 = -2147483648;
      int z1 = -2147483648;

      for (String name : regionsTag.m_128431_()) {
         CompoundTag r = regionsTag.m_128469_(name);
         CompoundTag pos = r.m_128469_("Position");
         CompoundTag size = r.m_128469_("Size");
         int px = pos.m_128451_("x");
         int py = pos.m_128451_("y");
         int pz = pos.m_128451_("z");
         int sx = size.m_128451_("x");
         int sy = size.m_128451_("y");
         int sz = size.m_128451_("z");
         int ax = Math.abs(sx);
         int ay = Math.abs(sy);
         int az = Math.abs(sz);
         if (ax != 0 && ay != 0 && az != 0) {
            int minX = sx < 0 ? px + sx + 1 : px;
            int minY = sy < 0 ? py + sy + 1 : py;
            int minZ = sz < 0 ? pz + sz + 1 : pz;
            regions.add(new PlanLitematic.Region(r, minX, minY, minZ, ax, ay, az));
            x0 = Math.min(x0, minX);
            y0 = Math.min(y0, minY);
            z0 = Math.min(z0, minZ);
            x1 = Math.max(x1, minX + ax);
            y1 = Math.max(y1, minY + ay);
            z1 = Math.max(z1, minZ + az);
         }
      }

      if (regions.isEmpty()) {
         throw new IOException("sin regiones");
      } else {
         int sx = x1 - x0;
         int sy = y1 - y0;
         int sz = z1 - z0;
         if ((long)sx * sy * sz > 2000000000L) {
            throw new IOException("demasiado grande");
         } else {
            PlanClipboard.Builder builder = new PlanClipboard.Builder(sx, sy, sz, BlockPos.f_121853_);
            BlockState air = Blocks.f_50016_.m_49966_();

            for (int i = 0; i < sx * sy * sz; i++) {
               builder.set(i, air, null);
            }

            for (PlanLitematic.Region reg : regions) {
               List<BlockState> palette = new ArrayList<>();

               for (Tag t : reg.tag.m_128437_("BlockStatePalette", 10)) {
                  palette.add(NbtUtils.m_247651_(BuiltInRegistries.f_256975_.m_255303_(), (CompoundTag)t));
               }

               if (!palette.isEmpty()) {
                  long[] longs = reg.tag.m_128467_("BlockStates");
                  int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.size() - 1));
                  long mask = (1L << bits) - 1L;
                  int volume = reg.sx * reg.sy * reg.sz;

                  for (int i = 0; i < volume; i++) {
                     long bit = (long)i * bits;
                     int idx = (int)(bit >>> 6);
                     int off = (int)(bit & 63L);
                     if (idx >= longs.length) {
                        break;
                     }

                     long v = longs[idx] >>> off;
                     if (off + bits > 64 && idx + 1 < longs.length) {
                        v |= longs[idx + 1] << 64 - off;
                     }

                     int pid = (int)(v & mask);
                     if (pid < palette.size() && !palette.get(pid).m_60795_()) {
                        int x = i % reg.sx;
                        int t = i / reg.sx;
                        int z = t % reg.sz;
                        int y = t / reg.sz;
                        int gx = reg.minX + x - x0;
                        int gy = reg.minY + y - y0;
                        int gz = reg.minZ + z - z0;
                        builder.set((gy * sz + gz) * sx + gx, palette.get(pid), null);
                     }
                  }

                  for (Tag t : reg.tag.m_128437_("TileEntities", 10)) {
                     CompoundTag te = (CompoundTag)t;
                     int gx = reg.minX + te.m_128451_("x") - x0;
                     int gy = reg.minY + te.m_128451_("y") - y0;
                     int gz = reg.minZ + te.m_128451_("z") - z0;
                     if (gx >= 0 && gy >= 0 && gz >= 0 && gx < sx && gy < sy && gz < sz) {
                        CompoundTag copy = te.m_6426_();
                        builder.setBlockEntity((gy * sz + gz) * sx + gx, copy);
                     }
                  }
               }
            }

            return builder.build();
         }
      }
   }

   private record Region(CompoundTag tag, int minX, int minY, int minZ, int sx, int sy, int sz) {
   }
}
