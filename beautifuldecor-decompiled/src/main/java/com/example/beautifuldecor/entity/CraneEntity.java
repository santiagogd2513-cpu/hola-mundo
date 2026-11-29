package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.config.ModCraneConfig;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import com.example.beautifuldecor.network.CraneCargoPacket;
import com.example.beautifuldecor.network.ModMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public class CraneEntity extends Entity {
   public static final double TOWER = 50.0;
   public static final int A_SIREN = 0;
   public static final int A_LIGHT = 1;
   public static final int A_X_PLUS = 2;
   public static final int A_X_MINUS = 3;
   public static final int A_Z_PLUS = 4;
   public static final int A_Z_MINUS = 5;
   public static final int A_Y_PLUS = 6;
   public static final int A_Y_MINUS = 7;
   public static final int A_ROPE_UP = 8;
   public static final int A_ROPE_DOWN = 9;
   public static final int A_GRAB = 10;
   public static final double MIN_OPEN = 2.0;
   private static final double MIN_TROLLEY = 3.0;
   private static final EntityDataAccessor<Float> SLEW = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Float> TROLLEY = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Float> ROPE = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Float> OPEN_X = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Float> OPEN_Z = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Float> SINK = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Boolean> HOLDING = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Boolean> SIREN = SynchedEntityData.m_135353_(CraneEntity.class, EntityDataSerializers.f_135035_);
   private static final double SEAT_LEFT = 2.25;
   private static final double SEAT_UP = 50.345;
   private static final double[][] BUTTONS = buildButtons();
   private final int[] pulse = new int[10];
   private CraneCargo cargo;
   private boolean clearing;
   private int clearIdx;
   private boolean placing;
   private int placeIdx;
   private int placeX;
   private int placeY;
   private int placeZ;
   private final List<CraneEntity.Rider> riders = new ArrayList<>();
   private final List<CompoundTag> hanging = new ArrayList<>();
   private Vec3 lastOrigin;
   private final float[] cur = new float[6];
   private final float[] old = new float[6];
   private int lastOneShot = -100;

   private static double[][] buildButtons() {
      List<double[]> list = new ArrayList<>();
      double[][] panel = new double[][]{
         {8.0, 3.0, 0.0},
         {14.0, 3.0, 10.0},
         {19.0, 3.0, 1.0},
         {5.0, 15.0, 2.0},
         {5.0, 21.0, 3.0},
         {14.0, 15.0, 4.0},
         {14.0, 21.0, 5.0},
         {23.0, 15.0, 6.0},
         {23.0, 21.0, 7.0}
      };

      for (double[] p : panel) {
         list.add(new double[]{(36.0 - (p[0] - 14.0) * 0.5) / 16.0, 50.0 + (14.0 - (p[1] - 13.0) * 0.5) / 16.0, 1.125, 0.15, p[2]});
      }

      list.add(new double[]{2.53125, 51.65625, 1.125, 0.2, 8.0});
      list.add(new double[]{2.03125, 51.65625, 1.125, 0.2, 9.0});
      return list.toArray(new double[0][]);
   }

   public CraneEntity(EntityType<? extends CraneEntity> type, Level level) {
      super(type, level);
      this.f_19794_ = true;
      this.m_20242_(true);
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(SLEW, 0.0F);
      this.f_19804_.m_135372_(TROLLEY, 14.0F);
      this.f_19804_.m_135372_(ROPE, 8.0F);
      this.f_19804_.m_135372_(OPEN_X, 6.0F);
      this.f_19804_.m_135372_(OPEN_Z, 6.0F);
      this.f_19804_.m_135372_(SINK, 0.0F);
      this.f_19804_.m_135372_(LIGHT, false);
      this.f_19804_.m_135372_(SIREN, false);
      this.f_19804_.m_135372_(HOLDING, false);
   }

   public void setSlew(float deg) {
      this.f_19804_.m_135381_(SLEW, Mth.m_14177_(deg));
      this.cur[0] = this.old[0] = (Float)this.f_19804_.m_135370_(SLEW);
   }

   public boolean isLightOn() {
      return (Boolean)this.f_19804_.m_135370_(LIGHT);
   }

   public boolean isHolding() {
      return (Boolean)this.f_19804_.m_135370_(HOLDING);
   }

   public boolean isSirenOn() {
      return (Boolean)this.f_19804_.m_135370_(SIREN);
   }

   public float visual(int i, float partial) {
      return i == 0 ? Mth.m_14189_(partial, this.old[0], this.cur[0]) : Mth.m_14179_(partial, this.old[i], this.cur[i]);
   }

   public void m_8119_() {
      super.m_8119_();
      this.m_20256_(Vec3.f_82478_);
      if (!this.m_9236_().f_46443_) {
         this.serverTick();
      }

      System.arraycopy(this.cur, 0, this.old, 0, 6);
      this.cur[0] = (Float)this.f_19804_.m_135370_(SLEW);
      this.cur[1] = (Float)this.f_19804_.m_135370_(TROLLEY);
      this.cur[2] = (Float)this.f_19804_.m_135370_(ROPE);
      this.cur[3] = (Float)this.f_19804_.m_135370_(OPEN_X);
      this.cur[4] = (Float)this.f_19804_.m_135370_(OPEN_Z);
      this.cur[5] = (Float)this.f_19804_.m_135370_(SINK);
   }

   private void serverTick() {
      Entity passenger = this.m_146895_();
      float slew = (Float)this.f_19804_.m_135370_(SLEW);
      float trolley = (Float)this.f_19804_.m_135370_(TROLLEY);
      if (passenger instanceof ServerPlayer sp) {
         slew = Mth.m_14177_(slew - sp.f_20900_ * 1.1F);
         trolley = (float)Mth.m_14008_(trolley + sp.f_20902_ * 0.14, 3.0, ((Integer)ModCraneConfig.JIB_MAX.get()).intValue());
      }

      this.set(SLEW, slew);
      this.set(TROLLEY, trolley);
      float rope = (Float)this.f_19804_.m_135370_(ROPE);
      float ox = (Float)this.f_19804_.m_135370_(OPEN_X);
      float oz = (Float)this.f_19804_.m_135370_(OPEN_Z);
      float sink = (Float)this.f_19804_.m_135370_(SINK);
      if (this.pulse[2] > 0) {
         ox += 0.5F;
      }

      if (this.pulse[3] > 0) {
         ox -= 0.5F;
      }

      if (this.pulse[4] > 0) {
         oz += 0.5F;
      }

      if (this.pulse[5] > 0) {
         oz -= 0.5F;
      }

      if (this.pulse[6] > 0) {
         sink -= 0.3F;
      }

      if (this.pulse[7] > 0) {
         sink += 0.3F;
      }

      if (this.pulse[8] > 0) {
         rope -= 0.35F;
      }

      if (this.pulse[9] > 0) {
         rope += 0.35F;
      }

      for (int i = 0; i < this.pulse.length; i++) {
         if (this.pulse[i] > 0) {
            this.pulse[i]--;
         }
      }

      float ropeNew = (float)Mth.m_14008_(rope, 0.0, ((Integer)ModCraneConfig.ROPE_MAX.get()).intValue());
      if (ropeNew > (Float)this.f_19804_.m_135370_(ROPE) && this.cargo == null && this.ringBlocked(ropeNew, ox, oz)) {
         rope = (Float)this.f_19804_.m_135370_(ROPE);
      }

      this.set(OPEN_X, (float)Mth.m_14008_(ox, 2.0, ((Integer)ModCraneConfig.WIDTH_MAX.get()).intValue()));
      this.set(OPEN_Z, (float)Mth.m_14008_(oz, 2.0, ((Integer)ModCraneConfig.LENGTH_MAX.get()).intValue()));
      this.set(SINK, (float)Mth.m_14008_(sink, 0.0, ((Integer)ModCraneConfig.SINK_MAX.get()).intValue()));
      this.set(ROPE, (float)Mth.m_14008_(rope, 0.0, ((Integer)ModCraneConfig.ROPE_MAX.get()).intValue()));
      this.cargoTick();
      if (this.isSirenOn() && this.f_19797_ % 40 == 0) {
         this.m_9236_()
            .m_6263_(null, this.m_20185_(), this.m_20186_() + 50.0, this.m_20189_(), (SoundEvent)ModSounds.VEHICLE_SIREN.get(), SoundSource.NEUTRAL, 8.0F, 0.9F);
      }
   }

   private Vec3 hookPoint(float rope) {
      double yaw = (Float)this.f_19804_.m_135370_(SLEW) * 0.017453292F;
      double tr = ((Float)this.f_19804_.m_135370_(TROLLEY)).floatValue();
      return new Vec3(this.m_20185_() - Mth.m_14031_((float)yaw) * tr, this.m_20186_() + 50.0 - rope, this.m_20189_() + Mth.m_14089_((float)yaw) * tr);
   }

   public Vec3 hookVisual(float partial) {
      double yaw = this.visual(0, partial) * 0.017453292F;
      double tr = this.visual(1, partial);
      return new Vec3(
         this.m_20185_() - Mth.m_14031_((float)yaw) * tr, this.m_20186_() + 50.0 - this.visual(2, partial), this.m_20189_() + Mth.m_14089_((float)yaw) * tr
      );
   }

   private int[] footprint(Vec3 h, float ox, float oz) {
      int w = Math.round(ox);
      int l = Math.round(oz);
      return new int[]{(int)Math.floor(h.f_82479_ - w / 2.0 + 0.5), (int)Math.floor(h.f_82481_ - l / 2.0 + 0.5), w, l};
   }

   private boolean ringBlocked(float rope, float ox, float oz) {
      if (!(this.m_9236_() instanceof ServerLevel level)) {
         return false;
      } else {
         Vec3 var14 = this.hookPoint(rope);
         int[] f = this.footprint(var14, ox, oz);
         int y = (int)Math.floor(var14.f_82480_);
         MutableBlockPos p = new MutableBlockPos();

         for (int i = 0; i < Math.max(f[2], f[3]); i++) {
            for (int[] c : new int[][]{{i, 0}, {i, f[3] - 1}, {0, i}, {f[2] - 1, i}}) {
               if (c[0] < f[2] && c[1] < f[3]) {
                  p.m_122178_(f[0] + c[0], y, f[1] + c[1]);
                  if (!level.m_46805_(p) || !level.m_8055_(p).m_60812_(level, p).m_83281_()) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private void sendCargo(boolean show) {
      byte[] data = show && this.cargo != null ? this.cargo.toPacket() : new byte[0];
      ModMessages.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), new CraneCargoPacket(this.m_19879_(), data));
   }

   public void m_6457_(ServerPlayer player) {
      super.m_6457_(player);
      if (this.cargo != null && !this.placing) {
         ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CraneCargoPacket(this.m_19879_(), this.cargo.toPacket()));
      }
   }

   private void toggleGrab(ServerPlayer player) {
      if (this.clearing || this.placing) {
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_busy"), true);
      } else if (this.cargo == null) {
         this.grab(player);
      } else {
         this.release(player);
      }
   }

   private void grab(ServerPlayer player) {
      ServerLevel level = (ServerLevel)this.m_9236_();
      Vec3 h = this.hookPoint((Float)this.f_19804_.m_135370_(ROPE));
      int[] f = this.footprint(h, (Float)this.f_19804_.m_135370_(OPEN_X), (Float)this.f_19804_.m_135370_(OPEN_Z));
      int y0 = Math.max(level.m_141937_(), (int)Math.floor(h.f_82480_ - (2.0 + ((Float)this.f_19804_.m_135370_(SINK)).floatValue())));

      for (int cx = f[0] >> 4; cx <= f[0] + f[2] - 1 >> 4; cx++) {
         for (int cz = f[1] >> 4; cz <= f[1] + f[3] - 1 >> 4; cz++) {
            if (!level.m_7232_(cx, cz)) {
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_unloaded"), true);
               return;
            }
         }
      }

      int top = Math.min(CraneCargo.topOf(level, f[0], f[1], f[2], f[3]), Math.min(y0 + (Integer)ModCraneConfig.CARRY_HEIGHT.get(), level.m_151558_()));
      if (top - y0 <= 0) {
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_nothing"), true);
      } else {
         CraneCargo c = CraneCargo.capture(level, f[0], y0, f[1], f[2], top - y0, f[3], (Integer)ModCraneConfig.CARGO_MAX.get());
         if (c == null) {
            player.m_5661_(Component.m_237110_("hud.beautifuldecor.crane_too_big", new Object[]{ModCraneConfig.CARGO_MAX.get()}), true);
         } else if (c.count == 0) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_nothing"), true);
         } else {
            c.ax = f[0] - h.f_82479_;
            c.ay = y0 - h.f_82480_;
            c.az = f[1] - h.f_82481_;
            this.cargo = c;
            this.clearing = true;
            this.clearIdx = c.cells.length - 1;
            this.f_19804_.m_135381_(HOLDING, true);
            this.collectEntities(level, f[0], y0, f[1], f[2], top - y0, f[3]);
            this.lastOrigin = new Vec3(f[0], y0, f[1]);
            this.sendCargo(true);
            this.m_9236_().m_6263_(null, h.f_82479_, h.f_82480_, h.f_82481_, SoundEvents.f_12311_, SoundSource.NEUTRAL, 2.0F, 0.5F);
            player.m_5661_(Component.m_237110_("hud.beautifuldecor.crane_grab_ok", new Object[]{c.count}), true);
         }
      }
   }

   private void collectEntities(ServerLevel level, int x0, int y0, int z0, int w, int h, int l) {
      this.riders.clear();
      this.hanging.clear();
      AABB box = new AABB(x0, y0, z0, x0 + w, y0 + h, z0 + l);

      for (Entity e : level.m_6249_((Entity)null, box, x -> x != this && !(x instanceof CraneEntity) && !x.m_20159_() && !x.m_213877_())) {
         if (e instanceof HangingEntity) {
            CompoundTag t = new CompoundTag();
            if (e.m_20223_(t)) {
               this.hanging.add(t);
               e.m_146870_();
            }
         } else {
            CraneEntity.Rider r = new CraneEntity.Rider();
            r.id = e.m_20148_();
            r.rx = e.m_20185_() - x0;
            r.ry = e.m_20186_() - y0;
            r.rz = e.m_20189_() - z0;
            r.player = e instanceof Player;
            if (!r.player) {
               r.wasNoGravity = e.m_20068_();
               if (e instanceof Mob m) {
                  r.wasNoAi = m.m_21525_();
                  m.m_21557_(true);
               }

               e.m_20242_(true);
               e.m_20256_(Vec3.f_82478_);
            }

            this.riders.add(r);
         }
      }
   }

   private Vec3 originNow() {
      return this.hookPoint((Float)this.f_19804_.m_135370_(ROPE)).m_82520_(this.cargo.ax, this.cargo.ay, this.cargo.az);
   }

   private void carryEntities(ServerLevel level) {
      if (!this.riders.isEmpty()) {
         Vec3 o = this.originNow();
         Vec3 d = this.lastOrigin == null ? Vec3.f_82478_ : o.m_82546_(this.lastOrigin);
         this.lastOrigin = o;

         for (CraneEntity.Rider r : this.riders) {
            Entity e = level.m_8791_(r.id);
            if (e != null && !e.m_213877_()) {
               if (r.player) {
                  e.f_19789_ = 0.0F;
                  double ty = o.f_82480_ + r.ry;
                  if (e instanceof ServerPlayer sp && (d.m_82556_() > 1.0E-8 || Math.abs(sp.m_20186_() - ty) > 0.05)) {
                     sp.f_8906_.m_9774_(sp.m_20185_() + d.f_82479_, ty, sp.m_20189_() + d.f_82481_, sp.m_146908_(), sp.m_146909_());
                  }
               } else {
                  e.m_7678_(o.f_82479_ + r.rx, o.f_82480_ + r.ry, o.f_82481_ + r.rz, e.m_146908_(), e.m_146909_());
                  e.m_20256_(Vec3.f_82478_);
                  e.f_19789_ = 0.0F;
               }
            }
         }
      }
   }

   private void finishEntities(ServerLevel level) {
      Vec3 o = this.originNow();

      for (CraneEntity.Rider r : this.riders) {
         Entity e = level.m_8791_(r.id);
         if (e != null && !e.m_213877_()) {
            if (r.player) {
               if (e instanceof ServerPlayer sp) {
                  Vec3 rel = sp.m_20182_().m_82546_(o);
                  sp.f_8906_.m_9774_(this.placeX + rel.f_82479_, this.placeY + rel.f_82480_, this.placeZ + rel.f_82481_, sp.m_146908_(), sp.m_146909_());
               }
            } else {
               e.m_7678_(this.placeX + r.rx, this.placeY + r.ry, this.placeZ + r.rz, e.m_146908_(), e.m_146909_());
               e.m_20242_(r.wasNoGravity);
               if (e instanceof Mob m) {
                  m.m_21557_(r.wasNoAi);
               }

               e.m_20256_(Vec3.f_82478_);
            }
         }
      }

      this.riders.clear();
      int dx = this.placeX - this.cargo.wx;
      int dy = this.placeY - this.cargo.wy;
      int dz = this.placeZ - this.cargo.wz;

      for (CompoundTag t : this.hanging) {
         for (String k : new String[]{"TileX", "TileY", "TileZ"}) {
            if (t.m_128441_(k)) {
               t.m_128405_(k, t.m_128451_(k) + (k.equals("TileX") ? dx : (k.equals("TileY") ? dy : dz)));
            }
         }

         ListTag pos = t.m_128437_("Pos", 6);
         if (pos.size() == 3) {
            ListTag np = new ListTag();
            np.add(DoubleTag.m_128500_(pos.m_128772_(0) + dx));
            np.add(DoubleTag.m_128500_(pos.m_128772_(1) + dy));
            np.add(DoubleTag.m_128500_(pos.m_128772_(2) + dz));
            t.m_128365_("Pos", np);
         }

         t.m_128473_("UUID");
         EntityType.m_20642_(t, level).ifPresent(level::m_7967_);
      }

      this.hanging.clear();
   }

   private void release(ServerPlayer player) {
      ServerLevel level = (ServerLevel)this.m_9236_();
      Vec3 h = this.hookPoint((Float)this.f_19804_.m_135370_(ROPE));
      int tx = (int)Math.round(h.f_82479_ + this.cargo.ax);
      int ty = (int)Math.round(h.f_82480_ + this.cargo.ay);
      int tz = (int)Math.round(h.f_82481_ + this.cargo.az);
      boolean blocked = ty < level.m_141937_() || ty + this.cargo.sy > level.m_151558_();

      for (int cx = tx >> 4; !blocked && cx <= tx + this.cargo.sx - 1 >> 4; cx++) {
         for (int cz = tz >> 4; cz <= tz + this.cargo.sz - 1 >> 4; cz++) {
            blocked |= !level.m_7232_(cx, cz);
         }
      }

      for (int i = 0; !blocked && i < this.cargo.cells.length; i++) {
         if (this.cargo.cells[i] != 0) {
            BlockPos p = this.cargo.worldPos(i, tx, ty, tz);
            blocked = level.m_8055_(p).m_60800_(level, p) < 0.0F;
         }
      }

      if (blocked) {
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_blocked"), true);
      } else {
         this.placing = true;
         this.placeIdx = 0;
         this.placeX = tx;
         this.placeY = ty;
         this.placeZ = tz;
         this.sendCargo(false);
         this.m_9236_().m_6263_(null, h.f_82479_, h.f_82480_, h.f_82481_, SoundEvents.f_12312_, SoundSource.NEUTRAL, 2.0F, 0.5F);
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_release_ok"), true);
      }
   }

   private void cargoTick() {
      if (this.m_9236_() instanceof ServerLevel level && this.cargo != null) {
         if (!this.placing) {
            this.carryEntities(level);
         }

         int budget = (Integer)ModCraneConfig.BLOCKS_PER_TICK.get();
         int done = 0;
         if (!this.clearing) {
            if (this.placing) {
               for (; this.placeIdx < this.cargo.cells.length && done < budget; this.placeIdx++) {
                  int v = this.cargo.cells[this.placeIdx];
                  if (v != 0) {
                     BlockPos p = this.cargo.worldPos(this.placeIdx, this.placeX, this.placeY, this.placeZ);
                     level.m_7731_(p, this.cargo.palette.get(v), 18);
                     CompoundTag data = this.cargo.blockData.get(this.placeIdx);
                     if (data != null) {
                        BlockEntity be = level.m_7702_(p);
                        if (be != null) {
                           CompoundTag t = data.m_6426_();
                           t.m_128405_("x", p.m_123341_());
                           t.m_128405_("y", p.m_123342_());
                           t.m_128405_("z", p.m_123343_());
                           be.m_142466_(t);
                           be.m_6596_();
                        }
                     }

                     done++;
                  }
               }

               if (this.placeIdx >= this.cargo.cells.length) {
                  this.finishEntities(level);
                  this.placing = false;
                  this.cargo = null;
                  this.f_19804_.m_135381_(HOLDING, false);
               }
            }
         } else {
            for (; this.clearIdx >= 0 && done < budget; this.clearIdx--) {
               if (this.cargo.cells[this.clearIdx] != 0) {
                  BlockPos p = this.cargo.worldPos(this.clearIdx, this.cargo.wx, this.cargo.wy, this.cargo.wz);
                  level.m_46747_(p);
                  level.m_7731_(p, Blocks.f_50016_.m_49966_(), 50);
                  done++;
               }
            }

            this.clearing = this.clearIdx >= 0;
         }
      }
   }

   private void set(EntityDataAccessor<Float> key, float value) {
      if (Math.abs((Float)this.f_19804_.m_135370_(key) - value) > 1.0E-4F) {
         this.f_19804_.m_135381_(key, value);
      }
   }

   public void pressButton(ServerPlayer player, int action) {
      if (action >= 0 && action <= 10 && player.m_20202_() == this) {
         this.action(player, action);
      }
   }

   private void action(ServerPlayer player, int action) {
      if (action == 0 || action == 1 || action == 10) {
         if (this.f_19797_ - this.lastOneShot < 10) {
            return;
         }

         this.lastOneShot = this.f_19797_;
      }

      if (action == 0) {
         boolean on = !this.isSirenOn();
         this.f_19804_.m_135381_(SIREN, on);
         player.m_5661_(Component.m_237115_(on ? "hud.beautifuldecor.crane_siren_on" : "hud.beautifuldecor.crane_siren_off"), true);
      } else if (action == 1) {
         boolean on = !this.isLightOn();
         this.f_19804_.m_135381_(LIGHT, on);
         this.m_9236_()
            .m_6263_(null, this.m_20185_(), this.m_20186_() + 50.0, this.m_20189_(), SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.8F, on ? 1.2F : 0.9F);
      } else if (action == 10) {
         this.toggleGrab(player);
      } else if (action >= 0 && action < this.pulse.length) {
         if (this.pulse[action] == 0) {
            this.m_9236_()
               .m_6263_(null, this.m_20185_(), this.m_20186_() + 50.0, this.m_20189_(), (SoundEvent)SoundEvents.f_12490_.get(), SoundSource.NEUTRAL, 0.4F, 1.0F);
         }

         this.pulse[action] = 6;
      }
   }

   private Vec3 headPoint(double left, double up, double forward) {
      double yaw = (Float)this.f_19804_.m_135370_(SLEW) * 0.017453292F;
      return new Vec3(
         this.m_20185_() - Mth.m_14031_((float)yaw) * forward + Mth.m_14089_((float)yaw) * left,
         this.m_20186_() + up,
         this.m_20189_() + Mth.m_14089_((float)yaw) * forward + Mth.m_14031_((float)yaw) * left
      );
   }

   public int buttonUnderCrosshair(Player player) {
      Vec3 eye = player.m_146892_();
      Vec3 look = player.m_20252_(1.0F);
      int best = -1;
      double bestScore = 1.0E9;

      for (double[] b : BUTTONS) {
         Vec3 p = this.headPoint(b[0], b[1], b[2]);
         double t = (p.f_82479_ - eye.f_82479_) * look.f_82479_ + (p.f_82480_ - eye.f_82480_) * look.f_82480_ + (p.f_82481_ - eye.f_82481_) * look.f_82481_;
         if (!(t < 0.05) && !(t > 4.0)) {
            double cx = eye.f_82479_ + look.f_82479_ * t - p.f_82479_;
            double cy = eye.f_82480_ + look.f_82480_ * t - p.f_82480_;
            double cz = eye.f_82481_ + look.f_82481_ * t - p.f_82481_;
            double score = Math.sqrt(cx * cx + cy * cy + cz * cz) / b[3];
            if (score < 1.0 && score < bestScore) {
               bestScore = score;
               best = (int)b[4];
            }
         }
      }

      return best;
   }

   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      if (player.m_20202_() == this) {
         if (hand == InteractionHand.MAIN_HAND && !player.m_36341_()) {
            int action = this.buttonUnderCrosshair(player);
            if (action < 0) {
               return InteractionResult.PASS;
            } else {
               if (!this.m_9236_().f_46443_ && player instanceof ServerPlayer sp) {
                  this.action(sp, action);
               }

               return InteractionResult.m_19078_(this.m_9236_().f_46443_);
            }
         } else {
            return InteractionResult.PASS;
         }
      } else if (player.m_36341_()) {
         if (this.cargo != null && !this.m_9236_().f_46443_) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_pick_loaded"), true);
            return InteractionResult.m_19078_(false);
         } else {
            if (!this.m_20160_() && !this.m_9236_().f_46443_) {
               if (!player.m_150110_().f_35937_) {
                  this.m_19983_(new ItemStack((ItemLike)ModItems.TOWER_CRANE.get()));
               }

               this.m_146870_();
            }

            return this.m_20160_() ? InteractionResult.PASS : InteractionResult.m_19078_(this.m_9236_().f_46443_);
         }
      } else if (!this.m_20160_()) {
         if (!this.m_9236_().f_46443_) {
            player.m_20329_(this);
            if (player instanceof ServerPlayer sp) {
               sp.m_5661_(Component.m_237115_("hud.beautifuldecor.crane_hint"), true);
            }
         }

         return InteractionResult.m_19078_(this.m_9236_().f_46443_);
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean canRiderInteract() {
      return true;
   }

   protected boolean m_7310_(Entity passenger) {
      return this.m_20197_().isEmpty();
   }

   public double m_6048_() {
      return 50.345;
   }

   public void m_19956_(Entity passenger, MoveFunction callback) {
      if (this.m_20363_(passenger)) {
         Vec3 p = this.headPoint(2.25, 50.345 + passenger.m_6049_(), 0.0);
         callback.m_20372_(passenger, p.f_82479_, p.f_82480_, p.f_82481_);
      }
   }

   public Vec3 m_7688_(LivingEntity passenger) {
      return new Vec3(this.m_20185_() + 3.6, this.m_20186_(), this.m_20189_());
   }

   public AABB m_6921_() {
      return this.m_20191_().m_82377_(64.0, 4.0, 64.0);
   }

   public boolean m_6087_() {
      return !this.m_213877_();
   }

   public boolean m_6094_() {
      return false;
   }

   protected void m_7378_(CompoundTag tag) {
      this.f_19804_.m_135381_(SLEW, tag.m_128457_("Slew"));
      this.f_19804_.m_135381_(TROLLEY, tag.m_128441_("Trolley") ? tag.m_128457_("Trolley") : 14.0F);
      this.f_19804_.m_135381_(ROPE, tag.m_128457_("Rope"));
      this.f_19804_.m_135381_(OPEN_X, tag.m_128441_("OpenX") ? tag.m_128457_("OpenX") : 6.0F);
      this.f_19804_.m_135381_(OPEN_Z, tag.m_128441_("OpenZ") ? tag.m_128457_("OpenZ") : 6.0F);
      this.f_19804_.m_135381_(SINK, tag.m_128457_("Sink"));
      this.f_19804_.m_135381_(LIGHT, tag.m_128471_("Light"));
      this.f_19804_.m_135381_(SIREN, tag.m_128471_("Siren"));
      if (tag.m_128441_("Cargo")) {
         this.cargo = CraneCargo.load(tag.m_128469_("Cargo"));
         this.clearing = tag.m_128471_("Clearing");
         this.clearIdx = tag.m_128451_("ClearIdx");
         this.f_19804_.m_135381_(HOLDING, true);

         for (Tag t : tag.m_128437_("Riders", 10)) {
            CompoundTag c = (CompoundTag)t;
            CraneEntity.Rider r = new CraneEntity.Rider();
            r.id = c.m_128342_("Id");
            r.rx = c.m_128459_("Rx");
            r.ry = c.m_128459_("Ry");
            r.rz = c.m_128459_("Rz");
            r.player = c.m_128471_("Player");
            r.wasNoAi = c.m_128471_("NoAi");
            r.wasNoGravity = c.m_128471_("NoGrav");
            this.riders.add(r);
         }

         for (Tag t : tag.m_128437_("Hanging", 10)) {
            this.hanging.add((CompoundTag)t);
         }
      }
   }

   protected void m_7380_(CompoundTag tag) {
      tag.m_128350_("Slew", (Float)this.f_19804_.m_135370_(SLEW));
      tag.m_128350_("Trolley", (Float)this.f_19804_.m_135370_(TROLLEY));
      tag.m_128350_("Rope", (Float)this.f_19804_.m_135370_(ROPE));
      tag.m_128350_("OpenX", (Float)this.f_19804_.m_135370_(OPEN_X));
      tag.m_128350_("OpenZ", (Float)this.f_19804_.m_135370_(OPEN_Z));
      tag.m_128350_("Sink", (Float)this.f_19804_.m_135370_(SINK));
      tag.m_128379_("Light", this.isLightOn());
      tag.m_128379_("Siren", this.isSirenOn());
      if (this.cargo != null) {
         tag.m_128365_("Cargo", this.cargo.save());
         tag.m_128379_("Clearing", this.clearing);
         tag.m_128405_("ClearIdx", this.clearIdx);
         ListTag rl = new ListTag();

         for (CraneEntity.Rider r : this.riders) {
            CompoundTag t = new CompoundTag();
            t.m_128362_("Id", r.id);
            t.m_128347_("Rx", r.rx);
            t.m_128347_("Ry", r.ry);
            t.m_128347_("Rz", r.rz);
            t.m_128379_("Player", r.player);
            t.m_128379_("NoAi", r.wasNoAi);
            t.m_128379_("NoGrav", r.wasNoGravity);
            rl.add(t);
         }

         tag.m_128365_("Riders", rl);
         ListTag hl = new ListTag();
         hl.addAll(this.hanging);
         tag.m_128365_("Hanging", hl);
      }
   }

   public ItemStack m_142340_() {
      return new ItemStack((ItemLike)ModItems.TOWER_CRANE.get());
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }

   private static final class Rider {
      UUID id;
      double rx;
      double ry;
      double rz;
      boolean player;
      boolean wasNoAi;
      boolean wasNoGravity;
   }
}
