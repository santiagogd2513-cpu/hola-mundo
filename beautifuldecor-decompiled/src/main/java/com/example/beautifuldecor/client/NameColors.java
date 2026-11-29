package com.example.beautifuldecor.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class NameColors {
   private static Map<UUID, Integer> colors = new HashMap<>();

   private NameColors() {
   }

   public static void setAll(Map<UUID, Integer> map) {
      colors = new HashMap<>(map);
   }

   public static int colorOf(UUID uuid, int fallback) {
      return colors.getOrDefault(uuid, fallback);
   }

   public static void reset() {
      colors = new HashMap<>();
   }
}
