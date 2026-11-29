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
      return (int)Mth.clamp(massKg / 40.0, 60.0, 2400.0);
   }

   private static void say(@Nullable Player player, String key, Object... args) {
      if (player instanceof ServerPlayer sp) {
         sp.displayClientMessage(Component.translatable("message.beautifuldecor.crane." + key, args), true);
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
      if (crane.level() instanceof ServerLevel) {
         if (crane.craneJob != null) {
            say(operator, "busy");
         } else if (held(target)) {
            say(operator, "target_busy");
         } else {
            double dist = Math.hypot(target.getX() - crane.getX(), target.getZ() - crane.getZ());
            if (!(dist > 14.0) && !(Math.abs(target.getY() - crane.getY()) > 8.0)) {
               UUID op = operator == null ? null : operator.getUUID();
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
                  } else if (v.isVehicle()) {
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
      ServerLevel sl = (ServerLevel)crane.level();
      sl.playSound(null, crane.getX(), crane.getY(), crane.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.7F);
      if (job.kind == CraneOps.Kind.TOW) {
         say(operator, "tow_start");
      } else {
         say(operator, job.kind == CraneOps.Kind.RERAIL ? "rerail_start" : "straighten_start", job.total / 20);
      }
   }

   public static void release(PickupEntity crane) {
      CraneOps.Job job = crane.craneJob;
      crane.craneJob = null;
      if (job != null && crane.level() instanceof ServerLevel sl) {
         Entity target = sl.getEntity(job.target);
         if (target != null) {
            hold(target, false);
            if (job.kind != CraneOps.Kind.TOW) {
               target.setPos(job.bx, job.by, job.bz);
            } else {
               sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 1.0F, 0.8F);
            }
         }
      }
   }

   public static void tick(PickupEntity crane) {
      CraneOps.Job job = crane.craneJob;
      if (job != null && crane.level() instanceof ServerLevel sl) {
         Entity var13 = sl.getEntity(job.target);
         Player operator = job.operator == null ? null : sl.getPlayerByUUID(job.operator);
         if (var13 == null || var13.isRemoved() || !crane.isCrane()) {
            release(crane);
         } else if (job.kind == CraneOps.Kind.TOW) {
            towTick(crane, var13, sl);
         } else {
            double dist = Math.hypot(job.bx - crane.getX(), job.bz - crane.getZ());
            if (dist > 17.0) {
               release(crane);
               say(operator, "moved");
            } else {
               job.ticks++;
               double progress = Math.min(1.0, (double)job.ticks / job.total);
               double lift = Math.sin(progress * 3.141592653589793) * 2.4;
               var13.setPos(job.bx, job.by + lift, job.bz);
               if (job.ticks % 20 == 1) {
                  sl.playSound(
                     null, var13.getX(), var13.getY(), var13.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 0.5F, 0.6F + (float)progress * 0.4F
                  );
               }

               if (job.ticks % 4 == 0) {
                  sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, var13.getX(), var13.getY() + 0.3, var13.getZ(), 2, 0.9, 0.2, 0.9, 0.02);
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
      target.setPos(job.bx, job.by, job.bz);
      hold(target, false);
      boolean ok = true;
      if (target instanceof TrainCarEntity car) {
         ok = car.reRail(8);
      }

      sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 1.0F, 0.6F);
      sl.sendParticles(ParticleTypes.POOF, target.getX(), target.getY() + 0.5, target.getZ(), 14, 1.0, 0.3, 1.0, 0.03);
      say(operator, ok ? (job.kind == CraneOps.Kind.RERAIL ? "rerail_done" : "straighten_done") : "no_rail", 8);
   }

   private static void towTick(PickupEntity crane, Entity target, ServerLevel sl) {
      if (target instanceof VehicleEntity v && !v.isVehicle() && !v.isRolled() && !(crane.distanceToSqr(target) > 1600.0)) {
         VehicleHull.Spec hull = v.baseHull();
         double half = hull == null ? 2.0 : hull.length() / 2.0;
         double back = 2.4 + half + 0.5;
         float yaw = crane.getYRot() * 0.017453292F;
         Vec3 pos = new Vec3(crane.getX() + Mth.sin(yaw) * back, crane.getY() + 0.6, crane.getZ() - Mth.cos(yaw) * back);
         v.setPos(pos.x, pos.y, pos.z);
         v.setYRot(crane.getYRot());
         v.setYHeadRot(crane.getYRot());
         v.setXRot(0.0F);
         v.setDeltaMovement(Vec3.ZERO);
         v.fallDistance = 0.0F;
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
         this.target = target.getUUID();
         this.operator = operator;
         this.total = total;
         this.bx = target.getX();
         this.by = target.getY();
         this.bz = target.getZ();
      }
   }

   public static enum Kind {
      STRAIGHTEN,
      RERAIL,
      TOW;
   }
}
