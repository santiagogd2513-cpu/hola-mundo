package com.example.beautifuldecor.entity;

import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;

public final class TrainDerail {
   public static final Key<BooleanValue> RULE = GameRules.register("bdTrainDerail", Category.MISC, BooleanValue.create(true));
   static final double LIMIT_G = 1.9;
   static final double MIN_SPEED = 0.3;
   static final int TICKS = 4;
   static final double SLIDE_FRICTION = 0.95;
   static final double HALF_WIDTH = 1.5;

   private TrainDerail() {
   }

   public static void init() {
   }

   public static boolean enabled(Level level) {
      return level.getGameRules().getBoolean(RULE);
   }

   public static double limit(double hullTop) {
      return 0.320625 / Math.max(2.5, hullTop);
   }
}
