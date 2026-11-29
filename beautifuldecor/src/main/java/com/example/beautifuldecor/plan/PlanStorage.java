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
      root.putInt("Format", 1);
      root.putString("Name", name.trim().isEmpty() ? "plano" : name.trim());
      root.putString("Description", description);
      root.putString("Author", author);
      root.putLong("Created", System.currentTimeMillis());
      root.putInt("SizeX", clip.sx);
      root.putInt("SizeY", clip.sy);
      root.putInt("SizeZ", clip.sz);
      root.putInt("OffsetX", clip.offset.getX());
      root.putInt("OffsetY", clip.offset.getY());
      root.putInt("OffsetZ", clip.offset.getZ());
      ListTag palette = new ListTag();

      for (BlockState s : clip.palette) {
         palette.add(NbtUtils.writeBlockState(s));
      }

      root.put("Palette", palette);
      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

      for (int id : clip.ids) {
         buf.writeVarInt(id);
      }

      byte[] ids = new byte[buf.readableBytes()];
      buf.readBytes(ids);
      buf.release();
      root.putByteArray("Blocks", ids);
      ListTag bes = new ListTag();

      for (Map.Entry<Integer, CompoundTag> e : clip.blockEntities.entrySet()) {
         CompoundTag c = new CompoundTag();
         c.putInt("I", e.getKey());
         c.put("T", (Tag)e.getValue());
         bes.add(c);
      }

      root.put("BlockEntities", bes);
      ListTag ents = new ListTag();

      for (CompoundTag e : clip.entities) {
         ents.add(e);
      }

      root.put("Entities", ents);
      File out = new File(dir(0), file);
      NbtIo.writeCompressed(root, out);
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
         CompoundTag root = NbtIo.readCompressed(f);
         int sx = root.getInt("SizeX");
         int sy = root.getInt("SizeY");
         int sz = root.getInt("SizeZ");
         if (sx > 0 && sy > 0 && sz > 0 && (long)sx * sy * sz <= 2000000000L) {
            List<BlockState> palette = new ArrayList<>();

            for (Tag t : root.getList("Palette", 10)) {
               palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag)t));
            }

            if (palette.isEmpty()) {
               throw new IOException("sin paleta");
            } else {
               FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(root.getByteArray("Blocks")));
               int[] ids = new int[sx * sy * sz];

               for (int i = 0; i < ids.length; i++) {
                  int v = buf.readVarInt();
                  ids[i] = v >= 0 && v < palette.size() ? v : 0;
               }

               Map<Integer, CompoundTag> bes = new HashMap<>();

               for (Tag t : root.getList("BlockEntities", 10)) {
                  CompoundTag c = (CompoundTag)t;
                  bes.put(c.getInt("I"), c.getCompound("T"));
               }

               List<CompoundTag> ents = new ArrayList<>();

               for (Tag t : root.getList("Entities", 10)) {
                  ents.add((CompoundTag)t);
               }

               return new PlanClipboard(sx, sy, sz, BlockPos.ZERO, palette, ids, bes, ents);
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
            CompoundTag root = NbtIo.readCompressed(f);
            if (f.getName().toLowerCase(Locale.ROOT).endsWith(".litematic")) {
               CompoundTag meta = root.getCompound("Metadata");
               CompoundTag size = meta.getCompound("EnclosingSize");
               String name = meta.getString("Name");
               e = new PlanStorage.Entry(
                  id,
                  name.isEmpty() ? f.getName() : name,
                  meta.getString("Description"),
                  true,
                  Math.abs(size.getInt("x")),
                  Math.abs(size.getInt("y")),
                  Math.abs(size.getInt("z"))
               );
            } else {
               e = new PlanStorage.Entry(
                  id, root.getString("Name"), root.getString("Description"), false, root.getInt("SizeX"), root.getInt("SizeY"), root.getInt("SizeZ")
               );
            }
         } catch (RuntimeException | IOException ignored) {
         }

         CACHE.put(key, new Object[]{f.lastModified(), e});
         return e;
      }
   }

   public record Entry(String id, String name, String description, boolean litematic, int sx, int sy, int sz) {
   }
}
