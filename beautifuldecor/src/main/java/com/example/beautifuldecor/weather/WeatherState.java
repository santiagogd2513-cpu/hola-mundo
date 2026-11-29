package com.example.beautifuldecor.weather;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

public final class WeatherState {
   public static final int HAIL_NONE = 0;
   public static final int HAIL_SOFT = 1;
   public static final int HAIL_MEDIUM = 2;
   public static final int HAIL_STORM = 3;
   private boolean cloudy;
   private int hailLevel;
   private float windDeg;
   private long frontEndsAtTick = -1L;
   private long frontTotalTicks = 1L;
   private boolean pendingThunder;
   private int pendingHail = 0;
   private boolean naturalHailRolled;
   private static final Map<ResourceKey<Level>, WeatherState> SERVER = new HashMap<>();
   private static boolean clientCloudy;
   private static int clientHailLevel;
   private static float clientWindDeg;
   private static long clientFrontEndsAtTick = -1L;
   private static long clientFrontTotalTicks = 1L;

   public boolean cloudy() {
      return this.cloudy;
   }

   public int hailLevel() {
      return this.hailLevel;
   }

   public static WeatherState server(Level level) {
      return SERVER.computeIfAbsent(level.dimension(), k -> new WeatherState());
   }

   public static void setServer(Level level, boolean cloudy, int hailLevel) {
      WeatherState s = server(level);
      s.cloudy = cloudy;
      s.hailLevel = hailLevel;
   }

   public static void resetServer() {
      SERVER.clear();
   }

   public static Map<ResourceKey<Level>, WeatherState> serverStates() {
      return SERVER;
   }

   public void startFront(Level level, float windDeg, long durationTicks) {
      this.windDeg = windDeg;
      this.frontEndsAtTick = level.getGameTime() + durationTicks;
      this.frontTotalTicks = Math.max(1L, durationTicks);
   }

   public void clearFront() {
      this.frontEndsAtTick = -1L;
   }

   public boolean frontActive(Level level) {
      return this.frontEndsAtTick >= 0L && level.getGameTime() < this.frontEndsAtTick;
   }

   public boolean frontDue(Level level) {
      return this.frontEndsAtTick >= 0L && level.getGameTime() >= this.frontEndsAtTick;
   }

   public long frontEndsAtTick() {
      return this.frontEndsAtTick;
   }

   public long frontTotalTicks() {
      return this.frontTotalTicks;
   }

   public float windDeg() {
      return this.windDeg;
   }

   public void setPending(boolean thunder, int hail) {
      this.pendingThunder = thunder;
      this.pendingHail = hail;
   }

   public boolean pendingThunder() {
      return this.pendingThunder;
   }

   public int pendingHail() {
      return this.pendingHail;
   }

   public boolean naturalHailRolled() {
      return this.naturalHailRolled;
   }

   public void setNaturalHailRolled(boolean rolled) {
      this.naturalHailRolled = rolled;
   }

   public float frontProgress(Level level) {
      if (this.frontEndsAtTick < 0L) {
         return 1.0F;
      } else {
         long remaining = this.frontEndsAtTick - level.getGameTime();
         return Mth.clamp(1.0F - (float)remaining / (float)this.frontTotalTicks, 0.0F, 1.0F);
      }
   }

   public static void setClient(boolean cloudy, int hailLevel) {
      clientCloudy = cloudy;
      clientHailLevel = hailLevel;
   }

   public static void setClientFront(float windDeg, long ticksFromNow, long totalTicks, long nowTick) {
      clientWindDeg = windDeg;
      clientFrontEndsAtTick = ticksFromNow < 0L ? -1L : nowTick + ticksFromNow;
      clientFrontTotalTicks = Math.max(1L, totalTicks);
   }

   public static boolean isCloudyClient() {
      return clientCloudy;
   }

   public static int hailLevelClient() {
      return clientHailLevel;
   }

   public static boolean frontActiveClient(long nowTick) {
      return clientFrontEndsAtTick >= 0L && nowTick < clientFrontEndsAtTick;
   }

   public static float windDegClient() {
      return clientWindDeg;
   }

   public static float frontProgressClient(long nowTick) {
      if (clientFrontEndsAtTick < 0L) {
         return 1.0F;
      } else {
         long remaining = clientFrontEndsAtTick - nowTick;
         return Mth.clamp(1.0F - (float)remaining / (float)clientFrontTotalTicks, 0.0F, 1.0F);
      }
   }

   public static double grip(Level level, boolean cloudyFlag, int hail) {
      float rain = level.getRainLevel(1.0F);
      double g = 1.0 - 0.35 * rain;
      if (hail == 1) {
         g *= 0.92;
      } else if (hail == 2) {
         g *= 0.8;
      } else if (hail == 3) {
         g *= 0.62;
      }

      return Math.max(0.35, g);
   }

   private WeatherState() {
   }
}
