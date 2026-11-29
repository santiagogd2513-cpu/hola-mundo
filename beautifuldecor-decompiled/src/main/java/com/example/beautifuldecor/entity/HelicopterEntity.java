package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import com.example.beautifuldecor.item.HoseItem;
import com.example.beautifuldecor.item.PumpNozzleItem;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class HelicopterEntity extends Entity implements PaintableVehicle, HasVehicleStorage, SkinnableVehicle, FuelVehicle {
   public static final float MAX_SPEED = 0.833F;
   public static final float REVERSE_SPEED = 0.3F;
   public static final float CLIMB_SPEED = 0.25F;
   public static final float YAW_RATE = 3.2F;
   public static final double EXIT_MAX_HEIGHT = 2.0;
   public static final float TAKEOFF_RPM = 0.6F;
   public static final int SEATS = 4;
   private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_BODY = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_HANDLE = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_RIM = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<String> PAINT_EXTRA = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<Float> CRASH_CAP = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Integer> CRASH_SEQ = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Boolean> SIREN = SynchedEntityData.m_135353_(HelicopterEntity.class, EntityDataSerializers.f_135035_);
   private static final double[] SIREN_BUTTON = new double[]{0.1875, 1.0, 0.46875};
   private static final double[] LIGHT_BUTTON = new double[]{0.0, 1.0, 0.46875};
   private static final float SPOOL_UP = 0.0055F;
   private static final float SPOOL_DOWN = 0.004F;
   private static final double AUTOROTATE_FALL = 0.3;
   private static final float UNLOADED_LIMIT = 0.7F;
   private static final double[][] SEATS_POS = new double[][]{{0.375, 0.0}, {-0.375, 0.0}, {0.375, -0.875}, {-0.375, -0.875}};
   private int lerpSteps;
   private double lerpX;
   private double lerpY;
   private double lerpZ;
   private double lerpYRot;
   private double lerpXRot;
   private double velX;
   private double velY;
   private double velZ;
   private boolean inForward;
   private boolean inBack;
   private boolean inLeft;
   private boolean inRight;
   private boolean inUp;
   private boolean inDown;
   private float rpm;
   private float rpmO;
   private float rotorAngle;
   private float rotorAngleO;
   private float tailAngle;
   private float tailAngleO;
   private float pitchVis;
   private float pitchVisO;
   private float rollVis;
   private float rollVisO;
   private float yawDelta;
   private float visualForward;
   private float visualSpeed;
   private float visualClimb;
   @Nullable
   private int[] paintPreview;
   private final PaintExtras paintExtras = new PaintExtras();
   private Vec3 lastRiddenVelocity = Vec3.f_82478_;
   private boolean wasRidden;
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(1.5, 6.81, -1.6, 2.88);
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.AVIATION.get(), 16000, 25.0);
   private final SpeedChunks.Tracker chunkTracker = new SpeedChunks.Tracker();
   private int crashSeen = -2147483648;
   private final SimpleContainer storage;

   public boolean isLightOn() {
      return (Boolean)this.f_19804_.m_135370_(LIGHT);
   }

   @Override
   public int skinCount() {
      return 4;
   }

   @Override
   public String skinKey(int skin) {
      return "skin.beautifuldecor.helicopter." + skin;
   }

   @Override
   public int getSkin() {
      return (Integer)this.f_19804_.m_135370_(SKIN);
   }

   @Override
   public void setSkin(int skin) {
      this.f_19804_.m_135381_(SKIN, Math.max(0, Math.min(this.skinCount() - 1, skin)));
      if (!this.hasSiren()) {
         this.f_19804_.m_135381_(SIREN, Boolean.FALSE);
      }
   }

   public boolean hasSiren() {
      int skin = this.getSkin();
      return skin == 1 || skin == 2;
   }

   @Override
   public boolean isSirenOn() {
      return this.hasSiren() && (Boolean)this.f_19804_.m_135370_(SIREN);
   }

   private void toggleSiren(ServerPlayer player) {
      boolean on = !this.isSirenOn();
      this.f_19804_.m_135381_(SIREN, on);
      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.6F, on ? 1.3F : 0.8F);
      player.m_5661_(Component.m_237115_(on ? "hud.beautifuldecor.siren_on" : "hud.beautifuldecor.siren_off"), true);
   }

   private void toggleLight(ServerPlayer player) {
      boolean on = !this.isLightOn();
      this.f_19804_.m_135381_(LIGHT, on);
      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.8F, on ? 1.2F : 0.9F);
      player.m_5661_(Component.m_237115_(on ? "hud.beautifuldecor.motorcycle_light_on" : "hud.beautifuldecor.motorcycle_light_off"), true);
   }

   private boolean lookingAt(Player player, double lx, double ly, double lz, double r) {
      float yaw = this.m_146908_() * 0.017453292F;
      double px = this.m_20185_() - Mth.m_14031_(yaw) * lz + Mth.m_14089_(yaw) * lx;
      double py = this.m_20186_() + ly;
      double pz = this.m_20189_() + Mth.m_14089_(yaw) * lz + Mth.m_14031_(yaw) * lx;
      Vec3 eye = player.m_146892_();
      Vec3 look = player.m_20252_(1.0F);
      double t = (px - eye.f_82479_) * look.f_82479_ + (py - eye.f_82480_) * look.f_82480_ + (pz - eye.f_82481_) * look.f_82481_;
      if (!(t < 0.05) && !(t > 4.0)) {
         double cx = eye.f_82479_ + look.f_82479_ * t - px;
         double cy = eye.f_82480_ + look.f_82480_ * t - py;
         double cz = eye.f_82481_ + look.f_82481_ * t - pz;
         return cx * cx + cy * cy + cz * cz < r * r;
      } else {
         return false;
      }
   }

   public boolean canRiderInteract() {
      return true;
   }

   public HelicopterEntity(EntityType<? extends HelicopterEntity> type, Level level) {
      super(type, level);
      this.f_19811_ = true;
      this.storage = new VehicleStorage.Box(this, 3);
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(CARGO, 0);
      this.f_19804_.m_135372_(CRASH_CAP, 0.0F);
      this.f_19804_.m_135372_(FUEL, -1);
      this.f_19804_.m_135372_(CRASH_SEQ, 0);
      this.f_19804_.m_135372_(LIGHT, Boolean.FALSE);
      this.f_19804_.m_135372_(SKIN, 0);
      this.f_19804_.m_135372_(SIREN, Boolean.FALSE);
      this.f_19804_.m_135372_(PAINT_BODY, -1);
      this.f_19804_.m_135372_(PAINT_HANDLE, -1);
      this.f_19804_.m_135372_(PAINT_RIM, -1);
      this.f_19804_.m_135372_(PAINT_EXTRA, "");
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.HELICOPTER;
   }

   @Override
   public int getPaintRaw(int channel) {
      return switch (channel) {
         case 0 -> this.f_19804_.m_135370_(PAINT_BODY);
         case 1 -> this.f_19804_.m_135370_(PAINT_HANDLE);
         case 2 -> this.f_19804_.m_135370_(PAINT_RIM);
         default -> channel >= 3 ? this.paintExtras.get((String)this.f_19804_.m_135370_(PAINT_EXTRA), channel - 3) : -1;
      };
   }

   @Override
   public void setPaintRaw(int channel, int rgbOrOriginal) {
      int value = VehiclePaint.clean(this.paintKind(), channel, rgbOrOriginal);
      switch (channel) {
         case 0:
            this.f_19804_.m_135381_(PAINT_BODY, value);
            break;
         case 1:
            this.f_19804_.m_135381_(PAINT_HANDLE, value);
            break;
         case 2:
            this.f_19804_.m_135381_(PAINT_RIM, value);
            break;
         default:
            if (channel >= 3 && channel < 17) {
               this.f_19804_.m_135381_(PAINT_EXTRA, PaintExtras.with((String)this.f_19804_.m_135370_(PAINT_EXTRA), channel - 3, value));
            }
      }
   }

   @Nullable
   @Override
   public int[] getPaintPreview() {
      return this.paintPreview;
   }

   @Override
   public void setPaintPreview(@Nullable int[] colors) {
      this.paintPreview = colors == null ? null : (int[])colors.clone();
   }

   protected boolean m_7310_(Entity passenger) {
      return this.m_20197_().size() < 4;
   }

   @Nullable
   public LivingEntity m_6688_() {
      return this.m_146895_() instanceof LivingEntity living ? living : null;
   }

   public double m_6048_() {
      return 0.37;
   }

   public void m_19956_(Entity passenger, MoveFunction callback) {
      if (this.m_20363_(passenger)) {
         int index = Math.min(this.m_20197_().indexOf(passenger), 3);
         double side = SEATS_POS[index][0];
         double forward = SEATS_POS[index][1];
         float yawRad = this.m_146908_() * 0.017453292F;
         double ox = Mth.m_14089_(yawRad) * side - Mth.m_14031_(yawRad) * forward;
         double oz = Mth.m_14031_(yawRad) * side + Mth.m_14089_(yawRad) * forward;
         double y = this.m_20186_() + this.m_6048_() + passenger.m_6049_();
         callback.m_20372_(passenger, this.m_20185_() + ox, y, this.m_20189_() + oz);
      }
   }

   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      if (player.m_21120_(hand).m_41720_() instanceof HoseItem) {
         return HoseItem.onTarget(player, hand, player.m_21120_(hand), this);
      } else if (player.m_21120_(hand).m_41720_() instanceof PumpNozzleItem) {
         return PumpNozzleItem.onTarget(player, hand, player.m_21120_(hand), this);
      } else if (player.m_20202_() == this && hand == InteractionHand.MAIN_HAND && !player.m_36341_()) {
         boolean light = this.lookingAt(player, LIGHT_BUTTON[0], LIGHT_BUTTON[1], LIGHT_BUTTON[2], 0.2);
         boolean siren = !light && this.hasSiren() && this.lookingAt(player, SIREN_BUTTON[0], SIREN_BUTTON[1], SIREN_BUTTON[2], 0.15);
         if (!light && !siren) {
            return InteractionResult.PASS;
         } else {
            if (!this.m_9236_().f_46443_ && player instanceof ServerPlayer sp) {
               if (light) {
                  this.toggleLight(sp);
               } else {
                  this.toggleSiren(sp);
               }
            }

            return InteractionResult.m_19078_(this.m_9236_().f_46443_);
         }
      } else if (player.m_36341_()) {
         if (!this.m_20160_()) {
            if (!this.m_9236_().f_46443_) {
               this.pickUp(player);
            }

            return InteractionResult.m_19078_(this.m_9236_().f_46443_);
         } else {
            return InteractionResult.PASS;
         }
      } else if (this.m_9236_().f_46443_) {
         return InteractionResult.SUCCESS;
      } else if (player.m_20329_(this)) {
         if (this.m_6688_() == player) {
            this.m_9236_()
               .m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), (SoundEvent)ModSounds.HELICOPTER_START.get(), SoundSource.NEUTRAL, 1.6F, 1.0F);
         }

         return InteractionResult.CONSUME;
      } else {
         return InteractionResult.PASS;
      }
   }

   private void pickUp(Player player) {
      ItemStack stack = VehiclePaint.carry(this, this.m_142340_());
      if (!player.m_150110_().f_35937_ && !player.m_150109_().m_36054_(stack)) {
         this.m_19983_(stack);
      }

      this.m_146870_();
   }

   public boolean m_6469_(DamageSource source, float amount) {
      if (!this.m_213877_() && !this.m_9236_().f_46443_) {
         if (source.m_7639_() instanceof Player player && !this.m_20160_()) {
            if (!player.m_150110_().f_35937_) {
               this.m_19983_(VehiclePaint.carry(this, this.m_142340_()));
            }

            this.m_146870_();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public ItemStack m_142340_() {
      return new ItemStack((ItemLike)ModItems.HELICOPTER.get());
   }

   public double heightAboveGround(double max) {
      AABB box = this.m_20191_();

      for (double d = 0.0; d <= max; d += 0.25) {
         AABB lowered = box.m_82386_(0.0, -d - 0.01, 0.0);
         if (!this.m_9236_().m_45756_(this, lowered) || this.m_9236_().m_46855_(lowered)) {
            return d;
         }
      }

      return max + 1.0;
   }

   public boolean canExit() {
      return this.heightAboveGround(2.5) <= 2.0;
   }

   public void requestExit(ServerPlayer player) {
      if (this.m_20363_(player)) {
         if (!this.canExit()) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.helicopter_exit_blocked"), true);
         } else {
            player.m_8127_();
         }
      }
   }

   public Vec3 m_7688_(LivingEntity passenger) {
      float yawRad = this.m_146908_() * 0.017453292F;
      double leftX = Mth.m_14089_(yawRad);
      double leftZ = Mth.m_14031_(yawRad);

      for (double side : new double[]{2.2, -2.2, 3.0, -3.0}) {
         Vec3 base = new Vec3(this.m_20185_() + leftX * side, this.m_20186_(), this.m_20189_() + leftZ * side);

         for (double lift : new double[]{0.0, 1.0}) {
            Vec3 best = null;

            for (double dy = lift; dy >= -2.5; dy -= 0.25) {
               Vec3 target = base.m_82520_(0.0, dy, 0.0);
               AABB box = passenger.m_20191_().m_82383_(target.m_82546_(passenger.m_20182_()));
               if (!this.m_9236_().m_45756_(passenger, box)) {
                  break;
               }

               best = target;
            }

            if (best != null) {
               return best;
            }
         }
      }

      return super.m_7688_(passenger);
   }

   public void m_6478_(MoverType type, Vec3 delta) {
      VehicleHull.refresh(this, HULL);
      super.m_6478_(type, delta);
      VehicleHull.fixPosition(this, HULL);
   }

   public void m_8119_() {
      super.m_8119_();
      this.syncCargo();
      this.tickLerp();
      VehicleLights.update(this, this.isLightOn(), true);
      if (this.m_6109_()) {
         this.flyTick();
      } else if (!this.m_9236_().f_46443_ && !this.m_20160_()) {
         this.freeTick();
      } else {
         this.m_20256_(Vec3.f_82478_);
         if (!this.m_9236_().f_46443_) {
            this.lastRiddenVelocity = new Vec3(this.m_20185_() - this.f_19854_, this.m_20186_() - this.f_19855_, this.m_20189_() - this.f_19856_);
            this.wasRidden = true;
         }
      }

      this.updateVisuals();
      VehicleHull.refresh(this, HULL);
      if (!this.m_9236_().f_46443_) {
         VehicleImpact.tick(this, VehicleImpact.HELICOPTER, this.m_6688_());
         this.crashCheck();
         SpeedChunks.tick(this.chunkTracker, this);
         this.fuelTick();
         VehicleImpact.rotor(this, this.m_6688_(), this.getRpm(), 4.6, 2.9);
      }
   }

   private void tickLerp() {
      if (this.m_6109_()) {
         this.lerpSteps = 0;
         this.m_217006_(this.m_20185_(), this.m_20186_(), this.m_20189_());
      }

      if (this.lerpSteps > 0) {
         double x = this.m_20185_() + (this.lerpX - this.m_20185_()) / this.lerpSteps;
         double y = this.m_20186_() + (this.lerpY - this.m_20186_()) / this.lerpSteps;
         double z = this.m_20189_() + (this.lerpZ - this.m_20189_()) / this.lerpSteps;
         double yawDiff = Mth.m_14175_(this.lerpYRot - this.m_146908_());
         this.m_146922_(this.m_146908_() + (float)yawDiff / this.lerpSteps);
         this.m_146926_(this.m_146909_() + (float)(this.lerpXRot - this.m_146909_()) / this.lerpSteps);
         this.lerpSteps--;
         this.m_6034_(x, y, z);
         this.m_19915_(this.m_146908_(), this.m_146909_());
      }
   }

   public void m_6453_(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      this.lerpX = x;
      this.lerpY = y;
      this.lerpZ = z;
      this.lerpYRot = yRot;
      this.lerpXRot = xRot;
      this.lerpSteps = 10;
   }

   private void freeTick() {
      Vec3 motion = this.m_20184_();
      if (this.wasRidden) {
         this.wasRidden = false;
         motion = this.lastRiddenVelocity.m_82490_(0.9);
      }

      boolean grounded = this.m_20096_();
      double friction = grounded ? 0.7 : 0.97;
      double vx = motion.f_82479_ * friction;
      double vz = motion.f_82481_ * friction;
      if (Math.abs(vx) < 0.004) {
         vx = 0.0;
      }

      if (Math.abs(vz) < 0.004) {
         vz = 0.0;
      }

      double vy = grounded ? -0.04 : Math.max(motion.f_82480_ - 0.03, -0.3);
      this.m_20334_(vx, vy, vz);
      if (vx != 0.0 || vz != 0.0 || !grounded) {
         this.m_6478_(MoverType.SELF, this.m_20184_());
      }
   }

   public void setRiderInput(boolean forward, boolean back, boolean left, boolean right, boolean up, boolean down) {
      this.inForward = forward;
      this.inBack = back;
      this.inLeft = left;
      this.inRight = right;
      this.inUp = up;
      this.inDown = down;
   }

   private float loadFactor() {
      return FlightPhysics.heliLoad((Integer)this.f_19804_.m_135370_(CARGO));
   }

   private void syncCargo() {
      if (!this.m_9236_().f_46443_ && this.hasStorage() && this.f_19797_ % 20 == 0) {
         int items = 0;
         SimpleContainer box = this.getStorage();

         for (int i = 0; i < box.m_6643_(); i++) {
            items += box.m_8020_(i).m_41613_();
         }

         if (items != (Integer)this.f_19804_.m_135370_(CARGO)) {
            this.f_19804_.m_135381_(CARGO, items);
         }
      }
   }

   @Override
   public FuelVehicle.Spec fuelSpec() {
      return FUEL_SPEC;
   }

   @Override
   public int fuelRaw() {
      return (Integer)this.f_19804_.m_135370_(FUEL);
   }

   @Override
   public void setFuelRaw(int mb) {
      this.f_19804_.m_135381_(FUEL, mb);
   }

   private void fuelTick() {
      double load = Math.max(Math.hypot(this.visualSpeed, this.visualClimb) / 0.8330000042915344, 0.45 * this.rpm);
      FuelSystem.tick(this, this, load, 1.0);
   }

   private void crashCheck() {
      if (this.m_6688_() != null && this.m_9236_() instanceof ServerLevel sl) {
         Vec3 var5 = new Vec3(this.m_20185_() - this.f_19854_, 0.0, this.m_20189_() - this.f_19856_);
         double cap = VehicleCrash.process(
            sl,
            this,
            VehicleCrash.boxes(this),
            var5,
            3000.0 + 80.0 * this.m_20197_().size(),
            this.m_20096_() ? VehicleCrash.Mode.GROUND : VehicleCrash.Mode.STRICT,
            5.0
         );
         if (cap >= 0.0) {
            this.f_19804_.m_135381_(CRASH_CAP, (float)cap);
            this.f_19804_.m_135381_(CRASH_SEQ, (Integer)this.f_19804_.m_135370_(CRASH_SEQ) + 1);
         }
      }
   }

   private void applyCrashCap() {
      int seq = (Integer)this.f_19804_.m_135370_(CRASH_SEQ);
      if (this.crashSeen == -2147483648) {
         this.crashSeen = seq;
      } else if (seq != this.crashSeen) {
         this.crashSeen = seq;
         double cap = ((Float)this.f_19804_.m_135370_(CRASH_CAP)).floatValue();
         double h = Math.hypot(this.velX, this.velZ);
         if (h > cap && h > 1.0E-6) {
            this.velX *= cap / h;
            this.velZ *= cap / h;
         }
      }
   }

   private void flyTick() {
      this.applyCrashCap();
      Level level = this.m_9236_();
      boolean powered = this.rpm >= 0.6F;
      float power = Mth.m_14036_((this.rpm - 0.6F) / 0.39999998F, 0.0F, 1.0F);
      float steer = (this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F);
      float turn = powered ? steer * 3.2F * power : 0.0F;
      this.m_146922_(this.m_146908_() + turn);
      this.yawDelta = turn;
      float yawRad = this.m_146908_() * 0.017453292F;
      double hx = -Mth.m_14031_(yawRad);
      double hz = Mth.m_14089_(yawRad);
      double lx = Mth.m_14089_(yawRad);
      double lz = Mth.m_14031_(yawRad);
      double forward = this.velX * hx + this.velZ * hz;
      double lateral = this.velX * lx + this.velZ * lz;
      double target = 0.0;
      if (powered) {
         target = this.inForward && !this.inBack ? 0.8330000042915344 : (this.inBack && !this.inForward ? -0.30000001192092896 : 0.0);
         if (this.m_20096_()) {
            target *= 0.2;
         }
      }

      double accel = !this.inForward && !this.inBack ? 0.006 : 0.009;
      if (target * forward < 0.0) {
         accel = 0.012;
      }

      accel /= this.loadFactor();
      forward += Mth.m_14008_(target - forward, -accel, accel);
      lateral *= 0.94;
      if (forward > 0.699999988079071) {
         double look = 10.0 + forward * 6.0;
         BlockPos ahead = new BlockPos(Mth.m_14107_(this.m_20185_() + hx * look), Mth.m_14107_(this.m_20186_()), Mth.m_14107_(this.m_20189_() + hz * look));
         if (!level.m_46805_(ahead)) {
            forward = Math.max(0.699999988079071, forward - 0.3);
         }
      }

      this.velX = hx * forward + lx * lateral;
      this.velZ = hz * forward + lz * lateral;
      double climbTarget;
      if (!powered) {
         climbTarget = this.m_20096_() ? -0.04 : -0.3;
      } else if (this.inUp && !this.inDown) {
         float margin = FlightPhysics.heliLiftMargin(this.loadFactor());
         climbTarget = 0.25F * margin * FlightPhysics.heliRpmFactor(this.rpm, 0.6F, margin);
      } else if (this.inDown && !this.inUp) {
         climbTarget = -0.25;
      } else {
         float margin = FlightPhysics.heliLiftMargin(this.loadFactor());
         climbTarget = margin < 0.3F && !this.m_20096_() ? -(0.3F - margin) * 0.15 : 0.0;
      }

      if (climbTarget > 0.0 && this.m_20186_() + this.m_20206_() + 1.0 >= level.m_151558_()) {
         climbTarget = 0.0;
      }

      this.velY = this.velY + Mth.m_14008_(climbTarget - this.velY, -0.03, 0.012 / this.loadFactor());
      this.m_20334_(this.velX, this.velY, this.velZ);
      this.m_6478_(MoverType.SELF, this.m_20184_());
      Vec3 after = this.m_20184_();
      this.velX = after.f_82479_;
      this.velY = after.f_82480_;
      this.velZ = after.f_82481_;
      if (this.f_19862_) {
         this.velX *= 0.5;
         this.velZ *= 0.5;
      }
   }

   private void updateVisuals() {
      double dx = this.m_20185_() - this.f_19854_;
      double dz = this.m_20189_() - this.f_19856_;
      float yawRad = this.m_146908_() * 0.017453292F;
      this.visualForward = (float)(dx * -Mth.m_14031_(yawRad) + dz * Mth.m_14089_(yawRad));
      float lateral = (float)(dx * Mth.m_14089_(yawRad) + dz * Mth.m_14031_(yawRad));
      this.visualSpeed = (float)Math.sqrt(dx * dx + dz * dz);
      this.visualClimb = (float)(this.m_20186_() - this.f_19855_);
      if (!this.m_6109_()) {
         this.yawDelta = Mth.m_14177_(this.m_146908_() - this.f_19859_);
      }

      this.rpmO = this.rpm;
      float targetRpm = this.m_20160_() && !this.fuelEmpty() ? 1.0F : 0.0F;
      this.rpm = this.rpm < targetRpm ? Math.min(targetRpm, this.rpm + 0.0055F) : Math.max(targetRpm, this.rpm - 0.004F);
      this.rotorAngleO = this.rotorAngle;
      this.tailAngleO = this.tailAngle;
      this.rotorAngle = this.rotorAngle + this.rpm * 0.95F;
      this.tailAngle = this.tailAngle + this.rpm * 1.6F;
      if (this.rotorAngle > 6.2831855F) {
         this.rotorAngle -= 6.2831855F;
         this.rotorAngleO -= 6.2831855F;
      }

      if (this.tailAngle > 6.2831855F) {
         this.tailAngle -= 6.2831855F;
         this.tailAngleO -= 6.2831855F;
      }

      this.pitchVisO = this.pitchVis;
      this.rollVisO = this.rollVis;
      float pitchTarget = Mth.m_14036_(this.visualForward / 0.833F * 12.0F, -7.0F, 12.0F);
      float rollTarget = Mth.m_14036_(-this.yawDelta * 2.2F + lateral * 18.0F, -14.0F, 14.0F);
      if (this.rpm < 0.3F) {
         pitchTarget = 0.0F;
         rollTarget = 0.0F;
      }

      this.pitchVis = this.pitchVis + (pitchTarget - this.pitchVis) * 0.15F;
      this.rollVis = this.rollVis + (rollTarget - this.rollVis) * 0.15F;
   }

   public float getRpm() {
      return this.rpm;
   }

   public float getRotorAngle(float partialTick) {
      return Mth.m_14179_(partialTick, this.rotorAngleO, this.rotorAngle);
   }

   public float getTailAngle(float partialTick) {
      return Mth.m_14179_(partialTick, this.tailAngleO, this.tailAngle);
   }

   public float getPitchVisual(float partialTick) {
      return Mth.m_14179_(partialTick, this.pitchVisO, this.pitchVis);
   }

   public float getRollVisual(float partialTick) {
      return Mth.m_14179_(partialTick, this.rollVisO, this.rollVis);
   }

   public float getVisualSpeed() {
      return this.visualSpeed;
   }

   public float getVisualClimb() {
      return this.visualClimb;
   }

   public float getYawDelta() {
      return this.yawDelta;
   }

   public boolean m_142535_(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean m_6087_() {
      return !this.m_213877_();
   }

   public boolean m_5829_() {
      return true;
   }

   public boolean m_6094_() {
      return false;
   }

   @Override
   public int storageRows() {
      return 3;
   }

   @Override
   public SimpleContainer getStorage() {
      return this.storage;
   }

   @Override
   public Component storageTitle() {
      return Component.m_237115_("container.beautifuldecor.storage." + this.paintKind().texture());
   }

   public void m_142687_(RemovalReason reason) {
      VehicleLights.clear(this);
      if (reason.m_146965_()) {
         VehicleStorage.drop(this, this.storage);
      }

      super.m_142687_(reason);
   }

   protected void m_7378_(CompoundTag tag) {
      VehiclePaint.read(this, tag);
      VehicleStorage.load(this.storage, tag);
      this.f_19804_.m_135381_(LIGHT, tag.m_128471_("Light"));
      this.f_19804_.m_135381_(SKIN, Math.max(0, Math.min(this.skinCount() - 1, tag.m_128451_("Skin"))));
      this.f_19804_.m_135381_(SIREN, tag.m_128471_("Siren"));
      this.f_19804_.m_135381_(FUEL, tag.m_128441_("Fuel") ? tag.m_128451_("Fuel") : -1);
   }

   protected void m_7380_(CompoundTag tag) {
      VehiclePaint.write(this, tag);
      VehicleStorage.save(this.storage, tag);
      tag.m_128379_("Light", this.isLightOn());
      tag.m_128405_("Skin", this.getSkin());
      tag.m_128379_("Siren", this.isSirenOn());
      tag.m_128405_("Fuel", (Integer)this.f_19804_.m_135370_(FUEL));
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }
}
