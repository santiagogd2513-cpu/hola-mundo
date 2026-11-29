package com.example.beautifuldecor.client;

import com.example.beautifuldecor.radio.RadioStations;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

public final class RadioFavorites {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final String FILE = "beautifuldecor-radio.txt";
   private static List<RadioStations.Station> cache;

   private RadioFavorites() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("beautifuldecor-radio.txt");
   }

   public static synchronized List<RadioStations.Station> list() {
      if (cache == null) {
         List<String> lines = List.of();

         try {
            Path f = file();
            if (Files.exists(f)) {
               lines = Files.readAllLines(f, StandardCharsets.UTF_8);
            }
         } catch (RuntimeException | IOException var2) {
            LOGGER.warn("[BeautifulDecor] radio: no se pudieron leer las emisoras propias", var2);
         }

         cache = new ArrayList<>(RadioStations.parseCustom(lines));
      }

      return List.copyOf(cache);
   }

   public static synchronized boolean add(String name, String url) {
      list();
      if (!RadioStations.containsUrl(cache, url) && cache.size() < 30) {
         String clean = RadioStations.cleanName(name);
         cache.add(new RadioStations.Station(clean.isEmpty() ? RadioStations.nameFromUrl(url) : clean, url, ""));
         save();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void remove(String url) {
      list();
      if (cache.removeIf(s -> s.url().equalsIgnoreCase(url))) {
         save();
      }
   }

   private static void save() {
      try {
         Files.createDirectories(file().getParent());
         Files.write(file(), RadioStations.formatCustom(cache), StandardCharsets.UTF_8);
      } catch (RuntimeException | IOException var1) {
         LOGGER.warn("[BeautifulDecor] radio: no se pudieron guardar las emisoras propias", var1);
      }
   }
}
