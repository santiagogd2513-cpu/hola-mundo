package com.example.beautifuldecor.plan;

import io.netty.buffer.Unpooled;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.loading.FMLPaths;

public final class PlanStorage {
   public static final int FORMAT = 1;
   private static final int MAX_LIST = 150;
   private static final Map<String, Object[]> CACHE = new HashMap<>();

   private PlanStorage() {
   }

   private static File dir(int which) {
      File base = FMLPaths.GAMEDIR.get().toFile();
      File d = new File(base, which == 0 ? "bdplans" : "schematics");
      if (which == 0 && !d.exists()) {
         d.mkdirs();
      }

      return d;
   }

   @Nullable
   private static File resolve(String id) {
      int slash = id.indexOf(47);
      if (slash != 1) {
         return null;
      } else {
         String name = id.substring(2);
         if (!name.contains("/") && !name.contains("\\") && !name.contains("..") && !name.isEmpty()) {
            int which = id.charAt(0) == '1' ? 1 : (id.charAt(0) == '0' ? 0 : -1);
            if (which < 0) {
               return null;
            } else {
               File f = new File(dir(which), name);
               return f.isFile() ? f : null;
            }
         } else {
            return null;
         }
      }
   }

   public static String safeName(String name) {
      String s = name.trim().replaceAll("[^\\p{L}\\p{N} _.-]", "").replaceAll("\\s+", " ");
      if (s.isEmpty()) {
         s = "plano";
      }

      if (s.length() > 40) {
         s = s.substring(0, 40).trim();
      }

      return s;
   }

   public static String save(String name, String description, String author, PlanClipboard clip) throws IOException {
      String file = safeName(name) + ".bdplan";
      CompoundTag root = new CompoundTag();
      root.m_128405_("Format", 1);
      root.m_128359_("Name", name.trim().isEmpty() ? "plano" : name.trim());
      root.m_128359_("Description", description);
      root.m_128359_("Author", author);
      root.m_128356_("Created", System.currentTimeMillis());
      root.m_128405_("SizeX", clip.sx);
      root.m_128405_("SizeY", clip.sy);
      root.m_128405_("SizeZ", clip.sz);
      root.m_128405_("OffsetX", clip.offset.m_123341_());
      root.m_128405_("OffsetY", clip.offset.m_123342_());
      root.m_128405_("OffsetZ", clip.offset.m_123343_());
      ListTag palette = new ListTag();

      for (BlockState s : clip.palette) {
         palette.add(NbtUtils.m_129202_(s));
      }

      root.m_128365_("Palette", palette);
      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

      for (int id : clip.ids) {
         buf.m_130130_(id);
      }

      byte[] ids = new byte[buf.readableBytes()];
      buf.readBytes(ids);
      buf.release();
      root.m_128382_("Blocks", ids);
      ListTag bes = new ListTag();

      for (Map.Entry<Integer, CompoundTag> e : clip.blockEntities.entrySet()) {
         CompoundTag c = new CompoundTag();
         c.m_128405_("I", e.getKey());
         c.m_128365_("T", (Tag)e.getValue());
         bes.add(c);
      }

      root.m_128365_("BlockEntities", bes);
      ListTag ents = new ListTag();

      for (CompoundTag e : clip.entities) {
         ents.add(e);
      }

      root.m_128365_("Entities", ents);
      File out = new File(dir(0), file);
      NbtIo.m_128944_(root, out);
      CACHE.remove(out.getAbsolutePath());
      return file;
   }

   public static PlanClipboard load(String id) throws IOException {
      File f = resolve(id);
      if (f == null) {
         throw new IOException("no existe " + id);
      } else if (f.getName().toLowerCase(Locale.ROOT).endsWith(".litematic")) {
         return PlanLitematic.read(f);
      } else {
         CompoundTag root = NbtIo.m_128937_(f);
         int sx = root.m_128451_("SizeX");
         int sy = root.m_128451_("SizeY");
         int sz = root.m_128451_("SizeZ");
         if (sx > 0 && sy > 0 && sz > 0 && (long)sx * sy * sz <= 2000000000L) {
            List<BlockState> palette = new ArrayList<>();

            for (Tag t : root.m_128437_("Palette", 10)) {
               palette.add(NbtUtils.m_247651_(BuiltInRegistries.f_256975_.m_255303_(), (CompoundTag)t));
            }

            if (palette.isEmpty()) {
               throw new IOException("sin paleta");
            } else {
               FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(root.m_128463_("Blocks")));
               int[] ids = new int[sx * sy * sz];

               for (int i = 0; i < ids.length; i++) {
                  int v = buf.m_130242_();
                  ids[i] = v >= 0 && v < palette.size() ? v : 0;
               }

               Map<Integer, CompoundTag> bes = new HashMap<>();

               for (Tag t : root.m_128437_("BlockEntities", 10)) {
                  CompoundTag c = (CompoundTag)t;
                  bes.put(c.m_128451_("I"), c.m_128469_("T"));
               }

               List<CompoundTag> ents = new ArrayList<>();

               for (Tag t : root.m_128437_("Entities", 10)) {
                  ents.add((CompoundTag)t);
               }

               return new PlanClipboard(sx, sy, sz, BlockPos.f_121853_, palette, ids, bes, ents);
            }
         } else {
            throw new IOException("tamaño inválido");
         }
      }
   }

   public static boolean delete(String id) {
      File f = resolve(id);
      if (f != null && f.getName().toLowerCase(Locale.ROOT).endsWith(".bdplan")) {
         CACHE.remove(f.getAbsolutePath());
         return f.delete();
      } else {
         return false;
      }
   }

   public static List<PlanStorage.Entry> list() {
      List<PlanStorage.Entry> out = new ArrayList<>();

      for (int which = 0; which < 2; which++) {
         File[] files = dir(which).listFiles((d, n) -> {
            String l = n.toLowerCase(Locale.ROOT);
            return l.endsWith(".bdplan") || l.endsWith(".litematic");
         });
         if (files != null) {
            Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());

            for (File f : files) {
               if (out.size() >= 150) {
                  return out;
               }

               PlanStorage.Entry e = entryOf(which + "/" + f.getName(), f);
               if (e != null) {
                  out.add(e);
               }
            }
         }
      }

      return out;
   }

   @Nullable
   private static PlanStorage.Entry entryOf(String id, File f) {
      String key = f.getAbsolutePath();
      Object[] cached = CACHE.get(key);
      if (cached != null && (Long)cached[0] == f.lastModified()) {
         return (PlanStorage.Entry)cached[1];
      } else {
         PlanStorage.Entry e = null;

         try {
            CompoundTag root = NbtIo.m_128937_(f);
            if (f.getName().toLowerCase(Locale.ROOT).endsWith(".litematic")) {
               CompoundTag meta = root.m_128469_("Metadata");
               CompoundTag size = meta.m_128469_("EnclosingSize");
               String name = meta.m_128461_("Name");
               e = new PlanStorage.Entry(
                  id,
                  name.isEmpty() ? f.getName() : name,
                  meta.m_128461_("Description"),
                  true,
                  Math.abs(size.m_128451_("x")),
                  Math.abs(size.m_128451_("y")),
                  Math.abs(size.m_128451_("z"))
               );
            } else {
               e = new PlanStorage.Entry(
                  id, root.m_128461_("Name"), root.m_128461_("Description"), false, root.m_128451_("SizeX"), root.m_128451_("SizeY"), root.m_128451_("SizeZ")
               );
            }
         } catch (RuntimeException | IOException var9) {
         }

         CACHE.put(key, new Object[]{f.lastModified(), e});
         return e;
      }
   }

   public record Entry(String id, String name, String description, boolean litematic, int sx, int sy, int sz) {
   }
}
