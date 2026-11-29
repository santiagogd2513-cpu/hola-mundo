package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.PaintableVehicle;
import com.example.beautifuldecor.entity.VehiclePaint;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

public final class VehiclePaintTextures {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int MAX_TEXTURES = 48;
   private static final Map<VehiclePaint.Kind, VehiclePaintTextures.Layers> LAYERS = new EnumMap<>(VehiclePaint.Kind.class);
   private static final Set<VehiclePaint.Kind> BROKEN = EnumSet.noneOf(VehiclePaint.Kind.class);
   private static final LinkedHashMap<String, ResourceLocation> CACHE = new LinkedHashMap<>(32, 0.75F, true);
   private static int counter;

   private VehiclePaintTextures() {
   }

   public static ResourceLocation textureFor(PaintableVehicle vehicle, ResourceLocation original) {
      VehiclePaint.Kind kind = vehicle.paintKind();
      int[] colors = VehiclePaint.colors(vehicle);
      boolean custom = false;

      for (int ch = 0; ch < 17; ch++) {
         if (kind.has(ch) && colors[ch] != kind.reference(ch)) {
            custom = true;
         }
      }

      if (custom && !BROKEN.contains(kind)) {
         StringBuilder keyBuilder = new StringBuilder(kind.name());

         for (int chx = 0; chx < 17; chx++) {
            keyBuilder.append(':').append(colors[chx]);
         }

         String key = keyBuilder.toString();
         ResourceLocation id = CACHE.get(key);
         if (id != null) {
            return id;
         } else {
            id = build(kind, colors, key);
            return id != null ? id : original;
         }
      } else {
         return original;
      }
   }

   private static ResourceLocation build(VehiclePaint.Kind kind, int[] colors, String key) {
      try {
         VehiclePaintTextures.Layers layers = LAYERS.get(kind);
         if (layers == null) {
            layers = load(kind);
            LAYERS.put(kind, layers);
         }

         int[] ref = new int[17];

         for (int ch = 0; ch < ref.length; ch++) {
            ref[ch] = kind.reference(ch);
         }

         int[] pixels = PaintMath.recolor(layers.base(), layers.mask(), layers.regions(), ref, colors);
         NativeImage image = new NativeImage(Format.RGBA, layers.width(), layers.height(), false);

         for (int y = 0; y < layers.height(); y++) {
            for (int x = 0; x < layers.width(); x++) {
               image.setPixelRGBA(x, y, pixels[y * layers.width() + x]);
            }
         }

         DynamicTexture texture = new DynamicTexture(image);
         ResourceLocation id = ResourceLocation.fromNamespaceAndPath("beautifuldecor", "vehicle_paint/" + kind.texture() + "_" + counter++);
         Minecraft.getInstance().getTextureManager().register(id, texture);
         CACHE.put(key, id);
         evict();
         return id;
      } catch (Throwable e) {
         BROKEN.add(kind);
         LOGGER.error("[BeautifulDecor] No se pudo repintar el vehículo {}: {}", kind, e.toString());
         return null;
      }
   }

   private static VehiclePaintTextures.Layers load(VehiclePaint.Kind kind) throws IOException {
      ResourceManager manager = Minecraft.getInstance().getResourceManager();
      int[][] base = read(manager, "textures/entity/" + kind.texture() + ".png");
      int[][] mask = read(manager, "textures/entity/" + kind.texture() + "_paint.png");
      if (base[0][0] == mask[0][0] && base[0][1] == mask[0][1]) {
         int[] regions = null;
         if (manager.getResource(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "textures/entity/" + kind.texture() + "_regions.png")).isPresent()) {
            int[][] extra = read(manager, "textures/entity/" + kind.texture() + "_regions.png");
            if (extra[0][0] != base[0][0] || extra[0][1] != base[0][1]) {
               throw new IOException("la máscara de otros de " + kind.texture() + " no mide lo mismo que la textura");
            }

            regions = extra[1];
         }

         return new VehiclePaintTextures.Layers(base[0][0], base[0][1], base[1], mask[1], regions);
      } else {
         throw new IOException("la máscara de " + kind.texture() + " no mide lo mismo que la textura");
      }
   }

   private static int[][] read(ResourceManager manager, String path) throws IOException {
      ResourceLocation location = ResourceLocation.fromNamespaceAndPath("beautifuldecor", path);
      Optional<Resource> resource = manager.getResource(location);
      if (resource.isEmpty()) {
         throw new IOException("falta " + location);
      } else {
         int[][] var15;
         try (InputStream in = resource.get().open()) {
            NativeImage image = NativeImage.read(Format.RGBA, in);

            try {
               int w = image.getWidth();
               int h = image.getHeight();
               int[] pixels = new int[w * h];

               for (int y = 0; y < h; y++) {
                  for (int x = 0; x < w; x++) {
                     pixels[y * w + x] = image.getPixelRGBA(x, y);
                  }
               }

               var15 = new int[][]{{w, h}, pixels};
            } catch (Throwable e) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable ex) {
                     e.addSuppressed(ex);
                  }
               }

               throw e;
            }

            if (image != null) {
               image.close();
            }
         }

         return var15;
      }
   }

   private static void evict() {
      Iterator<Entry<String, ResourceLocation>> it = CACHE.entrySet().iterator();

      while (CACHE.size() > 48 && it.hasNext()) {
         Entry<String, ResourceLocation> eldest = it.next();
         Minecraft.getInstance().getTextureManager().release(eldest.getValue());
         it.remove();
      }
   }

   public static void reset() {
      for (ResourceLocation id : CACHE.values()) {
         Minecraft.getInstance().getTextureManager().release(id);
      }

      CACHE.clear();
      LAYERS.clear();
      BROKEN.clear();
   }

   private record Layers(int width, int height, int[] base, int[] mask, int[] regions) {
   }
}
