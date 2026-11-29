package com.example.beautifuldecor.entity;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class CraneOps {
   public static final double REACH = 14.0;
   public static final int RAIL_RADIUS = 8;
   private static final double KG_PER_TICK = 40.0;
   private static final int MIN_TICKS = 60;
   private static final int MAX_TICKS = 2400;
   private static final double LIFT = 2.4;

   private CraneOps() {
   }

   public static int duration(double massKg) {
      return (int)Mth.m_14008_(massKg / 40.0, 60.0, 2400.0);
   }

   private static void say(@Nullable Player player, String key, Object... args) {
      if (player instanceof ServerPlayer sp) {
         sp.m_5661_(Component.m_237110_("message.beautifuldecor.crane." + key, args), true);
      }
   }

   private static boolean held(Entity e) {
      return e instanceof VehicleEntity v && v.craneHold || e instanceof TrainCarEntity c && c.craneHold;
   }

   private static void hold(Entity e, boolean on) {
      if (e instanceof VehicleEntity v) {
         v.craneHold = on;
      } else if (e instanceof TrainCarEntity c) {
         c.craneHold = on;
      }
   }

   public static boolean isTarget(PickupEntity crane, Entity e) {
      return e != crane && (e instanceof VehicleEntity || e instanceof TrainCarEntity);
   }

   public static void start(PickupEntity crane, Entity target, @Nullable Player operator) {
      if (crane.m_9236_() instanceof ServerLevel) {
         if (crane.craneJob != null) {
            say(operator, "busy");
         } else if (held(target)) {
            say(operator, "target_busy");
         } else {
            double dist = Math.hypot(target.m_20185_() - crane.m_20185_(), target.m_20189_() - crane.m_20189_());
            if (!(dist > 14.0) && !(Math.abs(target.m_20186_() - crane.m_20186_()) > 8.0)) {
               UUID op = operator == null ? null : operator.m_20148_();
               if (target instanceof TrainCarEntity car) {
                  if (!car.isDerailed()) {
                     say(operator, "train_on_rails");
                  } else if (!car.canReRail(8)) {
                     say(operator, "no_rail", 8);
                  } else {
                     begin(crane, new CraneOps.Job(CraneOps.Kind.RERAIL, car, op, duration(car.totalMassKg())), target, operator);
                  }
               } else if (target instanceof VehicleEntity v) {
                  if (v.isCarried()) {
                     say(operator, "target_busy");
                  } else if (v.isRolled()) {
                     begin(crane, new CraneOps.Job(CraneOps.Kind.STRAIGHTEN, v, op, duration(v.totalMassKg())), target, operator);
                  } else if (v.m_20160_()) {
                     say(operator, "occupied");
                  } else {
                     begin(crane, new CraneOps.Job(CraneOps.Kind.TOW, v, op, 0), target, operator);
                  }
               } else {
                  say(operator, "invalid");
               }
            } else {
               say(operator, "too_far", 14);
            }
         }
      }
   }

   private static void begin(PickupEntity crane, CraneOps.Job job, Entity target, @Nullable Player operator) {
      crane.craneJob = job;
      hold(target, true);
      ServerLevel sl = (ServerLevel)crane.m_9236_();
      sl.m_6263_(null, crane.m_20185_(), crane.m_20186_(), crane.m_20189_(), SoundEvents.f_11745_, SoundSource.NEUTRAL, 1.0F, 0.7F);
      if (job.kind == CraneOps.Kind.TOW) {
         say(operator, "tow_start");
      } else {
         say(operator, job.kind == CraneOps.Kind.RERAIL ? "rerail_start" : "straighten_start", job.total / 20);
      }
   }

   public static void release(PickupEntity crane) {
      CraneOps.Job job = crane.craneJob;
      crane.craneJob = null;
      if (job != null && crane.m_9236_() instanceof ServerLevel sl) {
         Entity target = sl.m_8791_(job.target);
         if (target != null) {
            hold(target, false);
            if (job.kind != CraneOps.Kind.TOW) {
               target.m_6034_(job.bx, job.by, job.bz);
            } else {
               sl.m_6263_(null, target.m_20185_(), target.m_20186_(), target.m_20189_(), SoundEvents.f_11794_, SoundSource.NEUTRAL, 1.0F, 0.8F);
            }
         }
      }
   }

   public static void tick(PickupEntity crane) {
      CraneOps.Job job = crane.craneJob;
      if (job != null && crane.m_9236_() instanceof ServerLevel sl) {
         Entity var13 = sl.m_8791_(job.target);
         Player operator = job.operator == null ? null : sl.m_46003_(job.operator);
         if (var13 == null || var13.m_213877_() || !crane.isCrane()) {
            release(crane);
         } else if (job.kind == CraneOps.Kind.TOW) {
            towTick(crane, var13, sl);
         } else {
            double dist = Math.hypot(job.bx - crane.m_20185_(), job.bz - crane.m_20189_());
            if (dist > 17.0) {
               release(crane);
               say(operator, "moved");
            } else {
               job.ticks++;
               double progress = Math.min(1.0, (double)job.ticks / job.total);
               double lift = Math.sin(progress * 3.141592653589793) * 2.4;
               var13.m_6034_(job.bx, job.by + lift, job.bz);
               if (job.ticks % 20 == 1) {
                  sl.m_6263_(
                     null, var13.m_20185_(), var13.m_20186_(), var13.m_20189_(), SoundEvents.f_12312_, SoundSource.NEUTRAL, 0.5F, 0.6F + (float)progress * 0.4F
                  );
               }

               if (job.ticks % 4 == 0) {
                  sl.m_8767_(ParticleTypes.f_175830_, var13.m_20185_(), var13.m_20186_() + 0.3, var13.m_20189_(), 2, 0.9, 0.2, 0.9, 0.02);
               }

               if (!job.turned && progress >= 0.5) {
                  job.turned = true;
                  if (var13 instanceof VehicleEntity v) {
                     v.rightUp();
                  } else if (var13 instanceof TrainCarEntity c) {
                     c.craneRightUp();
                  }
               }

               if (job.ticks % 10 == 0 && operator != null) {
                  say(operator, "progress", (int)(progress * 100.0));
               }

               if (job.ticks >= job.total) {
                  finish(crane, job, var13, sl, operator);
               }
            }
         }
      }
   }

   private static void finish(PickupEntity crane, CraneOps.Job job, Entity target, ServerLevel sl, @Nullable Player operator) {
      crane.craneJob = null;
      target.m_6034_(job.bx, job.by, job.bz);
      hold(target, false);
      boolean ok = true;
      if (target instanceof TrainCarEntity car) {
         ok = car.reRail(8);
      }

      sl.m_6263_(null, target.m_20185_(), target.m_20186_(), target.m_20189_(), SoundEvents.f_11671_, SoundSource.NEUTRAL, 1.0F, 0.6F);
      sl.m_8767_(ParticleTypes.f_123759_, target.m_20185_(), target.m_20186_() + 0.5, target.m_20189_(), 14, 1.0, 0.3, 1.0, 0.03);
      say(operator, ok ? (job.kind == CraneOps.Kind.RERAIL ? "rerail_done" : "straighten_done") : "no_rail", 8);
   }

   private static void towTick(PickupEntity crane, Entity target, ServerLevel sl) {
      if (target instanceof VehicleEntity v && !v.m_20160_() && !v.isRolled() && !(crane.m_20280_(target) > 1600.0)) {
         VehicleHull.Spec hull = v.baseHull();
         double half = hull == null ? 2.0 : hull.length() / 2.0;
         double back = 2.4 + half + 0.5;
         float yaw = crane.m_146908_() * 0.017453292F;
         Vec3 pos = new Vec3(crane.m_20185_() + Mth.m_14031_(yaw) * back, crane.m_20186_() + 0.6, crane.m_20189_() - Mth.m_14089_(yaw) * back);
         v.m_6034_(pos.f_82479_, pos.f_82480_, pos.f_82481_);
         v.m_146922_(crane.m_146908_());
         v.m_5616_(crane.m_146908_());
         v.m_146926_(0.0F);
         v.m_20256_(Vec3.f_82478_);
         v.f_19789_ = 0.0F;
      } else {
         release(crane);
      }
   }

   public static final class Job {
      public final CraneOps.Kind kind;
      public final UUID target;
      public final UUID operator;
      int ticks;
      final int total;
      final double bx;
      final double by;
      final double bz;
      boolean turned;

      Job(CraneOps.Kind kind, Entity target, @Nullable UUID operator, int total) {
         this.kind = kind;
         this.target = target.m_20148_();
         this.operator = operator;
         this.total = total;
         this.bx = target.m_20185_();
         this.by = target.m_20186_();
         this.bz = target.m_20189_();
      }
   }

   public static enum Kind {
      STRAIGHTEN,
      RERAIL,
      TOW;
   }
}
