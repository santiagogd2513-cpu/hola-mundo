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
   public static final Key<BooleanValue> RULE = GameRules.m_46189_("bdBridgeLoads", Category.MISC, BooleanValue.m_46250_(true));
   private static final int INTERVAL = 10;
   private static final int MAX_CELLS = 1500;
   private static final int MAX_FALLING = 150;
   private static final int STRESS_LIMIT = 30;
   private static final Map<ServerLevel, Map<Long, Integer>> STRESS = new WeakHashMap<>();
   private static final Map<ServerLevel, Map<Long, Long>> WARNED = new WeakHashMap<>();

   private BridgeLoads() {
   }

   private static BlockState st(ServerLevel level, BlockPos pos) {
      return level.m_46805_(pos) ? level.m_8055_(pos) : Blocks.f_50016_.m_49966_();
   }

   public static void init() {
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         if (level.m_46467_() % 10L == 0L && level.m_46469_().m_46207_(RULE)) {
            scan(level);
         }
      }
   }

   private static void scan(ServerLevel level) {
      Map<BlockPos, BridgeLoads.Span> owner = new HashMap<>();
      Set<BlockPos> notSpan = new HashSet<>();
      List<BridgeLoads.Span> spans = new ArrayList<>();

      for (Entity e : level.m_8583_()) {
         if (e instanceof TrainCarEntity car) {
            if (car.onRails()) {
               RailPath.Lookup lk = car.railLookup();
               RailPath.Cursor f = car.frontCursor();
               RailPath.Cursor r = car.rearCursor(lk);
               double half = car.totalMassKg() / 2000.0;

               for (RailPath.Cursor c : new RailPath.Cursor[]{f, r}) {
                  if (c != null) {
                     put(level, new BlockPos(c.x, c.y, c.z), half, car.m_20185_(), car.m_20189_(), owner, notSpan, spans);
                  }
               }
            }
         } else if (e instanceof VehicleEntity v && v.m_20096_() && !v.m_213877_()) {
            put(
               level,
               BlockPos.m_274561_(v.m_20185_(), v.m_20186_() - 0.2, v.m_20189_()),
               v.totalMassKg() / 1000.0,
               v.m_20185_(),
               v.m_20189_(),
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
         span.cy = span.cy + deck.m_123342_() * tonnes;
      }
   }

   private static BlockPos deckOf(ServerLevel level, BlockPos at) {
      BlockState here = st(level, at);
      if (here.m_60734_() instanceof FreightRailBlock) {
         BlockPos below = at.m_7495_();
         return solid(level, below, st(level, below)) ? below : at;
      } else {
         return solid(level, at, here) ? at : null;
      }
   }

   private static boolean deckable(ServerLevel level, BlockPos pos, BlockState state) {
      return !state.m_60795_() && state.m_60819_().m_76178_() && (state.m_60734_() instanceof FreightRailBlock || solid(level, pos, state));
   }

   private static boolean solid(ServerLevel level, BlockPos pos, BlockState state) {
      return !state.m_60795_() && state.m_60819_().m_76178_() && state.m_60783_(level, pos, Direction.UP);
   }

   private static boolean anchor(ServerLevel level, BlockPos pos) {
      MutableBlockPos p = pos.m_122032_();

      for (int i = 0; i < 4; i++) {
         BlockState st = st(level, p);
         if (!solid(level, p, st) || st.m_60734_() instanceof FreightRailBlock) {
            return false;
         }

         if (st.m_60800_(level, p) < 0.0F) {
            return true;
         }

         p.m_122184_(0, -1, 0);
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
         span.minX = Math.min(span.minX, c.m_123341_());
         span.maxX = Math.max(span.maxX, c.m_123341_());
         span.minZ = Math.min(span.minZ, c.m_123343_());
         span.maxZ = Math.max(span.maxZ, c.m_123343_());
         span.key = Math.min(span.key, c.m_121878_());
         span.strength = span.strength + strength(level, c, st);
         span.thickness = span.thickness + thickness(level, c);
         if (span.cells.size() + queue.size() > 1500) {
            span.huge = true;
            return span;
         }

         for (Direction d : Plane.HORIZONTAL) {
            BlockPos n = c.m_121945_(d);
            BlockPos use = null;

            for (int dy : new int[]{0, 1, -1}) {
               BlockPos q = n.m_6630_(dy);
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
      MutableBlockPos p = pos.m_122032_();

      for (int i = 0; i < 3; i++) {
         BlockState st = st(level, p);
         if (!solid(level, p, st) || st.m_60734_() instanceof FreightRailBlock) {
            break;
         }

         n++;
         p.m_122184_(0, -1, 0);
      }

      return Math.max(1, n);
   }

   private static double strength(ServerLevel level, BlockPos pos, BlockState st) {
      if (st.m_60734_() instanceof FreightRailBlock) {
         return 400.0;
      } else {
         float hardness = st.m_60800_(level, pos);
         if (hardness < 0.0F) {
            hardness = 50.0F;
         }

         double s = 250.0 * (1.0 + Mth.m_14036_(hardness, 0.2F, 50.0F) * 1.4);
         if (st.m_204336_(BlockTags.f_13090_) || st.m_204336_(BlockTags.f_13106_) || st.m_204336_(BlockTags.f_13097_) || st.m_204336_(BlockTags.f_13096_)) {
            s *= 0.6;
         }

         return s;
      }
   }

   private static void warn(ServerLevel level, BridgeLoads.Span span, double ratio) {
      double cx = span.cx / span.load;
      double cz = span.cz / span.load;
      double cy = span.cy / span.load + 1.0;
      level.m_8767_(ParticleTypes.f_123759_, cx, cy, cz, 4, 1.5, 0.2, 1.5, 0.01);
      level.m_6263_(null, cx, cy, cz, SoundEvents.f_11668_, SoundSource.BLOCKS, (float)Math.min(0.8, 0.2 + ratio * 0.3), 0.4F);
      Map<Long, Long> warned = WARNED.computeIfAbsent(level, k -> new HashMap<>());
      long now = level.m_46467_();
      if (ratio >= 0.85 && now - warned.getOrDefault(span.key, -1000L) > 80L) {
         warned.put(span.key, now);

         for (ServerPlayer p : level.m_6907_()) {
            if (p.m_20275_(cx, cy, cz) < 2304.0) {
               p.m_5661_(Component.m_237115_("hud.beautifuldecor.bridge_creaks"), true);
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
         double dx = c.m_123341_() + 0.5 - cx;
         double dz = c.m_123343_() + 0.5 - cz;
         if (!(dx * dx + dz * dz > radius * radius)) {
            BlockPos up = c.m_7494_();
            if (st(level, up).m_60734_() instanceof FreightRailBlock) {
               level.m_7731_(up, Blocks.f_50016_.m_49966_(), 3);
            }

            BlockState st = st(level, c);
            if (st.m_60734_() instanceof FreightRailBlock) {
               level.m_7731_(c, Blocks.f_50016_.m_49966_(), 3);
            } else if (st.m_60800_(level, c) >= 0.0F) {
               if (falling < 150) {
                  falling++;
                  FallingBlockEntity.m_201971_(level, c, st);
               } else {
                  level.m_46961_(c, false);
               }
            }
         }
      }

      double cy = span.cy / span.load + 1.0;
      level.m_6263_(null, cx, cy, cz, SoundEvents.f_11913_, SoundSource.BLOCKS, 2.0F, 0.6F);
      level.m_8767_(ParticleTypes.f_123813_, cx, cy, cz, 6, radius * 0.5, 0.5, radius * 0.5, 0.0);

      for (ServerPlayer p : level.m_6907_()) {
         if (p.m_20275_(cx, cy, cz) < 6400.0) {
            p.m_5661_(Component.m_237115_("hud.beautifuldecor.bridge_collapsed"), true);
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
