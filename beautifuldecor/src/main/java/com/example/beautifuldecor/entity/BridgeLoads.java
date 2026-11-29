package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.FreightRailBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class BridgeLoads {
   public static final Key<BooleanValue> RULE = GameRules.register("bdBridgeLoads", Category.MISC, BooleanValue.create(true));
   private static final int INTERVAL = 10;
   private static final int MAX_CELLS = 1500;
   private static final int MAX_FALLING = 150;
   private static final int STRESS_LIMIT = 30;
   private static final Map<ServerLevel, Map<Long, Integer>> STRESS = new WeakHashMap<>();
   private static final Map<ServerLevel, Map<Long, Long>> WARNED = new WeakHashMap<>();

   private BridgeLoads() {
   }

   private static BlockState st(ServerLevel level, BlockPos pos) {
      return level.hasChunkAt(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
   }

   public static void init() {
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         if (level.getGameTime() % 10L == 0L && level.getGameRules().getBoolean(RULE)) {
            scan(level);
         }
      }
   }

   private static void scan(ServerLevel level) {
      Map<BlockPos, BridgeLoads.Span> owner = new HashMap<>();
      Set<BlockPos> notSpan = new HashSet<>();
      List<BridgeLoads.Span> spans = new ArrayList<>();

      for (Entity e : level.getAllEntities()) {
         if (e instanceof TrainCarEntity car) {
            if (car.onRails()) {
               RailPath.Lookup lk = car.railLookup();
               RailPath.Cursor f = car.frontCursor();
               RailPath.Cursor r = car.rearCursor(lk);
               double half = car.totalMassKg() / 2000.0;

               for (RailPath.Cursor c : new RailPath.Cursor[]{f, r}) {
                  if (c != null) {
                     put(level, new BlockPos(c.x, c.y, c.z), half, car.getX(), car.getZ(), owner, notSpan, spans);
                  }
               }
            }
         } else if (e instanceof VehicleEntity v && v.onGround() && !v.isRemoved()) {
            put(
               level,
               BlockPos.containing(v.getX(), v.getY() - 0.2, v.getZ()),
               v.totalMassKg() / 1000.0,
               v.getX(),
               v.getZ(),
               owner,
               notSpan,
               spans
            );
         }
      }

      Map<Long, Integer> stress = STRESS.computeIfAbsent(level, k -> new HashMap<>());
      Set<Long> seen = new HashSet<>();

      for (BridgeLoads.Span span : spans) {
         if (!span.huge && !span.cells.isEmpty() && !(span.load <= 0.0)) {
            double ratio = span.load / Math.max(1.0, span.capacity());
            seen.add(span.key);
            if (ratio >= 0.7) {
               warn(level, span, ratio);
            }

            int s = stress.getOrDefault(span.key, 0);
            if (ratio > 1.0) {
               s += 10;
            } else {
               s = Math.max(0, s - 10);
            }

            stress.put(span.key, s);
            if (ratio > 1.8 || s >= 30) {
               collapse(level, span);
               stress.remove(span.key);
            }
         }
      }

      stress.keySet().removeIf(k -> !seen.contains(k));
   }

   private static void put(
      ServerLevel level,
      BlockPos at,
      double tonnes,
      double x,
      double z,
      Map<BlockPos, BridgeLoads.Span> owner,
      Set<BlockPos> notSpan,
      List<BridgeLoads.Span> spans
   ) {
      BlockPos deck = deckOf(level, at);
      if (deck != null && !notSpan.contains(deck)) {
         BridgeLoads.Span span = owner.get(deck);
         if (span == null) {
            if (anchor(level, deck)) {
               notSpan.add(deck);
               return;
            }

            span = flood(level, deck, owner);
            spans.add(span);
         }

         span.load += tonnes;
         span.cx += x * tonnes;
         span.cz += z * tonnes;
         span.cy = span.cy + deck.getY() * tonnes;
      }
   }

   private static BlockPos deckOf(ServerLevel level, BlockPos at) {
      BlockState here = st(level, at);
      if (here.getBlock() instanceof FreightRailBlock) {
         BlockPos below = at.below();
         return solid(level, below, st(level, below)) ? below : at;
      } else {
         return solid(level, at, here) ? at : null;
      }
   }

   private static boolean deckable(ServerLevel level, BlockPos pos, BlockState state) {
      return !state.isAir() && state.getFluidState().isEmpty() && (state.getBlock() instanceof FreightRailBlock || solid(level, pos, state));
   }

   private static boolean solid(ServerLevel level, BlockPos pos, BlockState state) {
      return !state.isAir() && state.getFluidState().isEmpty() && state.isFaceSturdy(level, pos, Direction.UP);
   }

   private static boolean anchor(ServerLevel level, BlockPos pos) {
      MutableBlockPos p = pos.mutable();

      for (int i = 0; i < 4; i++) {
         BlockState st = st(level, p);
         if (!solid(level, p, st) || st.getBlock() instanceof FreightRailBlock) {
            return false;
         }

         if (st.getDestroySpeed(level, p) < 0.0F) {
            return true;
         }

         p.move(0, -1, 0);
      }

      return true;
   }

   private static BridgeLoads.Span flood(ServerLevel level, BlockPos seed, Map<BlockPos, BridgeLoads.Span> owner) {
      BridgeLoads.Span span = new BridgeLoads.Span();
      ArrayDeque<BlockPos> queue = new ArrayDeque<>();
      queue.add(seed);
      owner.put(seed, span);

      while (!queue.isEmpty()) {
         BlockPos c = queue.poll();
         span.cells.add(c);
         BlockState st = st(level, c);
         span.minX = Math.min(span.minX, c.getX());
         span.maxX = Math.max(span.maxX, c.getX());
         span.minZ = Math.min(span.minZ, c.getZ());
         span.maxZ = Math.max(span.maxZ, c.getZ());
         span.key = Math.min(span.key, c.asLong());
         span.strength = span.strength + strength(level, c, st);
         span.thickness = span.thickness + thickness(level, c);
         if (span.cells.size() + queue.size() > 1500) {
            span.huge = true;
            return span;
         }

         for (Direction d : Plane.HORIZONTAL) {
            BlockPos n = c.relative(d);
            BlockPos use = null;

            for (int dy : new int[]{0, 1, -1}) {
               BlockPos q = n.above(dy);
               if (deckable(level, q, st(level, q))) {
                  use = q;
                  break;
               }
            }

            if (use != null && !owner.containsKey(use) && !anchor(level, use)) {
               owner.put(use, span);
               queue.add(use);
            }
         }
      }

      return span;
   }

   private static double thickness(ServerLevel level, BlockPos pos) {
      int n = 0;
      MutableBlockPos p = pos.mutable();

      for (int i = 0; i < 3; i++) {
         BlockState st = st(level, p);
         if (!solid(level, p, st) || st.getBlock() instanceof FreightRailBlock) {
            break;
         }

         n++;
         p.move(0, -1, 0);
      }

      return Math.max(1, n);
   }

   private static double strength(ServerLevel level, BlockPos pos, BlockState st) {
      if (st.getBlock() instanceof FreightRailBlock) {
         return 400.0;
      } else {
         float hardness = st.getDestroySpeed(level, pos);
         if (hardness < 0.0F) {
            hardness = 50.0F;
         }

         double s = 250.0 * (1.0 + Mth.clamp(hardness, 0.2F, 50.0F) * 1.4);
         if (st.is(BlockTags.PLANKS) || st.is(BlockTags.LOGS) || st.is(BlockTags.WOODEN_SLABS) || st.is(BlockTags.WOODEN_STAIRS)) {
            s *= 0.6;
         }

         return s;
      }
   }

   private static void warn(ServerLevel level, BridgeLoads.Span span, double ratio) {
      double cx = span.cx / span.load;
      double cz = span.cz / span.load;
      double cy = span.cy / span.load + 1.0;
      level.sendParticles(ParticleTypes.POOF, cx, cy, cz, 4, 1.5, 0.2, 1.5, 0.01);
      level.playSound(null, cx, cy, cz, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, (float)Math.min(0.8, 0.2 + ratio * 0.3), 0.4F);
      Map<Long, Long> warned = WARNED.computeIfAbsent(level, k -> new HashMap<>());
      long now = level.getGameTime();
      if (ratio >= 0.85 && now - warned.getOrDefault(span.key, -1000L) > 80L) {
         warned.put(span.key, now);

         for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(cx, cy, cz) < 2304.0) {
               p.displayClientMessage(Component.translatable("hud.beautifuldecor.bridge_creaks"), true);
            }
         }
      }
   }

   private static void collapse(ServerLevel level, BridgeLoads.Span span) {
      double cx = span.cx / span.load;
      double cz = span.cz / span.load;
      double radius = Math.max(3.0, span.length() / 4.0);
      int falling = 0;

      for (BlockPos c : span.cells) {
         double dx = c.getX() + 0.5 - cx;
         double dz = c.getZ() + 0.5 - cz;
         if (!(dx * dx + dz * dz > radius * radius)) {
            BlockPos up = c.above();
            if (st(level, up).getBlock() instanceof FreightRailBlock) {
               level.setBlock(up, Blocks.AIR.defaultBlockState(), 3);
            }

            BlockState st = st(level, c);
            if (st.getBlock() instanceof FreightRailBlock) {
               level.setBlock(c, Blocks.AIR.defaultBlockState(), 3);
            } else if (st.getDestroySpeed(level, c) >= 0.0F) {
               if (falling < 150) {
                  falling++;
                  FallingBlockEntity.fall(level, c, st);
               } else {
                  level.destroyBlock(c, false);
               }
            }
         }
      }

      double cy = span.cy / span.load + 1.0;
      level.playSound(null, cx, cy, cz, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2.0F, 0.6F);
      level.sendParticles(ParticleTypes.EXPLOSION, cx, cy, cz, 6, radius * 0.5, 0.5, radius * 0.5, 0.0);

      for (ServerPlayer p : level.players()) {
         if (p.distanceToSqr(cx, cy, cz) < 6400.0) {
            p.displayClientMessage(Component.translatable("hud.beautifuldecor.bridge_collapsed"), true);
         }
      }
   }

   private static final class Span {
      final List<BlockPos> cells = new ArrayList<>();
      int minX = 2147483647;
      int maxX = -2147483648;
      int minZ = 2147483647;
      int maxZ = -2147483648;
      double strength;
      double thickness;
      long key = 9223372036854775807L;
      double load;
      double cx;
      double cz;
      double cy;
      boolean huge;

      double length() {
         return Math.max(this.maxX - this.minX + 1, this.maxZ - this.minZ + 1);
      }

      double width() {
         return Math.max(1.0, this.cells.size() / this.length());
      }

      double capacity() {
         double l = this.length();
         double c = 3.0 * (this.strength / this.cells.size()) * (this.thickness / this.cells.size()) * this.width() / l;
         return l <= 4.0 ? c * 4.0 : c;
      }
   }
}
