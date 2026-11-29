package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.FreightRailBlock;
import com.example.beautifuldecor.block.entity.StationControllerBlockEntity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class TrainRoute {
   public static final int MAX_STOPS = 32;
   private static final double MIN_TRAVEL = 8.0;
   private static final int STUCK_TICKS = 80;
   public String name = "";
   public boolean on;
   public final List<TrainRoute.Stop> stops = new ArrayList<>();
   public int idx;
   public int from = -1;
   public TrainRoute.State state = TrainRoute.State.TRAVEL;
   public int dwellLeft;
   public double traveled;
   private double dist = -1.0;
   private boolean hasDist;
   private double known;
   private int sinceLook = 99;
   private int stuckTicks;
   private final Set<Long> pathChunks = new LinkedHashSet<>();
   private boolean nextSaid;
   public static final double ANNOUNCE_DIST = 200.0;
   private boolean waitingChunks;

   public Component status() {
      if (!this.stops.isEmpty() && this.idx >= 0 && this.idx < this.stops.size()) {
         TrainRoute.Stop target = this.stops.get(this.idx);
         String stop = target.label(this.idx);
         String who = this.name.isEmpty() ? "" : this.name + " · ";
         if (this.state == TrainRoute.State.DWELL) {
            return Component.m_237113_(who)
               .m_7220_(Component.m_237110_("hud.beautifuldecor.train_auto.dwell", new Object[]{stop, Math.max(0, this.dwellLeft / 20)}));
         } else if (this.state == TrainRoute.State.PARKED) {
            return Component.m_237113_(who).m_7220_(Component.m_237110_("hud.beautifuldecor.train_auto.parked", new Object[]{stop}));
         } else if (this.waitingChunks) {
            return Component.m_237113_(who).m_7220_(Component.m_237110_("hud.beautifuldecor.train_auto.loading", new Object[]{stop, (int)this.known}));
         } else {
            return this.hasDist
               ? Component.m_237113_(who)
                  .m_7220_(Component.m_237110_("hud.beautifuldecor.train_auto.travel", new Object[]{stop, (int)Math.max(0.0, this.dist)}))
               : Component.m_237113_(who).m_7220_(Component.m_237110_("hud.beautifuldecor.train_auto.far", new Object[]{stop, (int)this.known}));
         }
      } else {
         return Component.m_237115_("hud.beautifuldecor.train_auto.empty");
      }
   }

   public boolean active() {
      return this.on && !this.stops.isEmpty();
   }

   public void invalidate() {
      this.hasDist = false;
      this.dist = -1.0;
      this.sinceLook = 99;
      this.stuckTicks = 0;
   }

   public Set<Long> pathChunks() {
      return this.pathChunks;
   }

   public void start() {
      this.on = true;
      this.idx = 0;
      this.from = -1;
      this.state = TrainRoute.State.TRAVEL;
      this.traveled = 0.0;
      this.nextSaid = false;
      this.invalidate();
   }

   public void stop() {
      this.on = false;
      this.invalidate();
   }

   public void clear() {
      this.stops.clear();
      this.on = false;
      this.idx = 0;
      this.from = -1;
      this.state = TrainRoute.State.TRAVEL;
      this.invalidate();
   }

   public int indexOf(BlockPos ctrl) {
      for (int i = 0; i < this.stops.size(); i++) {
         if (this.stops.get(i).ctrl.equals(ctrl)) {
            return i;
         }
      }

      return -1;
   }

   private void removeAt(int i) {
      this.stops.remove(i);
      if (this.idx > i) {
         this.idx--;
      }

      if (this.idx >= this.stops.size() || this.idx < 0) {
         this.idx = 0;
      }

      this.from = -1;
      this.state = TrainRoute.State.TRAVEL;
      this.invalidate();
   }

   public static BlockPos findRail(ServerLevel level, BlockPos ctrl) {
      BlockPos best = null;
      double bestD = 1.7976931348623157E308;

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            for (int dy = -2; dy <= 1; dy++) {
               BlockPos p = ctrl.m_7918_(dx, dy, dz);
               if (level.m_46749_(p) && level.m_8055_(p).m_60734_() instanceof FreightRailBlock) {
                  double d = dx * dx + dz * dz + dy * dy * 0.5;
                  if (d < bestD) {
                     bestD = d;
                     best = p;
                  }
               }
            }
         }
      }

      return best;
   }

   public TrainRoute.Out tick(ServerLevel level, RailPath.Cursor front, int family, double vTick, double empty, double total, double topMs, double noseInset) {
      TrainRoute.Out out = new TrainRoute.Out();
      out.hand = true;
      if (this.stops.isEmpty()) {
         return out;
      } else {
         if (this.idx >= this.stops.size() || this.idx < 0) {
            this.idx = 0;
         }

         TrainRoute.Stop target = this.stops.get(this.idx);
         double hour = TrainAuto.hourOf(level.m_46468_());
         if (this.state == TrainRoute.State.DWELL) {
            if (--this.dwellLeft <= 0) {
               if (this.idx == this.stops.size() - 1 && !TrainAuto.isOpen(hour, target.open, target.close)) {
                  this.state = TrainRoute.State.PARKED;
                  out.parked = true;
               } else {
                  this.depart(out);
               }
            } else {
               int span = Math.max(1, target.dwell * 20);
               int elapsed = span - this.dwellLeft;
               int openAt = span > 80 ? 40 : span / 4;
               int closeAt = span > 80 ? span - 40 : span * 3 / 4;
               boolean last = this.idx == this.stops.size() - 1;
               out.doors = elapsed < openAt || !last && elapsed >= closeAt ? 2 : 1;
            }

            return out;
         } else if (this.state == TrainRoute.State.PARKED) {
            out.doors = 1;
            if (target.refresh(level) && TrainAuto.isOpen(hour, target.open, target.close)) {
               this.depart(out);
            }

            return out;
         } else {
            this.traveled = this.traveled + Math.max(0.0, vTick);
            if (this.hasDist) {
               this.dist = this.dist - Math.max(0.0, vTick);
            }

            boolean near = this.hasDist && this.dist < 60.0;
            if (++this.sinceLook >= (near ? 4 : 10)) {
               this.sinceLook = 0;
               if (!target.refresh(level)) {
                  int gone = this.idx;
                  this.removeAt(gone);
                  out.stuck = this.stops.isEmpty();
                  if (this.stops.isEmpty()) {
                     this.on = false;
                  }

                  return out;
               }

               if (target.rail == null || level.m_46749_(target.rail) && !(level.m_8055_(target.rail).m_60734_() instanceof FreightRailBlock)) {
                  BlockPos r = findRail(level, target.ctrl);
                  if (r != null) {
                     target.rail = r;
                  }
               }

               this.look(level, front, family, target, noseInset);
            }

            int fromIdx = this.from >= 0 && this.from < this.stops.size() ? this.from : this.idx;
            TrainRoute.Stop cfg = this.stops.get(fromIdx);
            double cruise = Math.min(topMs, (this.traveled < 120.0 ? cfg.depart : cfg.travel) / 3.6);
            double decel = TrainAuto.decel(empty, total);
            double v = vTick * 20.0;
            boolean haveTarget = this.hasDist && (this.traveled >= 8.0 || this.from < 0);
            double tv;
            if (haveTarget) {
               tv = TrainAuto.targetSpeed(this.dist, cruise, decel);
            } else {
               double clear = this.known - 8.0;
               tv = Math.min(cruise, TrainAuto.brakeSpeed(clear, decel));
            }

            int d = TrainAuto.decide(v, tv);
            out.drive = d > 0 ? 1 : 0;
            out.brake = d < 0;
            out.hand = false;
            if (haveTarget && !this.nextSaid && this.dist <= 200.0 && this.idx < this.stops.size() - 1) {
               this.nextSaid = true;
               out.say = "next";
               out.sayName = target.label(this.idx);
            }

            if (!haveTarget || !(this.dist <= 0.35) && (!(this.dist < 2.0) || !(vTick < 0.002))) {
               if (!haveTarget && !this.hasDist && this.known < 12.0 && vTick < 0.003 && !this.waitingChunks) {
                  if (++this.stuckTicks > 80) {
                     this.on = false;
                     this.invalidate();
                     out.stuck = true;
                     out.drive = 0;
                     out.hand = true;
                  }
               } else {
                  this.stuckTicks = 0;
               }

               return out;
            } else {
               out.drive = 0;
               out.brake = true;
               out.hand = true;
               out.arrived = target.label(this.idx);
               int n = this.stops.size();
               if (this.idx < n - 1) {
                  out.say = this.idx == n - 2 ? "final" : "arrived";
                  out.sayName = target.label(this.idx);
               }

               this.state = TrainRoute.State.DWELL;
               this.dwellLeft = Math.max(1, target.dwell * 20);
               return out;
            }
         }
      }
   }

   private void depart(TrainRoute.Out out) {
      TrainRoute.Stop here = this.stops.get(this.idx);
      out.departed = here.label(this.idx);
      int n = this.stops.size();
      if (n >= 3 && this.idx < n - 2) {
         out.say = "departing";
         out.sayName = here.label(this.idx);
         out.sayDest = this.stops.get(n - 2).label(n - 2);
      }

      this.nextSaid = false;
      this.from = this.idx;
      this.idx = (this.idx + 1) % this.stops.size();
      this.state = TrainRoute.State.TRAVEL;
      this.traveled = 0.0;
      this.invalidate();
   }

   private void look(ServerLevel level, RailPath.Cursor front, int family, TrainRoute.Stop target, double noseInset) {
      boolean[] unloaded = new boolean[]{false};
      MutableBlockPos pos = new MutableBlockPos();
      RailPath.Lookup lk = (x, y, z) -> {
         pos.m_122178_(x, y, z);
         if (!level.m_46805_(pos)) {
            unloaded[0] = true;
            return null;
         } else {
            BlockState state = level.m_8055_(pos);
            return FreightRailBlock.pieceAt(level, pos, state, family);
         }
      };
      int tx = target.rail != null ? target.rail.m_123341_() : -2147483648;
      int ty = target.rail != null ? target.rail.m_123342_() : 0;
      int tz = target.rail != null ? target.rail.m_123343_() : 0;
      TrainAuto.Ahead ahead = TrainAuto.look(front, lk, tx, ty, tz, 700.0);
      this.hasDist = ahead.found >= 0.0;
      this.dist = this.hasDist ? ahead.found - noseInset : -1.0;
      this.known = ahead.known;
      this.waitingChunks = ahead.cut && unloaded[0];
      this.pathChunks.clear();
      this.pathChunks.addAll(ahead.chunks);
      if (this.waitingChunks) {
         int cx = ahead.endX >> 4;
         int cz = ahead.endZ >> 4;

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               this.pathChunks.add(cx + dx & 4294967295L | (cz + dz & 4294967295L) << 32);
            }
         }
      }
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.m_128359_("Name", this.name);
      tag.m_128379_("On", this.on);
      tag.m_128405_("Idx", this.idx);
      tag.m_128405_("From", this.from);
      tag.m_128405_("State", this.state.ordinal());
      tag.m_128405_("Dwell", this.dwellLeft);
      ListTag list = new ListTag();

      for (TrainRoute.Stop s : this.stops) {
         CompoundTag t = new CompoundTag();
         t.m_128356_("Ctrl", s.ctrl.m_121878_());
         if (s.rail != null) {
            t.m_128356_("Rail", s.rail.m_121878_());
         }

         t.m_128359_("Name", s.name);
         t.m_128405_("DwellSec", s.dwell);
         t.m_128405_("Depart", s.depart);
         t.m_128405_("Travel", s.travel);
         t.m_128405_("Open", s.open);
         t.m_128405_("Close", s.close);
         list.add(t);
      }

      tag.m_128365_("Stops", list);
      return tag;
   }

   public void load(CompoundTag tag) {
      this.name = tag.m_128461_("Name");
      this.on = tag.m_128471_("On");
      this.idx = tag.m_128451_("Idx");
      this.from = tag.m_128451_("From");
      int st = tag.m_128451_("State");
      this.state = TrainRoute.State.values()[Math.max(0, Math.min(st, TrainRoute.State.values().length - 1))];
      this.dwellLeft = tag.m_128451_("Dwell");
      this.stops.clear();
      ListTag list = tag.m_128437_("Stops", 10);

      for (int i = 0; i < list.size() && i < 32; i++) {
         CompoundTag t = list.m_128728_(i);
         TrainRoute.Stop s = new TrainRoute.Stop(BlockPos.m_122022_(t.m_128454_("Ctrl")), t.m_128441_("Rail") ? BlockPos.m_122022_(t.m_128454_("Rail")) : null);
         s.name = t.m_128461_("Name");
         s.dwell = t.m_128451_("DwellSec");
         s.depart = t.m_128451_("Depart");
         s.travel = t.m_128451_("Travel");
         s.open = t.m_128451_("Open");
         s.close = t.m_128451_("Close");
         this.stops.add(s);
      }

      if (this.idx >= this.stops.size()) {
         this.idx = 0;
      }

      this.invalidate();
   }

   public static final class Out {
      public int drive;
      public boolean brake;
      public boolean hand;
      public String arrived;
      public String departed;
      public String say;
      public String sayName;
      public String sayDest;
      public boolean parked;
      public boolean stuck;
      public int doors;
   }

   public static enum State {
      TRAVEL,
      DWELL,
      PARKED;
   }

   public static final class Stop {
      public BlockPos ctrl;
      public BlockPos rail;
      public String name = "";
      public int dwell = 20;
      public int depart = 40;
      public int travel = 80;
      public int open = 0;
      public int close = 24;

      public Stop(BlockPos ctrl, BlockPos rail) {
         this.ctrl = ctrl;
         this.rail = rail;
      }

      boolean refresh(ServerLevel level) {
         if (!level.m_46749_(this.ctrl)) {
            return true;
         } else if (level.m_7702_(this.ctrl) instanceof StationControllerBlockEntity be) {
            this.name = be.getStationName();
            this.dwell = be.getDwellSec();
            this.depart = be.getDepartKmh();
            this.travel = be.getTravelKmh();
            this.open = be.getOpenHour();
            this.close = be.getCloseHour();
            return true;
         } else {
            return false;
         }
      }

      public String label(int index) {
         return this.name.isEmpty() ? "#" + (index + 1) : this.name;
      }
   }
}
