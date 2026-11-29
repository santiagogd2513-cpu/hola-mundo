package com.example.beautifuldecor.ad;

import java.util.List;

public final class AdBrands {
   public static final List<String> BRANDS = List.of(
      "hs",
      "furd",
      "amazoom",
      "lamborgonzo",
      "boing",
      "bugerati",
      "bugotti",
      "rojotoro",
      "burguerreino",
      "polisia",
      "aguacero",
      "hsnews",
      "loteria",
      "spotifly",
      "kokakolosal",
      "colaazulon",
      "nintendicambio",
      "guii",
      "xbocs360",
      "xbocsuno",
      "xbocsserie"
   );
   public static final long POSTER_MILLIS = 7000L;

   private AdBrands() {
   }

   public static int count() {
      return BRANDS.size();
   }

   public static String brand(int index) {
      return BRANDS.get(Math.floorMod(index, BRANDS.size()));
   }

   public static int next(int index) {
      return Math.floorMod(index + 1, BRANDS.size());
   }

   public static int startIndex(int x, int y, int z) {
      long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
      h ^= h >>> 17;
      return (int)Math.floorMod(h, (long)BRANDS.size());
   }

   public static int posterIndex(int start, long millis) {
      return Math.floorMod(start + (int)Math.floorMod(millis / 7000L, (long)BRANDS.size()), BRANDS.size());
   }

   public static String videoPath(String brand) {
      return "ads/" + brand + ".mp4";
   }

   public static String posterPath(String brand) {
      return "textures/ads/poster_" + brand + ".png";
   }
}
