package com.example.beautifuldecor.client;

import com.example.beautifuldecor.network.NewsPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class NewsClient {
   private static boolean raining;
   private static boolean thundering;
   private static int rainTime = -1;
   private static List<Component> headlines = new ArrayList<>();
   private static int version;

   private NewsClient() {
   }

   public static void update(NewsPacket packet) {
      String before = headlines.isEmpty() ? "" : headlines.get(headlines.size() - 1).getString();
      raining = packet.raining;
      thundering = packet.thundering;
      rainTime = packet.rainTime;
      headlines = new ArrayList<>(packet.headlines);
      String after = headlines.isEmpty() ? "" : headlines.get(headlines.size() - 1).getString();
      if (!after.equals(before)) {
         version++;
      }
   }

   public static void reset() {
      headlines = new ArrayList<>();
      raining = false;
      thundering = false;
      rainTime = -1;
      version = 0;
   }

   public static int version() {
      return version;
   }

   public static List<Component> headlines() {
      return headlines.isEmpty() ? List.of(Component.translatable("news.empty")) : headlines;
   }

   public static boolean isRaining() {
      return raining;
   }

   public static boolean isThundering() {
      return thundering;
   }

   public static Component weather() {
      int minutes = Math.max(1, rainTime / 1200);
      if (thundering) {
         return Component.translatable("news.weather.storm");
      } else if (raining) {
         return Component.translatable("news.weather.rain", new Object[]{minutes});
      } else {
         return rainTime > 0 && rainTime < 24000
            ? Component.translatable("news.weather.rain_soon", new Object[]{minutes})
            : Component.translatable("news.weather.clear");
      }
   }

   public static String clock() {
      Minecraft mc = Minecraft.getInstance();
      long t = mc.level == null ? 0L : (mc.level.getDayTime() + 6000L) % 24000L;
      return String.format("%02d:%02d", t / 1000L, t % 1000L * 60L / 1000L);
   }
}
