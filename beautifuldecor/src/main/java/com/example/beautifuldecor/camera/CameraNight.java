package com.example.beautifuldecor.camera;

public final class CameraNight {
   public static final long NIGHT_START = 12000L;
   public static final long NIGHT_END = 23500L;
   public static final int DARK_NIGHT = 11;
   public static final int DARK_DAY = 6;
   public static final int HYSTERESIS = 2;

   private CameraNight() {
   }

   public static boolean isNightTime(long dayTime) {
      long t = (dayTime % 24000L + 24000L) % 24000L;
      return t >= 12000L && t < 23500L;
   }

   public static boolean next(boolean on, int brightness, long dayTime) {
      int limit = isNightTime(dayTime) ? 11 : 6;
      return on ? brightness <= limit + 2 : brightness <= limit;
   }
}
