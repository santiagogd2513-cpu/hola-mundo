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
   private static final EntityDataAccessor<Float> SLEW = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> TROLLEY = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> ROPE = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> OPEN_X = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> OPEN_Z = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> SINK = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> HOLDING = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> SIREN = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.BOOLEAN);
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
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(SLEW, 0.0F);
      this.entityData.define(TROLLEY, 14.0F);
      this.entityData.define(ROPE, 8.0F);
      this.entityData.define(OPEN_X, 6.0F);
      this.entityData.define(OPEN_Z, 6.0F);
      this.entityData.define(SINK, 0.0F);
      this.entityData.define(LIGHT, false);
      this.entityData.define(SIREN, false);
      this.entityData.define(HOLDING, false);
   }

   public void setSlew(float deg) {
      this.entityData.set(SLEW, Mth.wrapDegrees(deg));
      this.cur[0] = this.old[0] = (Float)this.entityData.get(SLEW);
   }

   public boolean isLightOn() {
      return (Boolean)this.entityData.get(LIGHT);
   }

   public boolean isHolding() {
      return (Boolean)this.entityData.get(HOLDING);
   }

   public boolean isSirenOn() {
      return (Boolean)this.entityData.get(SIREN);
   }

   public float visual(int i, float partial) {
      return i == 0 ? Mth.rotLerp(partial, this.old[0], this.cur[0]) : Mth.lerp(partial, this.old[i], this.cur[i]);
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide) {
         this.serverTick();
      }

      System.arraycopy(this.cur, 0, this.old, 0, 6);
      this.cur[0] = (Float)this.entityData.get(SLEW);
      this.cur[1] = (Float)this.entityData.get(TROLLEY);
      this.cur[2] = (Float)this.entityData.get(ROPE);
      this.cur[3] = (Float)this.entityData.get(OPEN_X);
      this.cur[4] = (Float)this.entityData.get(OPEN_Z);
      this.cur[5] = (Float)this.entityData.get(SINK);
   }

   private void serverTick() {
      Entity passenger = this.getFirstPassenger();
      float slew = (Float)this.entityData.get(SLEW);
      float trolley = (Float)this.entityData.get(TROLLEY);
      if (passenger instanceof ServerPlayer sp) {
         slew = Mth.wrapDegrees(slew - sp.xxa * 1.1F);
         trolley = (float)Mth.clamp(trolley + sp.zza * 0.14, 3.0, ((Integer)ModCraneConfig.JIB_MAX.get()).intValue());
      }

      this.set(SLEW, slew);
      this.set(TROLLEY, trolley);
      float rope = (Float)this.entityData.get(ROPE);
      float ox = (Float)this.entityData.get(OPEN_X);
      float oz = (Float)this.entityData.get(OPEN_Z);
      float sink = (Float)this.entityData.get(SINK);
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

      float ropeNew = (float)Mth.clamp(rope, 0.0, ((Integer)ModCraneConfig.ROPE_MAX.get()).intValue());
      if (ropeNew > (Float)this.entityData.get(ROPE) && this.cargo == null && this.ringBlocked(ropeNew, ox, oz)) {
         rope = (Float)this.entityData.get(ROPE);
      }

      this.set(OPEN_X, (float)Mth.clamp(ox, 2.0, ((Integer)ModCraneConfig.WIDTH_MAX.get()).intValue()));
      this.set(OPEN_Z, (float)Mth.clamp(oz, 2.0, ((Integer)ModCraneConfig.LENGTH_MAX.get()).intValue()));
      this.set(SINK, (float)Mth.clamp(sink, 0.0, ((Integer)ModCraneConfig.SINK_MAX.get()).intValue()));
      this.set(ROPE, (float)Mth.clamp(rope, 0.0, ((Integer)ModCraneConfig.ROPE_MAX.get()).intValue()));
      this.cargoTick();
      if (this.isSirenOn() && this.tickCount % 40 == 0) {
         this.level()
            .playSound(null, this.getX(), this.getY() + 50.0, this.getZ(), (SoundEvent)ModSounds.VEHICLE_SIREN.get(), SoundSource.NEUTRAL, 8.0F, 0.9F);
      }
   }

   private Vec3 hookPoint(float rope) {
      double yaw = (Float)this.entityData.get(SLEW) * 0.017453292F;
      double tr = ((Float)this.entityData.get(TROLLEY)).floatValue();
      return new Vec3(this.getX() - Mth.sin((float)yaw) * tr, this.getY() + 50.0 - rope, this.getZ() + Mth.cos((float)yaw) * tr);
   }

   public Vec3 hookVisual(float partial) {
      double yaw = this.visual(0, partial) * 0.017453292F;
      double tr = this.visual(1, partial);
      return new Vec3(
         this.getX() - Mth.sin((float)yaw) * tr, this.getY() + 50.0 - this.visual(2, partial), this.getZ() + Mth.cos((float)yaw) * tr
      );
   }

   private int[] footprint(Vec3 h, float ox, float oz) {
      int w = Math.round(ox);
      int l = Math.round(oz);
      return new int[]{(int)Math.floor(h.x - w / 2.0 + 0.5), (int)Math.floor(h.z - l / 2.0 + 0.5), w, l};
   }

   private boolean ringBlocked(float rope, float ox, float oz) {
      if (!(this.level() instanceof ServerLevel level)) {
         return false;
      } else {
         Vec3 var14 = this.hookPoint(rope);
         int[] f = this.footprint(var14, ox, oz);
         int y = (int)Math.floor(var14.y);
         MutableBlockPos p = new MutableBlockPos();

         for (int i = 0; i < Math.max(f[2], f[3]); i++) {
            for (int[] c : new int[][]{{i, 0}, {i, f[3] - 1}, {0, i}, {f[2] - 1, i}}) {
               if (c[0] < f[2] && c[1] < f[3]) {
                  p.set(f[0] + c[0], y, f[1] + c[1]);
                  if (!level.hasChunkAt(p) || !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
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
      ModMessages.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), new CraneCargoPacket(this.getId(), data));
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      if (this.cargo != null && !this.placing) {
         ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CraneCargoPacket(this.getId(), this.cargo.toPacket()));
      }
   }

   private void toggleGrab(ServerPlayer player) {
      if (this.clearing || this.placing) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_busy"), true);
      } else if (this.cargo == null) {
         this.grab(player);
      } else {
         this.release(player);
      }
   }

   private void grab(ServerPlayer player) {
      ServerLevel level = (ServerLevel)this.level();
      Vec3 h = this.hookPoint((Float)this.entityData.get(ROPE));
      int[] f = this.footprint(h, (Float)this.entityData.get(OPEN_X), (Float)this.entityData.get(OPEN_Z));
      int y0 = Math.max(level.getMinBuildHeight(), (int)Math.floor(h.y - (2.0 + ((Float)this.entityData.get(SINK)).floatValue())));

      for (int cx = f[0] >> 4; cx <= f[0] + f[2] - 1 >> 4; cx++) {
         for (int cz = f[1] >> 4; cz <= f[1] + f[3] - 1 >> 4; cz++) {
            if (!level.hasChunk(cx, cz)) {
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_unloaded"), true);
               return;
            }
         }
      }

      int top = Math.min(CraneCargo.topOf(level, f[0], f[1], f[2], f[3]), Math.min(y0 + (Integer)ModCraneConfig.CARRY_HEIGHT.get(), level.getMaxBuildHeight()));
      if (top - y0 <= 0) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_nothing"), true);
      } else {
         CraneCargo c = CraneCargo.capture(level, f[0], y0, f[1], f[2], top - y0, f[3], (Integer)ModCraneConfig.CARGO_MAX.get());
         if (c == null) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_too_big", new Object[]{ModCraneConfig.CARGO_MAX.get()}), true);
         } else if (c.count == 0) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_nothing"), true);
         } else {
            c.ax = f[0] - h.x;
            c.ay = y0 - h.y;
            c.az = f[1] - h.z;
            this.cargo = c;
            this.clearing = true;
            this.clearIdx = c.cells.length - 1;
            this.entityData.set(HOLDING, true);
            this.collectEntities(level, f[0], y0, f[1], f[2], top - y0, f[3]);
            this.lastOrigin = new Vec3(f[0], y0, f[1]);
            this.sendCargo(true);
            this.level().playSound(null, h.x, h.y, h.z, SoundEvents.PISTON_CONTRACT, SoundSource.NEUTRAL, 2.0F, 0.5F);
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_grab_ok", new Object[]{c.count}), true);
         }
      }
   }

   private void collectEntities(ServerLevel level, int x0, int y0, int z0, int w, int h, int l) {
      this.riders.clear();
      this.hanging.clear();
      AABB box = new AABB(x0, y0, z0, x0 + w, y0 + h, z0 + l);

      for (Entity e : level.getEntities((Entity)null, box, x -> x != this && !(x instanceof CraneEntity) && !x.isPassenger() && !x.isRemoved())) {
         if (e instanceof HangingEntity) {
            CompoundTag t = new CompoundTag();
            if (e.save(t)) {
               this.hanging.add(t);
               e.discard();
            }
         } else {
            CraneEntity.Rider r = new CraneEntity.Rider();
            r.id = e.getUUID();
            r.rx = e.getX() - x0;
            r.ry = e.getY() - y0;
            r.rz = e.getZ() - z0;
            r.player = e instanceof Player;
            if (!r.player) {
               r.wasNoGravity = e.isNoGravity();
               if (e instanceof Mob m) {
                  r.wasNoAi = m.isNoAi();
                  m.setNoAi(true);
               }

               e.setNoGravity(true);
               e.setDeltaMovement(Vec3.ZERO);
            }

            this.riders.add(r);
         }
      }
   }

   private Vec3 originNow() {
      return this.hookPoint((Float)this.entityData.get(ROPE)).add(this.cargo.ax, this.cargo.ay, this.cargo.az);
   }

   private void carryEntities(ServerLevel level) {
      if (!this.riders.isEmpty()) {
         Vec3 o = this.originNow();
         Vec3 d = this.lastOrigin == null ? Vec3.ZERO : o.subtract(this.lastOrigin);
         this.lastOrigin = o;

         for (CraneEntity.Rider r : this.riders) {
            Entity e = level.getEntity(r.id);
            if (e != null && !e.isRemoved()) {
               if (r.player) {
                  e.fallDistance = 0.0F;
                  double ty = o.y + r.ry;
                  if (e instanceof ServerPlayer sp && (d.lengthSqr() > 1.0E-8 || Math.abs(sp.getY() - ty) > 0.05)) {
                     sp.connection.teleport(sp.getX() + d.x, ty, sp.getZ() + d.z, sp.getYRot(), sp.getXRot());
                  }
               } else {
                  e.moveTo(o.x + r.rx, o.y + r.ry, o.z + r.rz, e.getYRot(), e.getXRot());
                  e.setDeltaMovement(Vec3.ZERO);
                  e.fallDistance = 0.0F;
               }
            }
         }
      }
   }

   private void finishEntities(ServerLevel level) {
      Vec3 o = this.originNow();

      for (CraneEntity.Rider r : this.riders) {
         Entity e = level.getEntity(r.id);
         if (e != null && !e.isRemoved()) {
            if (r.player) {
               if (e instanceof ServerPlayer sp) {
                  Vec3 rel = sp.position().subtract(o);
                  sp.connection.teleport(this.placeX + rel.x, this.placeY + rel.y, this.placeZ + rel.z, sp.getYRot(), sp.getXRot());
               }
            } else {
               e.moveTo(this.placeX + r.rx, this.placeY + r.ry, this.placeZ + r.rz, e.getYRot(), e.getXRot());
               e.setNoGravity(r.wasNoGravity);
               if (e instanceof Mob m) {
                  m.setNoAi(r.wasNoAi);
               }

               e.setDeltaMovement(Vec3.ZERO);
            }
         }
      }

      this.riders.clear();
      int dx = this.placeX - this.cargo.wx;
      int dy = this.placeY - this.cargo.wy;
      int dz = this.placeZ - this.cargo.wz;

      for (CompoundTag t : this.hanging) {
         for (String k : new String[]{"TileX", "TileY", "TileZ"}) {
            if (t.contains(k)) {
               t.putInt(k, t.getInt(k) + (k.equals("TileX") ? dx : (k.equals("TileY") ? dy : dz)));
            }
         }

         ListTag pos = t.getList("Pos", 6);
         if (pos.size() == 3) {
            ListTag np = new ListTag();
            np.add(DoubleTag.valueOf(pos.getDouble(0) + dx));
            np.add(DoubleTag.valueOf(pos.getDouble(1) + dy));
            np.add(DoubleTag.valueOf(pos.getDouble(2) + dz));
            t.put("Pos", np);
         }

         t.remove("UUID");
         EntityType.create(t, level).ifPresent(level::addFreshEntity);
      }

      this.hanging.clear();
   }

   private void release(ServerPlayer player) {
      ServerLevel level = (ServerLevel)this.level();
      Vec3 h = this.hookPoint((Float)this.entityData.get(ROPE));
      int tx = (int)Math.round(h.x + this.cargo.ax);
      int ty = (int)Math.round(h.y + this.cargo.ay);
      int tz = (int)Math.round(h.z + this.cargo.az);
      boolean blocked = ty < level.getMinBuildHeight() || ty + this.cargo.sy > level.getMaxBuildHeight();

      for (int cx = tx >> 4; !blocked && cx <= tx + this.cargo.sx - 1 >> 4; cx++) {
         for (int cz = tz >> 4; cz <= tz + this.cargo.sz - 1 >> 4; cz++) {
            blocked |= !level.hasChunk(cx, cz);
         }
      }

      for (int i = 0; !blocked && i < this.cargo.cells.length; i++) {
         if (this.cargo.cells[i] != 0) {
            BlockPos p = this.cargo.worldPos(i, tx, ty, tz);
            blocked = level.getBlockState(p).getDestroySpeed(level, p) < 0.0F;
         }
      }

      if (blocked) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_blocked"), true);
      } else {
         this.placing = true;
         this.placeIdx = 0;
         this.placeX = tx;
         this.placeY = ty;
         this.placeZ = tz;
         this.sendCargo(false);
         this.level().playSound(null, h.x, h.y, h.z, SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 2.0F, 0.5F);
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_release_ok"), true);
      }
   }

   private void cargoTick() {
      if (this.level() instanceof ServerLevel level && this.cargo != null) {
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
                     level.setBlock(p, this.cargo.palette.get(v), 18);
                     CompoundTag data = this.cargo.blockData.get(this.placeIdx);
                     if (data != null) {
                        BlockEntity be = level.getBlockEntity(p);
                        if (be != null) {
                           CompoundTag t = data.copy();
                           t.putInt("x", p.getX());
                           t.putInt("y", p.getY());
                           t.putInt("z", p.getZ());
                           be.load(t);
                           be.setChanged();
                        }
                     }

                     done++;
                  }
               }

               if (this.placeIdx >= this.cargo.cells.length) {
                  this.finishEntities(level);
                  this.placing = false;
                  this.cargo = null;
                  this.entityData.set(HOLDING, false);
               }
            }
         } else {
            for (; this.clearIdx >= 0 && done < budget; this.clearIdx--) {
               if (this.cargo.cells[this.clearIdx] != 0) {
                  BlockPos p = this.cargo.worldPos(this.clearIdx, this.cargo.wx, this.cargo.wy, this.cargo.wz);
                  level.removeBlockEntity(p);
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), 50);
                  done++;
               }
            }

            this.clearing = this.clearIdx >= 0;
         }
      }
   }

   private void set(EntityDataAccessor<Float> key, float value) {
      if (Math.abs((Float)this.entityData.get(key) - value) > 1.0E-4F) {
         this.entityData.set(key, value);
      }
   }

   public void pressButton(ServerPlayer player, int action) {
      if (action >= 0 && action <= 10 && player.getVehicle() == this) {
         this.action(player, action);
      }
   }

   private void action(ServerPlayer player, int action) {
      if (action == 0 || action == 1 || action == 10) {
         if (this.tickCount - this.lastOneShot < 10) {
            return;
         }

         this.lastOneShot = this.tickCount;
      }

      if (action == 0) {
         boolean on = !this.isSirenOn();
         this.entityData.set(SIREN, on);
         player.displayClientMessage(Component.translatable(on ? "hud.beautifuldecor.crane_siren_on" : "hud.beautifuldecor.crane_siren_off"), true);
      } else if (action == 1) {
         boolean on = !this.isLightOn();
         this.entityData.set(LIGHT, on);
         this.level()
            .playSound(null, this.getX(), this.getY() + 50.0, this.getZ(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.8F, on ? 1.2F : 0.9F);
      } else if (action == 10) {
         this.toggleGrab(player);
      } else if (action >= 0 && action < this.pulse.length) {
         if (this.pulse[action] == 0) {
            this.level()
               .playSound(null, this.getX(), this.getY() + 50.0, this.getZ(), (SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.NEUTRAL, 0.4F, 1.0F);
         }

         this.pulse[action] = 6;
      }
   }

   private Vec3 headPoint(double left, double up, double forward) {
      double yaw = (Float)this.entityData.get(SLEW) * 0.017453292F;
      return new Vec3(
         this.getX() - Mth.sin((float)yaw) * forward + Mth.cos((float)yaw) * left,
         this.getY() + up,
         this.getZ() + Mth.cos((float)yaw) * forward + Mth.sin((float)yaw) * left
      );
   }

   public int buttonUnderCrosshair(Player player) {
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getViewVector(1.0F);
      int best = -1;
      double bestScore = 1.0E9;

      for (double[] b : BUTTONS) {
         Vec3 p = this.headPoint(b[0], b[1], b[2]);
         double t = (p.x - eye.x) * look.x + (p.y - eye.y) * look.y + (p.z - eye.z) * look.z;
         if (!(t < 0.05) && !(t > 4.0)) {
            double cx = eye.x + look.x * t - p.x;
            double cy = eye.y + look.y * t - p.y;
            double cz = eye.z + look.z * t - p.z;
            double score = Math.sqrt(cx * cx + cy * cy + cz * cz) / b[3];
            if (score < 1.0 && score < bestScore) {
               bestScore = score;
               best = (int)b[4];
            }
         }
      }

      return best;
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (player.getVehicle() == this) {
         if (hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
            int action = this.buttonUnderCrosshair(player);
            if (action < 0) {
               return InteractionResult.PASS;
            } else {
               if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
                  this.action(sp, action);
               }

               return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
         } else {
            return InteractionResult.PASS;
         }
      } else if (player.isSecondaryUseActive()) {
         if (this.cargo != null && !this.level().isClientSide) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_pick_loaded"), true);
            return InteractionResult.sidedSuccess(false);
         } else {
            if (!this.isVehicle() && !this.level().isClientSide) {
               if (!player.getAbilities().instabuild) {
                  this.spawnAtLocation(new ItemStack((ItemLike)ModItems.TOWER_CRANE.get()));
               }

               this.discard();
            }

            return this.isVehicle() ? InteractionResult.PASS : InteractionResult.sidedSuccess(this.level().isClientSide);
         }
      } else if (!this.isVehicle()) {
         if (!this.level().isClientSide) {
            player.startRiding(this);
            if (player instanceof ServerPlayer sp) {
               sp.displayClientMessage(Component.translatable("hud.beautifuldecor.crane_hint"), true);
            }
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean canRiderInteract() {
      return true;
   }

   protected boolean canAddPassenger(Entity passenger) {
      return this.getPassengers().isEmpty();
   }

   public double getPassengersRidingOffset() {
      return 50.345;
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         Vec3 p = this.headPoint(2.25, 50.345 + passenger.getMyRidingOffset(), 0.0);
         callback.accept(passenger, p.x, p.y, p.z);
      }
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      return new Vec3(this.getX() + 3.6, this.getY(), this.getZ());
   }

   public AABB getBoundingBoxForCulling() {
      return this.getBoundingBox().inflate(64.0, 4.0, 64.0);
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean isPushable() {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(SLEW, tag.getFloat("Slew"));
      this.entityData.set(TROLLEY, tag.contains("Trolley") ? tag.getFloat("Trolley") : 14.0F);
      this.entityData.set(ROPE, tag.getFloat("Rope"));
      this.entityData.set(OPEN_X, tag.contains("OpenX") ? tag.getFloat("OpenX") : 6.0F);
      this.entityData.set(OPEN_Z, tag.contains("OpenZ") ? tag.getFloat("OpenZ") : 6.0F);
      this.entityData.set(SINK, tag.getFloat("Sink"));
      this.entityData.set(LIGHT, tag.getBoolean("Light"));
      this.entityData.set(SIREN, tag.getBoolean("Siren"));
      if (tag.contains("Cargo")) {
         this.cargo = CraneCargo.load(tag.getCompound("Cargo"));
         this.clearing = tag.getBoolean("Clearing");
         this.clearIdx = tag.getInt("ClearIdx");
         this.entityData.set(HOLDING, true);

         for (Tag t : tag.getList("Riders", 10)) {
            CompoundTag c = (CompoundTag)t;
            CraneEntity.Rider r = new CraneEntity.Rider();
            r.id = c.getUUID("Id");
            r.rx = c.getDouble("Rx");
            r.ry = c.getDouble("Ry");
            r.rz = c.getDouble("Rz");
            r.player = c.getBoolean("Player");
            r.wasNoAi = c.getBoolean("NoAi");
            r.wasNoGravity = c.getBoolean("NoGrav");
            this.riders.add(r);
         }

         for (Tag t : tag.getList("Hanging", 10)) {
            this.hanging.add((CompoundTag)t);
         }
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("Slew", (Float)this.entityData.get(SLEW));
      tag.putFloat("Trolley", (Float)this.entityData.get(TROLLEY));
      tag.putFloat("Rope", (Float)this.entityData.get(ROPE));
      tag.putFloat("OpenX", (Float)this.entityData.get(OPEN_X));
      tag.putFloat("OpenZ", (Float)this.entityData.get(OPEN_Z));
      tag.putFloat("Sink", (Float)this.entityData.get(SINK));
      tag.putBoolean("Light", this.isLightOn());
      tag.putBoolean("Siren", this.isSirenOn());
      if (this.cargo != null) {
         tag.put("Cargo", this.cargo.save());
         tag.putBoolean("Clearing", this.clearing);
         tag.putInt("ClearIdx", this.clearIdx);
         ListTag rl = new ListTag();

         for (CraneEntity.Rider r : this.riders) {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", r.id);
            t.putDouble("Rx", r.rx);
            t.putDouble("Ry", r.ry);
            t.putDouble("Rz", r.rz);
            t.putBoolean("Player", r.player);
            t.putBoolean("NoAi", r.wasNoAi);
            t.putBoolean("NoGrav", r.wasNoGravity);
            rl.add(t);
         }

         tag.put("Riders", rl);
         ListTag hl = new ListTag();
         hl.addAll(this.hanging);
         tag.put("Hanging", hl);
      }
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.TOWER_CRANE.get());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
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
