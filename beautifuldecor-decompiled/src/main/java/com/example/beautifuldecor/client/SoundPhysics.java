package com.example.beautifuldecor.client;

import com.example.beautifuldecor.config.ModClientConfig;
import com.mojang.blaze3d.audio.Channel;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Vector3f;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;
import org.slf4j.Logger;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class SoundPhysics {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final List<SoundPhysics.Entry> ENTRIES = new CopyOnWriteArrayList<>();
   private static final Map<Long, SoundPhysics.EnvEntry> ENV_CACHE = new HashMap<>();
   private static SoundEngine engine;
   private static Field sourceField;
   private static boolean initTried;
   private static boolean efx;
   private static boolean failed;
   private static int slots;
   private static final int[] SLOT_ID = new int[4];
   private static final int[] EFFECT_ID = new int[4];
   private static final float[] SLOT_DECAY = new float[4];
   private static final Map<SoundInstance, Float> ECHOES = new WeakHashMap<>();
   private static float uwGain = 1.0F;
   private static float uwHf = 1.0F;
   private static float uwTargetGain = 1.0F;
   private static float uwTargetHf = 1.0F;
   private static double lastLx;
   private static double lastLy;
   private static double lastLz;
   private static boolean lastLisValid;
   private static int echoBudget;
   private static int tick;
   private static int cursor;
   private static long deadlineNs;
   private static final int[] DETOUR_RAYS = new int[]{8, 16, 48, 128, 224};
   private static final int[] BUNDLE = new int[]{0, 0, 4, 8, 12};
   private static final int[] ENV_RAYS = new int[]{12, 16, 24, 40, 64};
   private static final int[] ENV_BOUNCES = new int[]{1, 2, 3, 4, 6};
   private static final int[] INTERVAL = new int[]{6, 4, 3, 2, 1};
   private static final int[] ENV_TTL = new int[]{40, 30, 20, 12, 6};
   private static final long[] BUDGET_NS = new long[]{2000000L, 4000000L, 8000000L, 14000000L, 22000000L};
   private static final double[] ENV_RANGE = new double[]{20.0, 28.0, 36.0, 48.0, 64.0};
   private static final double[] RAY_RANGE = new double[]{16.0, 20.0, 24.0, 32.0, 40.0};
   private static final float[] AIR_ABSORPTION = new float[]{0.0F, 0.6F, 1.0F, 1.2F, 1.4F};
   private static final double ENV_MAX_DIST = 80.0;
   private static final SoundPhysics.LevelBlocks BLOCKS = new SoundPhysics.LevelBlocks();
   private static final SoundPhysics.Solution NEUTRAL = new SoundPhysics.Solution();

   private SoundPhysics() {
   }

   public static boolean isReady() {
      return efx && !failed && (Boolean)ModClientConfig.SOUND_PHYSICS.get();
   }

   public static boolean ready() {
      return isReady();
   }

   private static int quality() {
      return Math.max(0, Math.min(4, (Integer)ModClientConfig.SOUND_QUALITY.get()));
   }

   @SubscribeEvent
   public static void onPlay(PlaySoundSourceEvent event) {
      if (!failed && (Boolean)ModClientConfig.SOUND_PHYSICS.get()) {
         SoundInstance sound = event.getSound();
         if (sound.m_7438_() == Attenuation.LINEAR && !sound.m_7796_()) {
            int source = sourceOf(event.getChannel());
            if (source > 0) {
               engine = event.getEngine();

               try {
                  if (!initTried) {
                     initEfx();
                  }
               } catch (Throwable var10) {
                  failed = true;
                  efx = false;
                  LOGGER.warn("Motor de sonido de BD apagado por un error", var10);
                  return;
               }

               if (efx) {
                  SoundPhysics.Entry entry = new SoundPhysics.Entry();
                  Float echoHf = ECHOES.get(sound);
                  if (echoHf != null) {
                     entry.extraHf = echoHf;
                  } else {
                     scheduleEchoes(sound);
                  }

                  entry.sound = sound;
                  entry.source = source;

                  try {
                     int q = quality();
                     if (AIR_ABSORPTION[q] > 0.0F) {
                        AL10.alSourcef(source, 131079, AIR_ABSORPTION[q]);
                     }

                     Minecraft mc = Minecraft.m_91087_();
                     if (mc.f_91073_ != null && mc.f_91074_ != null) {
                        deadlineNs = System.nanoTime() + 3000000L;
                        Vec3 listener = mc.f_91063_.m_109153_().m_90583_();
                        compute(mc.f_91073_, listener, entry, q);
                        entry.gain = entry.sol.gain;
                        entry.hf = entry.sol.hf;

                        for (int i = 0; i < slots; i++) {
                           entry.send[i] = entry.sol.wet[i] * entry.sol.gain;
                        }

                        entry.virtW = entry.sol.hasVirt ? 1.0F : 0.0F;
                        entry.snapped = true;
                        entry.nextUpdate = tick + INTERVAL[q];
                        apply(entry, entry.sound instanceof BdLoudSound l ? l.bdLoudness() * uwGain : uwGain);
                     }
                  } catch (Throwable var11) {
                     LOGGER.debug("Motor de sonido de BD: no pude filtrar el sonido al nacer", var11);
                  }

                  AL10.alGetError();
                  ENTRIES.add(entry);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END && !failed) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91073_ != null && mc.f_91074_ != null && engine != null && (Boolean)ModClientConfig.SOUND_PHYSICS.get()) {
            try {
               if (!initTried) {
                  initEfx();
               }

               if (!efx) {
                  return;
               }

               update(mc);
            } catch (Throwable var5) {
               failed = true;
               efx = false;
               LOGGER.warn("Motor de sonido de BD apagado por un error", var5);
            }
         } else {
            if (mc.f_91073_ == null && !ENTRIES.isEmpty()) {
               for (SoundPhysics.Entry e : ENTRIES) {
                  try {
                     release(e);
                  } catch (Throwable var6) {
                  }
               }

               ENTRIES.clear();
               ENV_CACHE.clear();
            }
         }
      }
   }

   private static void update(Minecraft mc) {
      Level level = mc.f_91073_;
      Vec3 listener = mc.f_91063_.m_109153_().m_90583_();
      int q = quality();
      deadlineNs = System.nanoTime() + BUDGET_NS[q];
      tick++;
      if (tick % 200 == 0) {
         int now = tick;
         ENV_CACHE.values().removeIf(c -> now - c.tick > 120);
      }

      echoBudget = 3;
      underwater(level, listener);
      uwGain = uwGain + (uwTargetGain - uwGain) * 0.12F;
      uwHf = uwHf + (uwTargetHf - uwHf) * 0.12F;
      dopplerListener(listener);
      List<SoundPhysics.Entry> dead = new ArrayList<>();
      int size = ENTRIES.size();

      for (int n = 0; n < size; n++) {
         SoundPhysics.Entry e = ENTRIES.get((cursor + n) % size);
         if (!engine.m_120305_(e.sound)) {
            dead.add(e);
         } else {
            if (e.hasLast) {
               double svx = (e.sound.m_7772_() - e.lx) * 20.0;
               double svy = (e.sound.m_7780_() - e.ly) * 20.0;
               double svz = (e.sound.m_7778_() - e.lz) * 20.0;
               if (svx * svx + svy * svy + svz * svz > 25.0) {
                  e.nextUpdate = tick;
               }
            }

            if (tick >= e.nextUpdate && System.nanoTime() < deadlineNs) {
               compute(level, listener, e, q);
               e.nextUpdate = tick + INTERVAL[q];
            }

            doppler(e);
            float loud = (e.sound instanceof BdLoudSound l ? l.bdLoudness() : 1.0F) * uwGain;
            SoundPhysics.Solution s = e.sol;
            e.gain = e.gain + (s.gain - e.gain) * 0.3F;
            e.hf = e.hf + (s.hf - e.hf) * 0.3F;

            for (int i = 0; i < slots; i++) {
               e.send[i] = e.send[i] + (s.wet[i] * s.gain - e.send[i]) * 0.3F;
            }

            e.virtW = e.virtW + ((s.hasVirt ? 1.0F : 0.0F) - e.virtW) * 0.25F;
            apply(e, loud);
            applyVirtual(e);
         }
      }

      cursor = size == 0 ? 0 : (cursor + 1) % size;

      for (SoundPhysics.Entry e : dead) {
         release(e);
         ENTRIES.remove(e);
      }

      AL10.alGetError();
   }

   private static void compute(Level level, Vec3 lis, SoundPhysics.Entry e, int q) {
      SoundPhysics.Solution s = e.sol;
      double sx = e.sound.m_7772_();
      double sy = e.sound.m_7780_();
      double sz = e.sound.m_7778_();
      double dx = lis.f_82479_ - sx;
      double dy = lis.f_82480_ - sy;
      double dz = lis.f_82481_ - sz;
      double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (dist > 260.0) {
         s.reset();
      } else if (sound_isRain(e)) {
         s.reset();
         rainUnderRoof(level, lis, s);
      } else if (insideOwnVehicle(sx, sy, sz)) {
         s.reset();
         boolean closed = vehicleClosed();
         s.gain = closed ? 0.8F : 1.0F;
         s.hf = closed ? 0.3F : 0.85F;
         if (dist <= 80.0) {
            environmentAt(sx, sy, sz, q, s);
         }
      } else {
         solve(level, lis, sx, sy, sz, q, s);
      }
   }

   private static void solve(Level level, Vec3 lis, double sx, double sy, double sz, int q, SoundPhysics.Solution s) {
      BLOCKS.use(level);
      s.reset();
      double dx = lis.f_82479_ - sx;
      double dy = lis.f_82480_ - sy;
      double dz = lis.f_82481_ - sz;
      double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (dist >= 1.5) {
         occlusion(lis, sx, sy, sz, dx / dist, dy / dist, dz / dist, dist, q, s);
      }

      if (dist <= 80.0) {
         environmentAt(sx, sy, sz, q, s);
      }
   }

   private static void occlusion(Vec3 lis, double sx, double sy, double sz, double ux, double uy, double uz, double dist, int q, SoundPhysics.Solution s) {
      double through = SoundRay.march(BLOCKS, sx, sy, sz, ux, uy, uz, dist, 1.7976931348623157E308, true, true);
      double gain = Math.exp(-0.5 * through);
      double hf = Math.exp(-2.0 * through);
      int bundle = dist > 64.0 ? 0 : BUNDLE[q];
      if (bundle > 0 && through > 0.05) {
         double ax;
         double ay;
         double az;
         if (Math.abs(uy) > 0.95) {
            ax = 1.0;
            ay = 0.0;
            az = 0.0;
         } else {
            ay = 0.0;
            az = -ux;
            double l = Math.sqrt(uz * uz + az * az);
            ax = uz / l;
            az /= l;
         }

         double bx = uy * az - uz * ay;
         double by = uz * ax - ux * az;
         double bz = ux * ay - uy * ax;
         double sumG = gain;
         double sumH = hf;
         int used = 1;

         for (int k = 0; k < bundle; k++) {
            double ang = 6.283185307179586 * k / bundle;
            double rad = k % 2 == 0 ? 0.45 : 0.3;
            double ox = (Math.cos(ang) * ax + Math.sin(ang) * bx) * rad;
            double oy = (Math.cos(ang) * ay + Math.sin(ang) * by) * rad;
            double oz = (Math.cos(ang) * az + Math.sin(ang) * bz) * rad;
            double px = sx + ox;
            double py = sy + oy;
            double pz = sz + oz;
            double qx = lis.f_82479_ + ox * 0.5 - px;
            double qy = lis.f_82480_ + oy * 0.5 - py;
            double qz = lis.f_82481_ + oz * 0.5 - pz;
            double ql = Math.sqrt(qx * qx + qy * qy + qz * qz);
            double t = SoundRay.march(BLOCKS, px, py, pz, qx / ql, qy / ql, qz / ql, ql, 1.7976931348623157E308, true, true);
            sumG += Math.exp(-0.5 * t);
            sumH += Math.exp(-2.0 * t);
            used++;
         }

         gain = sumG / used;
         hf = sumH / used;
      }

      if (through > 0.3) {
         int rays = DETOUR_RAYS[q];
         double extra = 1.7976931348623157E308;
         double leftover = 0.0;
         double bpx = 0.0;
         double bpy = 0.0;
         double bpz = 0.0;
         double range = Math.min(RAY_RANGE[q], dist + 8.0);
         double[] dir = new double[3];

         for (int i = 0; i < rays && System.nanoTime() <= deadlineNs; i++) {
            SoundRay.fib(i, rays, dir);
            SoundRay.march(BLOCKS, sx, sy, sz, dir[0], dir[1], dir[2], range, 0.3, true, false);
            double free = SoundRay.rDist;

            for (int f = 1; f <= 4; f++) {
               double along = free * f / 4.0;
               if (f == 4 && free < range - 0.01) {
                  along -= 0.4;
               }

               if (!(along < 1.0)) {
                  double px = sx + dir[0] * along;
                  double py = sy + dir[1] * along;
                  double pz = sz + dir[2] * along;
                  double qx = lis.f_82479_ - px;
                  double qy = lis.f_82480_ - py;
                  double qz = lis.f_82481_ - pz;
                  double ql = Math.sqrt(qx * qx + qy * qy + qz * qz);
                  if (!(ql < 0.5)) {
                     double loss = SoundRay.march(BLOCKS, px, py, pz, qx / ql, qy / ql, qz / ql, ql, 1.7976931348623157E308, true, true);
                     if (loss < 0.3) {
                        double detour = along + ql - dist;
                        if (detour < extra) {
                           extra = detour;
                           leftover = loss;
                           bpx = px;
                           bpy = py;
                           bpz = pz;
                        }
                     }
                  }
               }
            }
         }

         if (extra < 1.7976931348623157E308) {
            double openGain = Math.exp(-extra * 0.06 - leftover * 0.5);
            double openHf = Math.exp(-extra * 0.12 - leftover * 2.0);
            if (openGain > gain) {
               double wx = bpx - lis.f_82479_;
               double wy = bpy - lis.f_82480_;
               double wz = bpz - lis.f_82481_;
               double wl = Math.sqrt(wx * wx + wy * wy + wz * wz);
               if (wl > 0.5) {
                  s.hasVirt = true;
                  s.vx = lis.f_82479_ + wx / wl * dist;
                  s.vy = lis.f_82480_ + wy / wl * dist;
                  s.vz = lis.f_82481_ + wz / wl * dist;
               }
            }

            gain = Math.max(gain, openGain);
            hf = Math.max(hf, openHf);
         }
      }

      s.gain = (float)Math.min(1.0, gain);
      s.hf = (float)Math.min(1.0, Math.max(0.02, hf));
   }

   private static void environmentAt(double sx, double sy, double sz, int q, SoundPhysics.Solution s) {
      if (slots > 0) {
         long key = BlockPos.m_121882_((int)Math.floor(sx), (int)Math.floor(sy), (int)Math.floor(sz));
         SoundPhysics.EnvEntry c = ENV_CACHE.get(key);
         if (c == null || tick - c.tick >= ENV_TTL[q]) {
            if (System.nanoTime() > deadlineNs) {
               if (c == null) {
                  return;
               }
            } else {
               SoundRay.Env env = new SoundRay.Env();
               SoundRay.environment(BLOCKS, sx, sy, sz, ENV_RAYS[q], ENV_BOUNCES[q], ENV_RANGE[q], env);
               if (c == null) {
                  c = new SoundPhysics.EnvEntry();
                  if (ENV_CACHE.size() > 4000) {
                     ENV_CACHE.clear();
                  }

                  ENV_CACHE.put(key, c);
               }

               c.wet = env.wet;
               c.decay = env.decay;
               c.tick = tick;
            }
         }

         distribute(c.wet, c.decay, s.wet);
      }
   }

   private static void distribute(float wet, float decay, float[] out) {
      Arrays.fill(out, 0.0F);
      int n = slots;
      if (n > 0 && !(wet <= 0.001F)) {
         if (n == 1 || decay <= SLOT_DECAY[0]) {
            out[0] = wet;
         } else if (decay >= SLOT_DECAY[n - 1]) {
            out[n - 1] = wet;
         } else {
            for (int i = 0; i < n - 1; i++) {
               if (decay <= SLOT_DECAY[i + 1]) {
                  double t = (Math.log(decay) - Math.log(SLOT_DECAY[i])) / (Math.log(SLOT_DECAY[i + 1]) - Math.log(SLOT_DECAY[i]));
                  out[i] = (float)(wet * (1.0 - t));
                  out[i + 1] = (float)(wet * t);
                  break;
               }
            }
         }
      }
   }

   private static boolean sound_isRain(SoundPhysics.Entry e) {
      return e.sound.m_7904_().m_135815_().contains("weather.rain");
   }

   private static void rainUnderRoof(Level level, Vec3 lis, SoundPhysics.Solution s) {
      MutableBlockPos pos = new MutableBlockPos(lis.f_82479_, lis.f_82480_ + 1.0, lis.f_82481_);

      for (int i = 0; i < 24; i++) {
         BlockState state = level.m_8055_(pos);
         if (!state.m_60812_(level, pos).m_83281_()) {
            SoundType type = state.m_60827_();
            float gain;
            float hf;
            if (type == SoundType.f_56743_ || type == SoundType.f_154663_) {
               gain = 1.0F;
               hf = 1.0F;
            } else if (type == SoundType.f_56744_) {
               gain = 0.7F;
               hf = 0.85F;
            } else if (type == SoundType.f_56745_) {
               gain = 0.15F;
               hf = 0.1F;
            } else if (state.m_204336_(BlockTags.f_13035_)) {
               gain = 0.8F;
               hf = 0.6F;
            } else if (type != SoundType.f_56736_ && type != SoundType.f_243772_ && type != SoundType.f_271497_) {
               gain = 0.35F;
               hf = 0.22F;
            } else {
               gain = 0.6F;
               hf = 0.45F;
            }

            s.gain = gain;
            s.hf = hf;
            return;
         }

         pos.m_122184_(0, 1, 0);
      }

      s.gain = 1.0F;
      s.hf = 1.0F;
   }

   private static boolean insideOwnVehicle(double x, double y, double z) {
      Entity v = Minecraft.m_91087_().f_91074_ == null ? null : Minecraft.m_91087_().f_91074_.m_20202_();
      return v != null && v.m_20191_().m_82400_(4.0).m_82393_(x, y, z);
   }

   private static boolean vehicleClosed() {
      String n = Minecraft.m_91087_().f_91074_.m_20202_().getClass().getSimpleName();
      return !n.contains("Motorcycle")
         && !n.contains("Bicycle")
         && !n.contains("Bike")
         && !n.contains("Helicopter")
         && !n.contains("Rc")
         && !n.contains("Drone");
   }

   private static void underwater(Level level, Vec3 lis) {
      MutableBlockPos pos = new MutableBlockPos(lis.f_82479_, lis.f_82480_, lis.f_82481_);
      if (!level.m_6425_(pos).m_205070_(FluidTags.f_13131_)) {
         uwTargetGain = 1.0F;
         uwTargetHf = 1.0F;
      } else {
         int depth = 0;

         while (depth < 40 && level.m_6425_(pos.m_122184_(0, 1, 0)).m_205070_(FluidTags.f_13131_)) {
            depth++;
         }

         uwTargetGain = (float)Math.max(0.12, 0.85 * Math.exp(-depth * 0.07));
         uwTargetHf = (float)Math.max(0.04, 0.55 * Math.exp(-depth * 0.14) + 0.03);
      }
   }

   private static void dopplerListener(Vec3 lis) {
      double vx = 0.0;
      double vy = 0.0;
      double vz = 0.0;
      if (lastLisValid) {
         vx = (lis.f_82479_ - lastLx) * 20.0;
         vy = (lis.f_82480_ - lastLy) * 20.0;
         vz = (lis.f_82481_ - lastLz) * 20.0;
         if (vx * vx + vy * vy + vz * vz > 14400.0) {
            vz = 0.0;
            vy = 0.0;
            vx = 0.0;
         }
      }

      lastLx = lis.f_82479_;
      lastLy = lis.f_82480_;
      lastLz = lis.f_82481_;
      lastLisValid = true;
      AL10.alDopplerFactor(1.0F);
      AL11.alSpeedOfSound(343.0F);
      AL10.alListener3f(4102, (float)vx, (float)vy, (float)vz);
   }

   private static void doppler(SoundPhysics.Entry e) {
      double x = e.sound.m_7772_();
      double y = e.sound.m_7780_();
      double z = e.sound.m_7778_();
      float vx = 0.0F;
      float vy = 0.0F;
      float vz = 0.0F;
      if (e.hasLast) {
         vx = (float)((x - e.lx) * 20.0);
         vy = (float)((y - e.ly) * 20.0);
         vz = (float)((z - e.lz) * 20.0);
         if (vx * vx + vy * vy + vz * vz > 14400.0F) {
            vz = 0.0F;
            vy = 0.0F;
            vx = 0.0F;
         }
      }

      e.lx = x;
      e.ly = y;
      e.lz = z;
      e.hasLast = true;
      AL10.alSource3f(e.source, 4102, vx, vy, vz);
   }

   private static void scheduleEchoes(SoundInstance sound) {
      if (echoBudget > 0 && !sound.m_7775_()) {
         String path = sound.m_7904_().m_135815_();
         boolean loud = sound.m_7769_() >= 3.0F || path.matches(".*(shot|gun|blast|bang|explo|thunder|horn|fire_?work).*");
         if (loud) {
            Minecraft mc = Minecraft.m_91087_();
            if (mc.f_91073_ != null && mc.f_91074_ != null) {
               double sx = sound.m_7772_();
               double sy = sound.m_7780_();
               double sz = sound.m_7778_();
               if (!(mc.f_91074_.m_20275_(sx, sy, sz) > 22500.0)) {
                  echoBudget--;
                  BLOCKS.use(mc.f_91073_);
                  int dirs = quality() >= 3 ? 36 : 24;
                  double[] bestD = new double[3];
                  double[] bestE = new double[3];
                  double[] bestR = new double[3];
                  int found = 0;

                  for (int i = 0; i < dirs; i++) {
                     double a = 6.283185307179586 * i / dirs;
                     double dx = Math.cos(a) * 0.95;
                     double dz = Math.sin(a) * 0.95;
                     double dy = 0.3;
                     SoundRay.march(BLOCKS, sx, sy + 1.0, sz, dx, dy, dz, 150.0, 0.3, false, false);
                     double d = SoundRay.rDist;
                     double r = SoundRay.rRefl;
                     if (!(d >= 149.0) && !(d < 14.0) && !(r < 0.4)) {
                        double energy = r * Math.exp(-d / 90.0);
                        boolean close = false;

                        for (int k = 0; k < found; k++) {
                           if (Math.abs(bestD[k] - d) < 10.0) {
                              close = true;
                              if (energy > bestE[k]) {
                                 bestD[k] = d;
                                 bestE[k] = energy;
                                 bestR[k] = r;
                              }
                           }
                        }

                        if (!close) {
                           if (found < 3) {
                              bestD[found] = d;
                              bestE[found] = energy;
                              bestR[found] = r;
                              found++;
                           } else {
                              int w = 0;

                              for (int kx = 1; kx < 3; kx++) {
                                 if (bestE[kx] < bestE[w]) {
                                    w = kx;
                                 }
                              }

                              if (energy > bestE[w]) {
                                 bestD[w] = d;
                                 bestE[w] = energy;
                                 bestR[w] = r;
                              }
                           }
                        }
                     }
                  }

                  for (int ix = 0; ix < found; ix++) {
                     double d = bestD[ix];
                     float vol = (float)Math.min(sound.m_7769_() * 0.6, sound.m_7769_() * 0.5 * bestR[ix] * Math.exp(-d / 90.0));
                     if (!(vol < 0.04F)) {
                        int delay = Math.max(2, (int)Math.round(2.0 * d / 343.0 * 20.0));
                        SimpleSoundInstance echo = new SimpleSoundInstance(
                           SoundEvent.m_262824_(sound.m_7904_()), sound.m_8070_(), vol, 0.9F, RandomSource.m_216327_(), sx, sy, sz
                        );
                        ECHOES.put(echo, (float)(0.35 + 0.3 * bestR[ix]));
                        mc.m_91106_().m_120369_(echo, delay);
                     }
                  }
               }
            }
         }
      }
   }

   private static void initEfx() {
      initTried = true;
      long context = ALC10.alcGetCurrentContext();
      long device = ALC10.alcGetContextsDevice(context);
      if (!ALC10.alcIsExtensionPresent(device, "ALC_EXT_EFX")) {
         LOGGER.info("Motor de sonido de BD: este dispositivo no tiene EFX, queda apagado");
      } else {
         AL10.alGetError();
         int maxSends = 1;

         try {
            maxSends = ALC10.alcGetInteger(device, 131075);
         } catch (Throwable var11) {
            maxSends = 1;
         }

         int want = Math.max(0, Math.min(4, maxSends));
         float[][] decays = new float[][]{new float[0], {1.5F}, {1.0F, 4.0F}, {0.8F, 2.2F, 5.5F}, {0.6F, 1.5F, 3.4F, 7.0F}};
         slots = 0;

         for (int i = 0; i < want; i++) {
            int slot = EXTEfx.alGenAuxiliaryEffectSlots();
            int effect = EXTEfx.alGenEffects();
            if (AL10.alGetError() != 0 || slot == 0 || effect == 0) {
               break;
            }

            float decay = decays[want][i];
            if (!setupReverb(effect, decay)) {
               LOGGER.info("Motor de sonido de BD: este dispositivo no acepta reverberación; solo se usan los filtros");
               break;
            }

            EXTEfx.alAuxiliaryEffectSloti(slot, 1, effect);
            SLOT_ID[slots] = slot;
            EFFECT_ID[slots] = effect;
            SLOT_DECAY[slots] = decay;
            slots++;
         }

         AL10.alGetError();
         efx = true;
         LOGGER.info("Motor de sonido de BD encendido: {} banda(s) de reverberación, calidad {}", slots, quality());
      }
   }

   private static boolean setupReverb(int effect, float decay) {
      AL10.alGetError();
      EXTEfx.alEffecti(effect, 32769, 32768);
      float early = Math.min(0.3F, 0.004F + 0.004F * decay);
      float late = Math.min(0.1F, 0.01F + 0.01F * decay);
      if (AL10.alGetError() == 0) {
         EXTEfx.alEffectf(effect, 1, 1.0F);
         EXTEfx.alEffectf(effect, 2, 1.0F);
         EXTEfx.alEffectf(effect, 3, 0.32F);
         EXTEfx.alEffectf(effect, 4, 0.89F);
         EXTEfx.alEffectf(effect, 6, decay);
         EXTEfx.alEffectf(effect, 7, 0.75F);
         EXTEfx.alEffectf(effect, 9, 0.2F);
         EXTEfx.alEffectf(effect, 10, early);
         EXTEfx.alEffectf(effect, 12, 1.26F);
         EXTEfx.alEffectf(effect, 13, late);
         if (AL10.alGetError() == 0) {
            return true;
         }
      }

      AL10.alGetError();
      EXTEfx.alEffecti(effect, 32769, 1);
      if (AL10.alGetError() != 0) {
         return false;
      } else {
         EXTEfx.alEffectf(effect, 5, decay);
         EXTEfx.alEffectf(effect, 3, 0.32F);
         EXTEfx.alEffectf(effect, 4, 0.89F);
         EXTEfx.alEffectf(effect, 8, early);
         EXTEfx.alEffectf(effect, 10, late);
         return AL10.alGetError() == 0;
      }
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static void apply(SoundPhysics.Entry e, float loud) {
      float hfAll = e.hf * uwHf * e.extraHf;
      float directGain = e.gain * loud;
      boolean changed = Math.abs(directGain - e.appliedGain) >= 0.004F || Math.abs(hfAll - e.appliedHf) >= 0.004F;

      for (int i = 0; i < slots && !changed; i++) {
         changed = Math.abs(e.send[i] * loud - e.appliedSend[i]) >= 0.004F;
      }

      if (changed) {
         if (e.directFilter < 0) {
            e.directFilter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(e.directFilter, 32769, 1);
         }

         EXTEfx.alFilterf(e.directFilter, 1, clamp01(directGain));
         EXTEfx.alFilterf(e.directFilter, 2, clamp01(hfAll));
         AL10.alSourcei(e.source, 131077, e.directFilter);

         for (int i = 0; i < slots; i++) {
            float sg = clamp01(e.send[i] * loud);
            if (e.sendFilter[i] < 0 && sg < 0.004F) {
               e.appliedSend[i] = sg;
            } else {
               if (e.sendFilter[i] < 0) {
                  e.sendFilter[i] = EXTEfx.alGenFilters();
                  EXTEfx.alFilteri(e.sendFilter[i], 32769, 1);
               }

               EXTEfx.alFilterf(e.sendFilter[i], 1, sg);
               EXTEfx.alFilterf(e.sendFilter[i], 2, clamp01(hfAll));
               AL11.alSource3i(e.source, 131078, SLOT_ID[i], i, e.sendFilter[i]);
               e.appliedSend[i] = sg;
            }
         }

         e.appliedGain = directGain;
         e.appliedHf = hfAll;
      }
   }

   private static void applyVirtual(SoundPhysics.Entry e) {
      if (!(e.virtW < 0.01F)) {
         double rx = e.sound.m_7772_();
         double ry = e.sound.m_7780_();
         double rz = e.sound.m_7778_();
         double w = e.virtW;
         SoundPhysics.Solution s = e.sol;
         double vx = s.hasVirt ? s.vx : rx;
         double vy = s.hasVirt ? s.vy : ry;
         double vz = s.hasVirt ? s.vz : rz;
         AL10.alSource3f(e.source, 4100, (float)(rx + (vx - rx) * w), (float)(ry + (vy - ry) * w), (float)(rz + (vz - rz) * w));
      }
   }

   private static void release(SoundPhysics.Entry e) {
      if (e.directFilter >= 0) {
         EXTEfx.alDeleteFilters(e.directFilter);
         e.directFilter = -1;
      }

      for (int i = 0; i < 4; i++) {
         if (e.sendFilter[i] >= 0) {
            EXTEfx.alDeleteFilters(e.sendFilter[i]);
            e.sendFilter[i] = -1;
         }
      }
   }

   private static int sourceOf(Channel channel) {
      try {
         if (sourceField == null) {
            for (Field f : Channel.class.getDeclaredFields()) {
               if (f.getType() == int.class && Modifier.isFinal(f.getModifiers()) && !Modifier.isStatic(f.getModifiers())) {
                  f.setAccessible(true);
                  sourceField = f;
                  break;
               }
            }
         }

         return sourceField == null ? -1 : sourceField.getInt(channel);
      } catch (Throwable var5) {
         return -1;
      }
   }

   private static final class Entry {
      SoundInstance sound;
      int source;
      int directFilter = -1;
      final int[] sendFilter = new int[]{-1, -1, -1, -1};
      final SoundPhysics.Solution sol = new SoundPhysics.Solution();
      float gain = 1.0F;
      float hf = 1.0F;
      final float[] send = new float[4];
      float appliedGain = -1.0F;
      float appliedHf = -1.0F;
      final float[] appliedSend = new float[]{-1.0F, -1.0F, -1.0F, -1.0F};
      int nextUpdate;
      float extraHf = 1.0F;
      double lx;
      double ly;
      double lz;
      boolean hasLast;
      boolean snapped;
      float virtW;
   }

   private static final class EnvEntry {
      float wet;
      float decay;
      int tick;
   }

   public static final class External {
      private final SoundPhysics.Solution sol = new SoundPhysics.Solution();
      private float gain = 1.0F;
      private float hf = 1.0F;
      private final float[] send = new float[4];
      private boolean snapped;
      private int direct = -1;
      private final int[] sendF = new int[]{-1, -1, -1, -1};
      private float appGain = -1.0F;
      private float appHf = -1.0F;
      private final float[] appSend = new float[]{-1.0F, -1.0F, -1.0F, -1.0F};
      private int nextTick;
      private float virtW;
      private boolean airSet;
      public volatile boolean hasVirt;
      public volatile double vx;
      public volatile double vy;
      public volatile double vz;
      public volatile float panX;
      public volatile float panY;
      public volatile float panZ = -1.0F;
      public volatile boolean valid;

      public void update(Minecraft mc, double x, double y, double z) {
         if (SoundPhysics.isReady() && mc.f_91073_ != null && mc.f_91074_ != null) {
            int q = SoundPhysics.quality();
            Vec3 lis = mc.f_91063_.m_109153_().m_90583_();

            try {
               if (SoundPhysics.tick >= this.nextTick) {
                  SoundPhysics.deadlineNs = System.nanoTime() + 3000000L;
                  SoundPhysics.solve(mc.f_91073_, lis, x, y, z, q, this.sol);
                  this.nextTick = SoundPhysics.tick + SoundPhysics.INTERVAL[q] * 2;
               }
            } catch (Throwable var28) {
               this.sol.reset();
            }

            this.hasVirt = this.sol.hasVirt;
            this.vx = this.sol.vx;
            this.vy = this.sol.vy;
            this.vz = this.sol.vz;
            double ax = this.sol.hasVirt ? this.sol.vx : x;
            double ay = this.sol.hasVirt ? this.sol.vy : y;
            double az = this.sol.hasVirt ? this.sol.vz : z;
            double dx = ax - lis.f_82479_;
            double dy = ay - lis.f_82480_;
            double dz = az - lis.f_82481_;
            double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (l > 0.01) {
               dx /= l;
               dy /= l;
               dz /= l;
               Camera cam = mc.f_91063_.m_109153_();
               Vector3f look = cam.m_253058_();
               Vector3f up = cam.m_253028_();
               Vector3f left = cam.m_252775_();
               this.panX = (float)(-(dx * left.x() + dy * left.y() + dz * left.z()));
               this.panY = (float)(dx * up.x() + dy * up.y() + dz * up.z());
               this.panZ = (float)(-(dx * look.x() + dy * look.y() + dz * look.z()));
            }

            this.valid = true;
         } else {
            this.valid = false;
            this.sol.reset();
            this.hasVirt = false;
         }
      }

      public void apply(int source) {
         if (SoundPhysics.efx && !SoundPhysics.failed && source > 0) {
            try {
               if (!this.airSet) {
                  this.airSet = true;
                  float air = SoundPhysics.AIR_ABSORPTION[SoundPhysics.quality()];
                  if (air > 0.0F) {
                     AL10.alSourcef(source, 131079, air);
                  }
               }

               SoundPhysics.Solution s = this.valid ? this.sol : SoundPhysics.NEUTRAL;
               if (this.snapped) {
                  this.gain = this.gain + (s.gain - this.gain) * 0.25F;
                  this.hf = this.hf + (s.hf - this.hf) * 0.25F;

                  for (int i = 0; i < SoundPhysics.slots; i++) {
                     this.send[i] = this.send[i] + (s.wet[i] * s.gain - this.send[i]) * 0.25F;
                  }
               } else {
                  this.gain = s.gain;
                  this.hf = s.hf;

                  for (int i = 0; i < SoundPhysics.slots; i++) {
                     this.send[i] = s.wet[i] * s.gain;
                  }

                  this.snapped = true;
               }

               float hfAll = this.hf * SoundPhysics.uwHf;
               float g = this.gain * SoundPhysics.uwGain;
               boolean changed = Math.abs(g - this.appGain) >= 0.004F || Math.abs(hfAll - this.appHf) >= 0.004F;

               for (int i = 0; i < SoundPhysics.slots && !changed; i++) {
                  changed = Math.abs(this.send[i] * SoundPhysics.uwGain - this.appSend[i]) >= 0.004F;
               }

               if (!changed) {
                  return;
               }

               if (this.direct < 0) {
                  this.direct = EXTEfx.alGenFilters();
                  EXTEfx.alFilteri(this.direct, 32769, 1);
               }

               EXTEfx.alFilterf(this.direct, 1, SoundPhysics.clamp01(g));
               EXTEfx.alFilterf(this.direct, 2, SoundPhysics.clamp01(hfAll));
               AL10.alSourcei(source, 131077, this.direct);

               for (int i = 0; i < SoundPhysics.slots; i++) {
                  float sg = SoundPhysics.clamp01(this.send[i] * SoundPhysics.uwGain);
                  if (this.sendF[i] < 0 && sg < 0.004F) {
                     this.appSend[i] = sg;
                  } else {
                     if (this.sendF[i] < 0) {
                        this.sendF[i] = EXTEfx.alGenFilters();
                        EXTEfx.alFilteri(this.sendF[i], 32769, 1);
                     }

                     EXTEfx.alFilterf(this.sendF[i], 1, sg);
                     EXTEfx.alFilterf(this.sendF[i], 2, SoundPhysics.clamp01(hfAll));
                     AL11.alSource3i(source, 131078, SoundPhysics.SLOT_ID[i], i, this.sendF[i]);
                     this.appSend[i] = sg;
                  }
               }

               this.appGain = g;
               this.appHf = hfAll;
               AL10.alGetError();
            } catch (Throwable var8) {
               SoundPhysics.LOGGER.debug("Motor de sonido de BD: no pude filtrar un sonido externo", var8);
            }
         }
      }

      public void release() {
         try {
            if (this.direct >= 0) {
               EXTEfx.alDeleteFilters(this.direct);
               this.direct = -1;
            }

            for (int i = 0; i < 4; i++) {
               if (this.sendF[i] >= 0) {
                  EXTEfx.alDeleteFilters(this.sendF[i]);
                  this.sendF[i] = -1;
               }
            }
         } catch (Throwable var2) {
         }

         this.appGain = -1.0F;
         this.appHf = -1.0F;
         Arrays.fill(this.appSend, -1.0F);
         this.snapped = false;
         this.airSet = false;
      }
   }

   private static final class LevelBlocks implements SoundRay.Blocks {
      Level level;
      final MutableBlockPos pos = new MutableBlockPos();
      int cx = -2147483648;
      int cy;
      int cz;
      BlockState state;

      void use(Level l) {
         this.level = l;
         this.cx = -2147483648;
      }

      private BlockState at(int x, int y, int z) {
         if (x != this.cx || y != this.cy || z != this.cz) {
            this.pos.m_122178_(x, y, z);
            this.state = this.level.m_8055_(this.pos);
            this.cx = x;
            this.cy = y;
            this.cz = z;
         }

         return this.state;
      }

      @Override
      public double absorption(int x, int y, int z) {
         BlockState s = this.at(x, y, z);
         return SoundMaterials.absorption(s, this.level, this.pos);
      }

      @Override
      public double reflectivity(int x, int y, int z) {
         return SoundMaterials.reflectivity(this.at(x, y, z));
      }
   }

   public static final class Solution {
      public float gain = 1.0F;
      public float hf = 1.0F;
      public final float[] wet = new float[4];
      public boolean hasVirt;
      public double vx;
      public double vy;
      public double vz;

      void reset() {
         this.gain = 1.0F;
         this.hf = 1.0F;
         Arrays.fill(this.wet, 0.0F);
         this.hasVirt = false;
      }
   }
}
