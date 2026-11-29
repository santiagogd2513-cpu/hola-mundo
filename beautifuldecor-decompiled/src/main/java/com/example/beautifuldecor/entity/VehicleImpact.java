package com.example.beautifuldecor.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class VehicleImpact {
   public static final ResourceKey<DamageType> RUN_OVER = ResourceKey.m_135785_(Registries.f_268580_, new ResourceLocation("beautifuldecor", "run_over"));
   public static final VehicleImpact.Profile BICYCLE = new VehicleImpact.Profile(3.0, 6.0, 0.25, 0.0);
   public static final VehicleImpact.Profile MOTORCYCLE = new VehicleImpact.Profile(26.0, 12.0, 0.8, 0.55);
   public static final VehicleImpact.Profile CAR = new VehicleImpact.Profile(34.0, 10.0, 1.0, 0.0);
   public static final VehicleImpact.Profile TRUCK = new VehicleImpact.Profile(60.0, 8.0, 0.8, 0.0);
   public static final VehicleImpact.Profile TRAIN = new VehicleImpact.Profile(500.0, 3.0, 0.25, 0.0);
   public static final VehicleImpact.Profile HELICOPTER = new VehicleImpact.Profile(150.0, 8.0, 1.0, 0.0);
   public static final VehicleImpact.Profile AIRLINER = new VehicleImpact.Profile(900.0, 8.0, 1.5, 0.0);
   public static final VehicleImpact.Profile DRONE = new VehicleImpact.Profile(6.0, 20.0, 0.6, 0.0);
   public static final VehicleImpact.Profile RC_CAR = new VehicleImpact.Profile(3.0, 15.0, 0.5, 0.0);
   private static final int COOLDOWN = 10;
   private static final Map<Entity, Long> LAST_HIT = new WeakHashMap<>();

   private VehicleImpact() {
   }

   public static void tick(Entity v, VehicleImpact.Profile p, @Nullable LivingEntity driver) {
      if (v.m_9236_() instanceof ServerLevel level && p != null) {
         Vec3 m = new Vec3(v.m_20185_() - v.f_19854_, v.m_20186_() - v.f_19855_, v.m_20189_() - v.f_19856_);
         double kmh = m.m_82553_() * 20.0 * 3.6;
         if (!(kmh < p.minKmh()) && !(kmh > 1500.0)) {
            List<AABB> boxes = new ArrayList<>();
            if (v.isMultipartEntity() && v.getParts() != null) {
               for (Entity part : v.getParts()) {
                  boxes.add(part.m_20191_());
               }
            }

            if (boxes.isEmpty()) {
               boxes.add(v.m_20191_());
            }

            double dmg = p.at100() * (kmh / 100.0) * (kmh / 100.0);
            Vec3 dir = new Vec3(m.f_82479_, 0.0, m.f_82481_);
            dir = dir.m_82556_() > 1.0E-8 ? dir.m_82541_() : Vec3.f_82478_;
            long now = level.m_46467_();

            for (AABB box : boxes) {
               AABB sweep = box.m_82377_(0.1, 0.0, 0.1).m_82369_(m);

               for (Entity e : level.m_6249_(v, sweep, x -> hittable(x, v))) {
                  if (!(e.m_20191_().f_82289_ >= box.f_82292_ - 0.15)) {
                     Long last = LAST_HIT.get(e);
                     if (last == null || now - last >= 10L) {
                        LAST_HIT.put(e, now);
                        hit(level, v, p, driver, (LivingEntity)e, kmh, dmg, dir);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean hittable(Entity e, Entity v) {
      return e instanceof LivingEntity && !(e instanceof ArmorStand) && e.m_6084_() && !e.m_5833_() && !e.m_20159_() && e.m_20201_() != v.m_20201_();
   }

   private static DamageSource source(ServerLevel level, Entity v, @Nullable LivingEntity driver) {
      return new DamageSource(level.m_9598_().m_175515_(Registries.f_268580_).m_246971_(RUN_OVER), v, driver);
   }

   private static void hit(
      ServerLevel level, Entity v, VehicleImpact.Profile p, @Nullable LivingEntity driver, LivingEntity victim, double kmh, double dmg, Vec3 dir
   ) {
      DamageSource src = source(level, v, driver);
      victim.m_6469_(src, (float)Math.max(0.5, dmg));
      if (victim.m_6084_() && dir != Vec3.f_82478_) {
         double push = p.knock() * Math.min(3.0, kmh / 60.0) * 0.6;
         victim.m_20256_(victim.m_20184_().m_82520_(dir.f_82479_ * push, 0.15 + 0.1 * Math.min(2.0, push), dir.f_82481_ * push));
         victim.f_19864_ = true;
      }

      if (p.driverShare() > 0.0 && driver != null && driver.m_6084_() && dmg > 1.0) {
         driver.m_6469_(src, (float)(dmg * p.driverShare()));
      }

      if (dmg >= 4.0) {
         level.m_6263_(
            null,
            victim.m_20185_(),
            victim.m_20186_(),
            victim.m_20189_(),
            dmg >= 12.0 ? SoundEvents.f_11908_ : SoundEvents.f_11916_,
            SoundSource.PLAYERS,
            1.0F,
            0.8F + level.f_46441_.m_188501_() * 0.3F
         );
      }
   }

   public static void rotor(Entity heli, @Nullable LivingEntity driver, double rpm, double radius, double height) {
      if (!(rpm < 0.35) && heli.m_9236_() instanceof ServerLevel level) {
         AABB var16 = new AABB(
            heli.m_20185_() - radius,
            heli.m_20186_() + height,
            heli.m_20189_() - radius,
            heli.m_20185_() + radius,
            heli.m_20186_() + height + 0.4,
            heli.m_20189_() + radius
         );
         long now = level.m_46467_();

         for (Entity e : level.m_6249_(heli, var16, x -> hittable(x, heli))) {
            Long last = LAST_HIT.get(e);
            if (last == null || now - last >= 10L) {
               LAST_HIT.put(e, now);
               LivingEntity victim = (LivingEntity)e;
               victim.m_6469_(source(level, heli, driver), (float)(30.0 * Mth.m_14008_(rpm, 0.0, 1.0)));
               level.m_6263_(null, victim.m_20185_(), victim.m_20186_(), victim.m_20189_(), SoundEvents.f_12313_, SoundSource.PLAYERS, 1.0F, 0.7F);
            }
         }
      }
   }

   public record Profile(double at100, double minKmh, double knock, double driverShare) {
   }
}
