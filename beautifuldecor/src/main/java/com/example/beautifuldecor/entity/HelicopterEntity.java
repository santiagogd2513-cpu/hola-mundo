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
   private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_BODY = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_HANDLE = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_RIM = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> PAINT_EXTRA = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Float> CRASH_CAP = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> CRASH_SEQ = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> SIREN = SynchedEntityData.defineId(HelicopterEntity.class, EntityDataSerializers.BOOLEAN);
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
   private Vec3 lastRiddenVelocity = Vec3.ZERO;
   private boolean wasRidden;
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(1.5, 6.81, -1.6, 2.88);
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.AVIATION.get(), 16000, 25.0);
   private final SpeedChunks.Tracker chunkTracker = new SpeedChunks.Tracker();
   private int crashSeen = -2147483648;
   private final SimpleContainer storage;

   public boolean isLightOn() {
      return (Boolean)this.entityData.get(LIGHT);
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
      return (Integer)this.entityData.get(SKIN);
   }

   @Override
   public void setSkin(int skin) {
      this.entityData.set(SKIN, Math.max(0, Math.min(this.skinCount() - 1, skin)));
      if (!this.hasSiren()) {
         this.entityData.set(SIREN, Boolean.FALSE);
      }
   }

   public boolean hasSiren() {
      int skin = this.getSkin();
      return skin == 1 || skin == 2;
   }

   @Override
   public boolean isSirenOn() {
      return this.hasSiren() && (Boolean)this.entityData.get(SIREN);
   }

   private void toggleSiren(ServerPlayer player) {
      boolean on = !this.isSirenOn();
      this.entityData.set(SIREN, on);
      this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.6F, on ? 1.3F : 0.8F);
      player.displayClientMessage(Component.translatable(on ? "hud.beautifuldecor.siren_on" : "hud.beautifuldecor.siren_off"), true);
   }

   private void toggleLight(ServerPlayer player) {
      boolean on = !this.isLightOn();
      this.entityData.set(LIGHT, on);
      this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.8F, on ? 1.2F : 0.9F);
      player.displayClientMessage(Component.translatable(on ? "hud.beautifuldecor.motorcycle_light_on" : "hud.beautifuldecor.motorcycle_light_off"), true);
   }

   private boolean lookingAt(Player player, double lx, double ly, double lz, double r) {
      float yaw = this.getYRot() * 0.017453292F;
      double px = this.getX() - Mth.sin(yaw) * lz + Mth.cos(yaw) * lx;
      double py = this.getY() + ly;
      double pz = this.getZ() + Mth.cos(yaw) * lz + Mth.sin(yaw) * lx;
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getViewVector(1.0F);
      double t = (px - eye.x) * look.x + (py - eye.y) * look.y + (pz - eye.z) * look.z;
      if (!(t < 0.05) && !(t > 4.0)) {
         double cx = eye.x + look.x * t - px;
         double cy = eye.y + look.y * t - py;
         double cz = eye.z + look.z * t - pz;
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
      this.noCulling = true;
      this.storage = new VehicleStorage.Box(this, 3);
   }

   protected void defineSynchedData() {
      this.entityData.define(CARGO, 0);
      this.entityData.define(CRASH_CAP, 0.0F);
      this.entityData.define(FUEL, -1);
      this.entityData.define(CRASH_SEQ, 0);
      this.entityData.define(LIGHT, Boolean.FALSE);
      this.entityData.define(SKIN, 0);
      this.entityData.define(SIREN, Boolean.FALSE);
      this.entityData.define(PAINT_BODY, -1);
      this.entityData.define(PAINT_HANDLE, -1);
      this.entityData.define(PAINT_RIM, -1);
      this.entityData.define(PAINT_EXTRA, "");
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.HELICOPTER;
   }

   @Override
   public int getPaintRaw(int channel) {
      return switch (channel) {
         case 0 -> this.entityData.get(PAINT_BODY);
         case 1 -> this.entityData.get(PAINT_HANDLE);
         case 2 -> this.entityData.get(PAINT_RIM);
         default -> channel >= 3 ? this.paintExtras.get((String)this.entityData.get(PAINT_EXTRA), channel - 3) : -1;
      };
   }

   @Override
   public void setPaintRaw(int channel, int rgbOrOriginal) {
      int value = VehiclePaint.clean(this.paintKind(), channel, rgbOrOriginal);
      switch (channel) {
         case 0:
            this.entityData.set(PAINT_BODY, value);
            break;
         case 1:
            this.entityData.set(PAINT_HANDLE, value);
            break;
         case 2:
            this.entityData.set(PAINT_RIM, value);
            break;
         default:
            if (channel >= 3 && channel < 17) {
               this.entityData.set(PAINT_EXTRA, PaintExtras.with((String)this.entityData.get(PAINT_EXTRA), channel - 3, value));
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

   protected boolean canAddPassenger(Entity passenger) {
      return this.getPassengers().size() < 4;
   }

   @Nullable
   public LivingEntity getControllingPassenger() {
      return this.getFirstPassenger() instanceof LivingEntity living ? living : null;
   }

   public double getPassengersRidingOffset() {
      return 0.37;
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         int index = Math.min(this.getPassengers().indexOf(passenger), 3);
         double side = SEATS_POS[index][0];
         double forward = SEATS_POS[index][1];
         float yawRad = this.getYRot() * 0.017453292F;
         double ox = Mth.cos(yawRad) * side - Mth.sin(yawRad) * forward;
         double oz = Mth.sin(yawRad) * side + Mth.cos(yawRad) * forward;
         double y = this.getY() + this.getPassengersRidingOffset() + passenger.getMyRidingOffset();
         callback.accept(passenger, this.getX() + ox, y, this.getZ() + oz);
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (player.getItemInHand(hand).getItem() instanceof HoseItem) {
         return HoseItem.onTarget(player, hand, player.getItemInHand(hand), this);
      } else if (player.getItemInHand(hand).getItem() instanceof PumpNozzleItem) {
         return PumpNozzleItem.onTarget(player, hand, player.getItemInHand(hand), this);
      } else if (player.getVehicle() == this && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
         boolean light = this.lookingAt(player, LIGHT_BUTTON[0], LIGHT_BUTTON[1], LIGHT_BUTTON[2], 0.2);
         boolean siren = !light && this.hasSiren() && this.lookingAt(player, SIREN_BUTTON[0], SIREN_BUTTON[1], SIREN_BUTTON[2], 0.15);
         if (!light && !siren) {
            return InteractionResult.PASS;
         } else {
            if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
               if (light) {
                  this.toggleLight(sp);
               } else {
                  this.toggleSiren(sp);
               }
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide);
         }
      } else if (player.isSecondaryUseActive()) {
         if (!this.isVehicle()) {
            if (!this.level().isClientSide) {
               this.pickUp(player);
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide);
         } else {
            return InteractionResult.PASS;
         }
      } else if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (player.startRiding(this)) {
         if (this.getControllingPassenger() == player) {
            this.level()
               .playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.HELICOPTER_START.get(), SoundSource.NEUTRAL, 1.6F, 1.0F);
         }

         return InteractionResult.CONSUME;
      } else {
         return InteractionResult.PASS;
      }
   }

   private void pickUp(Player player) {
      ItemStack stack = VehiclePaint.carry(this, this.getPickResult());
      if (!player.getAbilities().instabuild && !player.getInventory().add(stack)) {
         this.spawnAtLocation(stack);
      }

      this.discard();
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.isRemoved() && !this.level().isClientSide) {
         if (source.getEntity() instanceof Player player && !this.isVehicle()) {
            if (!player.getAbilities().instabuild) {
               this.spawnAtLocation(VehiclePaint.carry(this, this.getPickResult()));
            }

            this.discard();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.HELICOPTER.get());
   }

   public double heightAboveGround(double max) {
      AABB box = this.getBoundingBox();

      for (double d = 0.0; d <= max; d += 0.25) {
         AABB lowered = box.move(0.0, -d - 0.01, 0.0);
         if (!this.level().noCollision(this, lowered) || this.level().containsAnyLiquid(lowered)) {
            return d;
         }
      }

      return max + 1.0;
   }

   public boolean canExit() {
      return this.heightAboveGround(2.5) <= 2.0;
   }

   public void requestExit(ServerPlayer player) {
      if (this.hasPassenger(player)) {
         if (!this.canExit()) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.helicopter_exit_blocked"), true);
         } else {
            player.stopRiding();
         }
      }
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      float yawRad = this.getYRot() * 0.017453292F;
      double leftX = Mth.cos(yawRad);
      double leftZ = Mth.sin(yawRad);

      for (double side : new double[]{2.2, -2.2, 3.0, -3.0}) {
         Vec3 base = new Vec3(this.getX() + leftX * side, this.getY(), this.getZ() + leftZ * side);

         for (double lift : new double[]{0.0, 1.0}) {
            Vec3 best = null;

            for (double dy = lift; dy >= -2.5; dy -= 0.25) {
               Vec3 target = base.add(0.0, dy, 0.0);
               AABB box = passenger.getBoundingBox().move(target.subtract(passenger.position()));
               if (!this.level().noCollision(passenger, box)) {
                  break;
               }

               best = target;
            }

            if (best != null) {
               return best;
            }
         }
      }

      return super.getDismountLocationForPassenger(passenger);
   }

   public void move(MoverType type, Vec3 delta) {
      VehicleHull.refresh(this, HULL);
      super.move(type, delta);
      VehicleHull.fixPosition(this, HULL);
   }

   public void tick() {
      super.tick();
      this.syncCargo();
      this.tickLerp();
      VehicleLights.update(this, this.isLightOn(), true);
      if (this.isControlledByLocalInstance()) {
         this.flyTick();
      } else if (!this.level().isClientSide && !this.isVehicle()) {
         this.freeTick();
      } else {
         this.setDeltaMovement(Vec3.ZERO);
         if (!this.level().isClientSide) {
            this.lastRiddenVelocity = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
            this.wasRidden = true;
         }
      }

      this.updateVisuals();
      VehicleHull.refresh(this, HULL);
      if (!this.level().isClientSide) {
         VehicleImpact.tick(this, VehicleImpact.HELICOPTER, this.getControllingPassenger());
         this.crashCheck();
         SpeedChunks.tick(this.chunkTracker, this);
         this.fuelTick();
         VehicleImpact.rotor(this, this.getControllingPassenger(), this.getRpm(), 4.6, 2.9);
      }
   }

   private void tickLerp() {
      if (this.isControlledByLocalInstance()) {
         this.lerpSteps = 0;
         this.syncPacketPositionCodec(this.getX(), this.getY(), this.getZ());
      }

      if (this.lerpSteps > 0) {
         double x = this.getX() + (this.lerpX - this.getX()) / this.lerpSteps;
         double y = this.getY() + (this.lerpY - this.getY()) / this.lerpSteps;
         double z = this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps;
         double yawDiff = Mth.wrapDegrees(this.lerpYRot - this.getYRot());
         this.setYRot(this.getYRot() + (float)yawDiff / this.lerpSteps);
         this.setXRot(this.getXRot() + (float)(this.lerpXRot - this.getXRot()) / this.lerpSteps);
         this.lerpSteps--;
         this.setPos(x, y, z);
         this.setRot(this.getYRot(), this.getXRot());
      }
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      this.lerpX = x;
      this.lerpY = y;
      this.lerpZ = z;
      this.lerpYRot = yRot;
      this.lerpXRot = xRot;
      this.lerpSteps = 10;
   }

   private void freeTick() {
      Vec3 motion = this.getDeltaMovement();
      if (this.wasRidden) {
         this.wasRidden = false;
         motion = this.lastRiddenVelocity.scale(0.9);
      }

      boolean grounded = this.onGround();
      double friction = grounded ? 0.7 : 0.97;
      double vx = motion.x * friction;
      double vz = motion.z * friction;
      if (Math.abs(vx) < 0.004) {
         vx = 0.0;
      }

      if (Math.abs(vz) < 0.004) {
         vz = 0.0;
      }

      double vy = grounded ? -0.04 : Math.max(motion.y - 0.03, -0.3);
      this.setDeltaMovement(vx, vy, vz);
      if (vx != 0.0 || vz != 0.0 || !grounded) {
         this.move(MoverType.SELF, this.getDeltaMovement());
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
      return FlightPhysics.heliLoad((Integer)this.entityData.get(CARGO));
   }

   private void syncCargo() {
      if (!this.level().isClientSide && this.hasStorage() && this.tickCount % 20 == 0) {
         int items = 0;
         SimpleContainer box = this.getStorage();

         for (int i = 0; i < box.getContainerSize(); i++) {
            items += box.getItem(i).getCount();
         }

         if (items != (Integer)this.entityData.get(CARGO)) {
            this.entityData.set(CARGO, items);
         }
      }
   }

   @Override
   public FuelVehicle.Spec fuelSpec() {
      return FUEL_SPEC;
   }

   @Override
   public int fuelRaw() {
      return (Integer)this.entityData.get(FUEL);
   }

   @Override
   public void setFuelRaw(int mb) {
      this.entityData.set(FUEL, mb);
   }

   private void fuelTick() {
      double load = Math.max(Math.hypot(this.visualSpeed, this.visualClimb) / 0.8330000042915344, 0.45 * this.rpm);
      FuelSystem.tick(this, this, load, 1.0);
   }

   private void crashCheck() {
      if (this.getControllingPassenger() != null && this.level() instanceof ServerLevel sl) {
         Vec3 var5 = new Vec3(this.getX() - this.xo, 0.0, this.getZ() - this.zo);
         double cap = VehicleCrash.process(
            sl,
            this,
            VehicleCrash.boxes(this),
            var5,
            3000.0 + 80.0 * this.getPassengers().size(),
            this.onGround() ? VehicleCrash.Mode.GROUND : VehicleCrash.Mode.STRICT,
            5.0
         );
         if (cap >= 0.0) {
            this.entityData.set(CRASH_CAP, (float)cap);
            this.entityData.set(CRASH_SEQ, (Integer)this.entityData.get(CRASH_SEQ) + 1);
         }
      }
   }

   private void applyCrashCap() {
      int seq = (Integer)this.entityData.get(CRASH_SEQ);
      if (this.crashSeen == -2147483648) {
         this.crashSeen = seq;
      } else if (seq != this.crashSeen) {
         this.crashSeen = seq;
         double cap = ((Float)this.entityData.get(CRASH_CAP)).floatValue();
         double h = Math.hypot(this.velX, this.velZ);
         if (h > cap && h > 1.0E-6) {
            this.velX *= cap / h;
            this.velZ *= cap / h;
         }
      }
   }

   private void flyTick() {
      this.applyCrashCap();
      Level level = this.level();
      boolean powered = this.rpm >= 0.6F;
      float power = Mth.clamp((this.rpm - 0.6F) / 0.39999998F, 0.0F, 1.0F);
      float steer = (this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F);
      float turn = powered ? steer * 3.2F * power : 0.0F;
      this.setYRot(this.getYRot() + turn);
      this.yawDelta = turn;
      float yawRad = this.getYRot() * 0.017453292F;
      double hx = -Mth.sin(yawRad);
      double hz = Mth.cos(yawRad);
      double lx = Mth.cos(yawRad);
      double lz = Mth.sin(yawRad);
      double forward = this.velX * hx + this.velZ * hz;
      double lateral = this.velX * lx + this.velZ * lz;
      double target = 0.0;
      if (powered) {
         target = this.inForward && !this.inBack ? 0.8330000042915344 : (this.inBack && !this.inForward ? -0.30000001192092896 : 0.0);
         if (this.onGround()) {
            target *= 0.2;
         }
      }

      double accel = !this.inForward && !this.inBack ? 0.006 : 0.009;
      if (target * forward < 0.0) {
         accel = 0.012;
      }

      accel /= this.loadFactor();
      forward += Mth.clamp(target - forward, -accel, accel);
      lateral *= 0.94;
      if (forward > 0.699999988079071) {
         double look = 10.0 + forward * 6.0;
         BlockPos ahead = new BlockPos(Mth.floor(this.getX() + hx * look), Mth.floor(this.getY()), Mth.floor(this.getZ() + hz * look));
         if (!level.hasChunkAt(ahead)) {
            forward = Math.max(0.699999988079071, forward - 0.3);
         }
      }

      this.velX = hx * forward + lx * lateral;
      this.velZ = hz * forward + lz * lateral;
      double climbTarget;
      if (!powered) {
         climbTarget = this.onGround() ? -0.04 : -0.3;
      } else if (this.inUp && !this.inDown) {
         float margin = FlightPhysics.heliLiftMargin(this.loadFactor());
         climbTarget = 0.25F * margin * FlightPhysics.heliRpmFactor(this.rpm, 0.6F, margin);
      } else if (this.inDown && !this.inUp) {
         climbTarget = -0.25;
      } else {
         float margin = FlightPhysics.heliLiftMargin(this.loadFactor());
         climbTarget = margin < 0.3F && !this.onGround() ? -(0.3F - margin) * 0.15 : 0.0;
      }

      if (climbTarget > 0.0 && this.getY() + this.getBbHeight() + 1.0 >= level.getMaxBuildHeight()) {
         climbTarget = 0.0;
      }

      this.velY = this.velY + Mth.clamp(climbTarget - this.velY, -0.03, 0.012 / this.loadFactor());
      this.setDeltaMovement(this.velX, this.velY, this.velZ);
      this.move(MoverType.SELF, this.getDeltaMovement());
      Vec3 after = this.getDeltaMovement();
      this.velX = after.x;
      this.velY = after.y;
      this.velZ = after.z;
      if (this.horizontalCollision) {
         this.velX *= 0.5;
         this.velZ *= 0.5;
      }
   }

   private void updateVisuals() {
      double dx = this.getX() - this.xo;
      double dz = this.getZ() - this.zo;
      float yawRad = this.getYRot() * 0.017453292F;
      this.visualForward = (float)(dx * -Mth.sin(yawRad) + dz * Mth.cos(yawRad));
      float lateral = (float)(dx * Mth.cos(yawRad) + dz * Mth.sin(yawRad));
      this.visualSpeed = (float)Math.sqrt(dx * dx + dz * dz);
      this.visualClimb = (float)(this.getY() - this.yo);
      if (!this.isControlledByLocalInstance()) {
         this.yawDelta = Mth.wrapDegrees(this.getYRot() - this.yRotO);
      }

      this.rpmO = this.rpm;
      float targetRpm = this.isVehicle() && !this.fuelEmpty() ? 1.0F : 0.0F;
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
      float pitchTarget = Mth.clamp(this.visualForward / 0.833F * 12.0F, -7.0F, 12.0F);
      float rollTarget = Mth.clamp(-this.yawDelta * 2.2F + lateral * 18.0F, -14.0F, 14.0F);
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
      return Mth.lerp(partialTick, this.rotorAngleO, this.rotorAngle);
   }

   public float getTailAngle(float partialTick) {
      return Mth.lerp(partialTick, this.tailAngleO, this.tailAngle);
   }

   public float getPitchVisual(float partialTick) {
      return Mth.lerp(partialTick, this.pitchVisO, this.pitchVis);
   }

   public float getRollVisual(float partialTick) {
      return Mth.lerp(partialTick, this.rollVisO, this.rollVis);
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

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canBeCollidedWith() {
      return true;
   }

   public boolean isPushable() {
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
      return Component.translatable("container.beautifuldecor.storage." + this.paintKind().texture());
   }

   public void remove(RemovalReason reason) {
      VehicleLights.clear(this);
      if (reason.shouldDestroy()) {
         VehicleStorage.drop(this, this.storage);
      }

      super.remove(reason);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      VehiclePaint.read(this, tag);
      VehicleStorage.load(this.storage, tag);
      this.entityData.set(LIGHT, tag.getBoolean("Light"));
      this.entityData.set(SKIN, Math.max(0, Math.min(this.skinCount() - 1, tag.getInt("Skin"))));
      this.entityData.set(SIREN, tag.getBoolean("Siren"));
      this.entityData.set(FUEL, tag.contains("Fuel") ? tag.getInt("Fuel") : -1);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      VehiclePaint.write(this, tag);
      VehicleStorage.save(this.storage, tag);
      tag.putBoolean("Light", this.isLightOn());
      tag.putInt("Skin", this.getSkin());
      tag.putBoolean("Siren", this.isSirenOn());
      tag.putInt("Fuel", (Integer)this.entityData.get(FUEL));
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }
}
