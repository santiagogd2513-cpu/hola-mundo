package com.example.beautifuldecor.entity;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;

public final class FuelSystem {
   public static final Key<BooleanValue> RULE = GameRules.m_46189_("bdFuel", Category.MISC, BooleanValue.m_46250_(true));
   static final double IDLE = 0.12;
   static final double LOW = 0.1;
   private static final Map<Entity, double[]> ACC = new WeakHashMap<>();

   private FuelSystem() {
   }

   public static void init() {
   }

   public static void tick(Entity e, FuelVehicle v, double load, double massFactor) {
      FuelVehicle.Spec s = v.fuelSpec();
      if (s != null && e.m_9236_() instanceof ServerLevel sl) {
         if (!sl.m_46469_().m_46207_(RULE)) {
            if (v.fuelRaw() != s.capacity()) {
               v.setFuelRaw(s.capacity());
            }
         } else {
            Entity driver = e.m_6688_();
            if (driver != null) {
               double full = s.capacity() / (s.minutesFull() * 1200.0);
               double rate = full * (0.12 + 0.88 * Math.pow(Mth.m_14008_(load, 0.0, 1.0), 1.5)) * massFactor;
               double[] acc = ACC.computeIfAbsent(e, k -> new double[1]);
               acc[0] += rate;
               int whole = (int)acc[0];
               if (whole > 0) {
                  acc[0] -= whole;
                  int before = v.fuel();
                  int after = Math.max(0, before - whole);
                  v.setFuel(after);
                  if (driver instanceof ServerPlayer sp) {
                     if (before > 0 && after == 0) {
                        sp.m_5661_(Component.m_237115_("hud.beautifuldecor.fuel_empty"), true);
                     } else if (before > s.capacity() * 0.1 && after <= s.capacity() * 0.1 && after > 0) {
                        sp.m_5661_(Component.m_237115_("hud.beautifuldecor.fuel_low"), true);
                     }
                  }
               }
            }
         }
      }
   }
}
