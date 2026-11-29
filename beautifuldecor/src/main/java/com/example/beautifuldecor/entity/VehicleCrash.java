package com.example.beautifuldecor.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class VehicleCrash {
   public static final Key<BooleanValue> RULE = GameRules.register("bdVehicleBreak", Category.MISC, BooleanValue.create(true));
   static final double MIN_KMH = 20.0;
   static final double BASE_J = 8000.0;
   static final double PER_HARDNESS_J = 40000.0;
   static final double DROP_LIMIT_J = 150000.0;
   private static final long BUDGET_NS = 4000000L;
   private static final int MAX_CELLS = 60000;
   private static final int CAP_TICKS = 8;
   private static final Map<Entity, double[]> CAPS = new WeakHashMap<>();
   private static final Map<ServerLevel, VehicleCrash.Queue> QUEUES = new WeakHashMap<>();

   private VehicleCrash() {
   }

   public static void init() {
   }

   public static boolean enabled(ServerLevel level) {
      return level.getGameRules().getBoolean(RULE);
   }

   public static double capSpeed(double speed, double cap) {
      return Math.signum(speed) * Math.min(Math.abs(speed), Math.max(0.0, cap));
   }

   public static List<AABB> boxes(Entity v) {
      List<AABB> boxes = new ArrayList<>();
      if (v.isMultipartEntity() && v.getParts() != null) {
         for (Entity part : v.getParts()) {
            boxes.add(part.getBoundingBox());
         }
      }

      if (boxes.isEmpty()) {
         boxes.add(v.getBoundingBox());
      }

      return boxes;
   }

   public static double process(ServerLevel level, Entity src, List<AABB> boxes, Vec3 motion, double massKg, VehicleCrash.Mode mode, double lookTicks) {
      if (!(massKg <= 0.0) && enabled(level)) {
         double raw = motion.length();
         if (!(raw * 72.0 < 20.0) && !(raw * 72.0 > 1500.0)) {
            long now = level.getGameTime();
            double speed = raw;
            double[] st = CAPS.get(src);
            if (st != null) {
               if (now > (long)st[1]) {
                  CAPS.remove(src);
               } else {
                  speed = Math.min(raw, st[0]);
               }
            }

            if (speed * 72.0 < 20.0) {
               return -1.0;
            } else {
               Vec3 dir = new Vec3(motion.x, 0.0, motion.z);
               if (dir.lengthSqr() < 1.0E-8) {
                  return -1.0;
               } else {
                  dir = dir.normalize();
                  double reach = raw * lookTicks + 0.5;
                  List<VehicleCrash.Cand> cands = new ArrayList<>();
                  Set<Long> seen = new HashSet<>();
                  VehicleCrash.Queue q = queue(level);

                  for (AABB b : boxes) {
                     AABB base = new AABB(b.minX, b.minY + 0.05, b.minZ, b.maxX, b.maxY, b.maxZ);
                     AABB sweep = base.expandTowards(dir.x * reach, 0.0, dir.z * reach);
                     if (level.getBlockCollisions(src, sweep).iterator().hasNext()) {
                        int x0 = Mth.floor(sweep.minX);
                        int x1 = Mth.floor(sweep.maxX - 1.0E-7);
                        int z0 = Mth.floor(sweep.minZ);
                        int z1 = Mth.floor(sweep.maxZ - 1.0E-7);
                        int y0 = Mth.floor(b.minY + 0.02);
                        int yTop = Mth.floor(b.maxY - 0.01);
                        if ((long)(x1 - x0 + 1) * (z1 - z0 + 1) * Math.max(1, yTop - y0 + 1) <= 60000L) {
                           double bx = (b.minX + b.maxX) * 0.5;
                           double bz = (b.minZ + b.maxZ) * 0.5;
                           MutableBlockPos mp = new MutableBlockPos();

                           for (int x = x0; x <= x1; x++) {
                              for (int z = z0; z <= z1; z++) {
                                 mp.set(x, y0, z);
                                 if (level.hasChunkAt(mp)) {
                                    boolean below = solid(level, mp.set(x, y0, z));
                                    boolean second = solid(level, mp.set(x, y0 + 1, z));

                                    for (int y = y0; y <= yTop; y++) {
                                       mp.set(x, y, z);
                                       if ((y == y0 ? below : (y == y0 + 1 ? second : solid(level, mp)))
                                          && (mode != VehicleCrash.Mode.GROUND || y != y0 || second)) {
                                          long key = mp.asLong();
                                          if (!q.pending.contains(key) && seen.add(key)) {
                                             BlockState state = level.getBlockState(mp);
                                             float hardness = state.getDestroySpeed(level, mp);
                                             double cost = hardness < 0.0F ? 1.0 / 0.0 : 8000.0 + 40000.0 * hardness;
                                             double dist = (x + 0.5 - bx) * dir.x + (z + 0.5 - bz) * dir.z;
                                             cands.add(new VehicleCrash.Cand(mp.immutable(), dist, cost));
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  return resolve(level, src, cands, speed, massKg, now);
               }
            }
         } else {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   public static double processPath(ServerLevel level, Entity src, List<double[]> points, double height, Vec3 motion, double massKg) {
      if (!(massKg <= 0.0) && !points.isEmpty() && enabled(level)) {
         double raw = motion.length();
         if (!(raw * 72.0 < 20.0) && !(raw * 72.0 > 1500.0)) {
            long now = level.getGameTime();
            double speed = raw;
            double[] st = CAPS.get(src);
            if (st != null) {
               if (now > (long)st[1]) {
                  CAPS.remove(src);
               } else {
                  speed = Math.min(raw, st[0]);
               }
            }

            if (speed * 72.0 < 20.0) {
               return -1.0;
            } else {
               VehicleCrash.Queue q = queue(level);
               List<VehicleCrash.Cand> cands = new ArrayList<>();
               Set<Long> seen = new HashSet<>();
               MutableBlockPos mp = new MutableBlockPos();

               for (double[] p : points) {
                  int x = Mth.floor(p[0]);
                  int z = Mth.floor(p[2]);
                  int yFrom = Mth.floor(p[1] + 0.3);
                  int yTo = Mth.floor(p[1] + height - 0.01);

                  for (int y = yFrom; y <= yTo; y++) {
                     mp.set(x, y, z);
                     if (level.hasChunkAt(mp) && solid(level, mp)) {
                        long key = mp.asLong();
                        if (!q.pending.contains(key) && seen.add(key)) {
                           BlockState state = level.getBlockState(mp);
                           if (!(state.getCollisionShape(level, mp).max(Axis.Y) + y <= p[1] + 0.3)) {
                              float hardness = state.getDestroySpeed(level, mp);
                              cands.add(new VehicleCrash.Cand(mp.immutable(), p[3], hardness < 0.0F ? 1.0 / 0.0 : 8000.0 + 40000.0 * hardness));
                           }
                        }
                     }
                  }
               }

               return resolve(level, src, cands, speed, massKg, now);
            }
         } else {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   private static double resolve(ServerLevel level, Entity src, List<VehicleCrash.Cand> cands, double speed, double massKg, long now) {
      if (cands.isEmpty()) {
         return -1.0;
      } else {
         VehicleCrash.Queue q = queue(level);
         cands.sort(Comparator.comparingDouble(VehicleCrash.Cand::dist));
         double remaining = 0.5 * massKg * (speed * 20.0) * (speed * 20.0);
         double spent = 0.0;
         boolean blocked = false;
         List<VehicleCrash.Cand> picks = new ArrayList<>();

         for (VehicleCrash.Cand c : cands) {
            if (c.cost() > remaining) {
               blocked = true;
               break;
            }

            remaining -= c.cost();
            spent += c.cost();
            picks.add(c);
         }

         if (picks.isEmpty()) {
            return -1.0;
         } else {
            double cap = !blocked && !(remaining <= 0.0) ? Math.sqrt(2.0 * remaining / massKg) / 20.0 : 0.0;
            boolean drops = spent <= 150000.0;

            for (VehicleCrash.Cand c : picks) {
               q.pending.add(c.pos().asLong());
               q.jobs.add(new VehicleCrash.Job(c.pos().asLong(), drops));
            }

            CAPS.put(src, new double[]{cap, now + 8L});
            VehicleCrash.Cand first = picks.get(0);
            if (spent > 300000.0) {
               level.sendParticles(
                  ParticleTypes.POOF,
                  first.pos().getX() + 0.5,
                  first.pos().getY() + 0.8,
                  first.pos().getZ() + 0.5,
                  (int)Math.min(30.0, 6.0 + spent / 1000000.0),
                  1.2,
                  0.5,
                  1.2,
                  0.08
               );
            }

            double dv = (speed - cap) * 20.0;
            float damage = (float)Math.min(20.0, (dv - 10.0) * 0.6);
            if (damage >= 1.0F) {
               for (Entity p : new ArrayList<>(src.getPassengers())) {
                  if (p instanceof LivingEntity living) {
                     living.hurt(level.damageSources().flyIntoWall(), damage);
                  }
               }
            }

            return cap;
         }
      }
   }

   private static boolean solid(ServerLevel level, BlockPos pos) {
      BlockState s = level.getBlockState(pos);
      return !s.isAir() && !(s.getBlock() instanceof BaseRailBlock) && !s.getCollisionShape(level, pos).isEmpty();
   }

   private static VehicleCrash.Queue queue(ServerLevel level) {
      return QUEUES.computeIfAbsent(level, l -> new VehicleCrash.Queue());
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         VehicleCrash.Queue q = QUEUES.get(level);
         if (q != null && !q.jobs.isEmpty()) {
            long t0 = System.nanoTime();
            int done = 0;
            boolean sounded = false;
            int backlog = q.jobs.size();
            int sample = backlog > 400 ? 8 : (backlog > 120 ? 4 : (backlog > 40 ? 2 : 1));

            while (!q.jobs.isEmpty() && (done == 0 || System.nanoTime() - t0 < 4000000L)) {
               VehicleCrash.Job job = q.jobs.poll();
               q.pending.remove(job.pos());
               BlockPos pos = BlockPos.of(job.pos());
               if (level.hasChunkAt(pos)) {
                  BlockState state = level.getBlockState(pos);
                  if (!state.isAir() && !(state.getDestroySpeed(level, pos) < 0.0F)) {
                     done++;
                     if (job.drops()) {
                        level.destroyBlock(pos, true);
                     } else {
                        level.setBlock(pos, state.getFluidState().createLegacyBlock(), 35);
                        if (done % sample == 0) {
                           level.levelEvent(2001, pos, Block.getId(state));
                        }
                     }

                     if (!sounded) {
                        sounded = true;
                        level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.6F, 0.7F);
                     }
                  }
               }
            }
         }
      }
   }

   private record Cand(BlockPos pos, double dist, double cost) {
   }

   private record Job(long pos, boolean drops) {
   }

   public static enum Mode {
      GROUND,
      STRICT;
   }

   private static final class Queue {
      final ArrayDeque<VehicleCrash.Job> jobs = new ArrayDeque<>();
      final Set<Long> pending = new HashSet<>();
   }
}
