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

public class AirlinerEntity extends Entity implements PaintableVehicle, HasVehicleStorage, FuelVehicle {
   public static final float MAX_SPEED = 9.0F;
   public static final float REVERSE_SPEED = 0.35F;
   public static final float TAKEOFF_SPEED = 3.6F;
   public static final float MIN_AIR_SPEED = 2.8F;
   public static final float CLIMB_SPEED = 0.55F;
   public static final float DESCEND_SPEED = 0.6F;
   public static final double EXIT_MAX_HEIGHT = 2.0;
   public static final float TAKEOFF_RPM = 0.6F;
   public static final int SEATS = 130;
   public static final double GEAR_RETRACT_MIN_HEIGHT = 3.0;
   private static final double GROUND_TOUCH_HEIGHT = 0.35;
   public static final float MAX_PITCH_UP = 14.0F;
   public static final float MAX_PITCH_DOWN = 12.0F;
   public static final float GROUND_PITCH_UP = 5.0F;
   private static final float PITCH_RATE = 0.45F;
   public static final double PIVOT_BACK = 1.5;
   private static final double SEAT_FEET_Y = 3.25;
   private static final EntityDataAccessor<Float> CRASH_CAP = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> CRASH_SEQ = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.BOOLEAN);
   private static final double[] LIGHT_BUTTON = new double[]{0.5, 4.625, 21.25};
   private static final double PILOT_RAISE = 0.75;
   private static final EntityDataAccessor<Integer> PAINT_BODY = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_HANDLE = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_RIM = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> PAINT_EXTRA = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> GEAR_UP = SynchedEntityData.defineId(AirlinerEntity.class, EntityDataSerializers.BOOLEAN);
   private static final float SPOOL_UP = 0.0045F;
   private static final float SPOOL_DOWN = 0.003F;
   private static final float GEAR_SPEED = 0.03F;
   private static final float UNLOADED_LIMIT = 1.0F;
   private static final double[][] SEAT_POS = buildSeatPositions();
   private int lerpSteps;
   private double lerpX;
   private double lerpY;
   private double lerpZ;
   private double lerpYRot;
   private double lerpXRot;
   private float speed;
   private double velY;
   private boolean wasControlled;
   private boolean inForward;
   private boolean inBack;
   private boolean inLeft;
   private boolean inRight;
   private boolean inUp;
   private boolean inDown;
   private int scrapeWarning;
   private float rpm;
   private float fanAngle;
   private float fanAngleO;
   private float wheelAngle;
   private float wheelAngleO;
   private float gearPos;
   private float gearPosO;
   private float yawDelta;
   private float pitchDelta;
   private float visualForward;
   private float visualSpeed;
   private float visualClimb;
   private double visVelX;
   private double visVelY;
   private double visVelZ;
   @Nullable
   private int[] paintPreview;
   private final PaintExtras paintExtras = new PaintExtras();
   private Vec3 lastRiddenVelocity = Vec3.ZERO;
   private boolean wasRidden;
   private static final double[] GEAR_LEVER = new double[]{0.0, 4.875, 20.25};
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.AVIATION.get(), 64000, 45.0);
   private final SpeedChunks.Tracker chunkTracker = new SpeedChunks.Tracker();
   private int crashSeen = -2147483648;
   private boolean serverAir;
   private double serverPrevDy;
   private final SimpleContainer storage;

   public boolean isLightOn() {
      return (Boolean)this.entityData.get(LIGHT);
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

   private static double[][] buildSeatPositions() {
      double[][] seats = new double[130][];
      seats[0] = new double[]{2.5, 4.0, 20.125};
      seats[1] = new double[]{-2.5, 4.0, 20.125};
      double[] xs = new double[]{13.5, 10.5, 4.5, 1.5, -1.5, -4.5, -10.5, -13.5};
      int n = 2;

      for (int row = 0; row < 16; row++) {
         double z = (45 - 6 * row) / 4.0;

         for (double x : xs) {
            seats[n++] = new double[]{x / 4.0, 3.25, z};
         }
      }

      if (n != 130) {
         throw new IllegalStateException("asientos del avión: " + n);
      } else {
         return seats;
      }
   }

   public AirlinerEntity(EntityType<? extends AirlinerEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
      this.storage = new VehicleStorage.Box(this, 6);
   }

   protected void defineSynchedData() {
      this.entityData.define(PAINT_BODY, -1);
      this.entityData.define(PAINT_HANDLE, -1);
      this.entityData.define(PAINT_RIM, -1);
      this.entityData.define(PAINT_EXTRA, "");
      this.entityData.define(GEAR_UP, Boolean.FALSE);
      this.entityData.define(LIGHT, Boolean.FALSE);
      this.entityData.define(CRASH_CAP, 0.0F);
      this.entityData.define(FUEL, -1);
      this.entityData.define(CRASH_SEQ, 0);
      this.entityData.define(CARGO, 0);
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.AIRLINER;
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
      return this.getPassengers().size() < 130;
   }

   @Nullable
   public LivingEntity getControllingPassenger() {
      return this.getFirstPassenger() instanceof LivingEntity living ? living : null;
   }

   public double getPassengersRidingOffset() {
      return 3.6;
   }

   public static double[] seatOffset(int index) {
      return (double[])SEAT_POS[Mth.clamp(index, 0, 129)].clone();
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         int index = Math.min(this.getPassengers().indexOf(passenger), 129);
         double[] seat = SEAT_POS[Math.max(index, 0)];
         double side = seat[0];
         double up = seat[1];
         double fwd = seat[2] + 1.5;
         double theta = -this.getXRot() * 0.017453292F;
         double cos = Math.cos(theta);
         double sin = Math.sin(theta);
         double y = up * cos + fwd * sin;
         double f = fwd * cos - up * sin - 1.5;
         float yawRad = this.getYRot() * 0.017453292F;
         double ox = Mth.cos(yawRad) * side - Mth.sin(yawRad) * f;
         double oz = Mth.sin(yawRad) * side + Mth.cos(yawRad) * f;
         callback.accept(passenger, this.getX() + ox, this.getY() + y, this.getZ() + oz);
      }
   }

   public boolean canRiderInteract() {
      return true;
   }

   private boolean lookingAtGearLever(Player player) {
      float yaw = this.getYRot() * 0.017453292F;
      double px = this.getX() - Mth.sin(yaw) * GEAR_LEVER[2] + Mth.cos(yaw) * GEAR_LEVER[0];
      double py = this.getY() + GEAR_LEVER[1];
      double pz = this.getZ() + Mth.cos(yaw) * GEAR_LEVER[2] + Mth.sin(yaw) * GEAR_LEVER[0];
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getViewVector(1.0F);
      double t = (px - eye.x) * look.x + (py - eye.y) * look.y + (pz - eye.z) * look.z;
      if (!(t < 0.05) && !(t > 4.0)) {
         double cx = eye.x + look.x * t - px;
         double cy = eye.y + look.y * t - py;
         double cz = eye.z + look.z * t - pz;
         return cx * cx + cy * cy + cz * cz < 0.12249999999999998;
      } else {
         return false;
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (player.getItemInHand(hand).getItem() instanceof HoseItem) {
         return HoseItem.onTarget(player, hand, player.getItemInHand(hand), this);
      } else if (player.getItemInHand(hand).getItem() instanceof PumpNozzleItem) {
         return PumpNozzleItem.onTarget(player, hand, player.getItemInHand(hand), this);
      } else if (player.getVehicle() == this && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
         boolean gear = this.lookingAtGearLever(player);
         boolean light = !gear && this.lookingAt(player, LIGHT_BUTTON[0], LIGHT_BUTTON[1], LIGHT_BUTTON[2], 0.3);
         if (!gear && !light) {
            return InteractionResult.PASS;
         } else {
            if (!this.level().isClientSide && this.getControllingPassenger() == player && player instanceof ServerPlayer sp) {
               if (gear) {
                  this.requestGear(sp);
               } else {
                  this.toggleLight(sp);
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
               .playSound(
                  null, this.getX(), this.getY() + 2.0, this.getZ(), (SoundEvent)ModSounds.AIRLINER_START.get(), SoundSource.NEUTRAL, 3.0F, 1.0F
               );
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
      return new ItemStack((ItemLike)ModItems.AIRLINER.get());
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
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.airliner_exit_blocked"), true);
         } else {
            player.stopRiding();
         }
      }
   }

   public void requestGear(ServerPlayer player) {
      if (this.hasPassenger(player) && this.getControllingPassenger() == player) {
         boolean up = this.isGearUp();
         if (up || !this.onGround() && !(this.heightAboveGround(4.0) < 3.0)) {
            this.entityData.set(GEAR_UP, !up);
            this.level()
               .playSound(
                  null,
                  this.getX(),
                  this.getY() + 1.0,
                  this.getZ(),
                  up ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                  SoundSource.NEUTRAL,
                  3.0F,
                  0.55F
               );
            player.displayClientMessage(Component.translatable(up ? "hud.beautifuldecor.airliner_gear_down" : "hud.beautifuldecor.airliner_gear_up"), true);
         } else {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.airliner_gear_ground"), true);
         }
      }
   }

   public boolean isGearUp() {
      return (Boolean)this.entityData.get(GEAR_UP);
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      float yawRad = this.getYRot() * 0.017453292F;
      double leftX = Mth.cos(yawRad);
      double leftZ = Mth.sin(yawRad);
      double fwdX = -Mth.sin(yawRad);
      double fwdZ = Mth.cos(yawRad);

      for (double along : new double[]{15.0, -15.0, 0.0}) {
         for (double side : new double[]{5.5, -5.5, 7.0, -7.0}) {
            Vec3 base = new Vec3(this.getX() + leftX * side + fwdX * along, this.getY(), this.getZ() + leftZ * side + fwdZ * along);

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
      }

      return super.getDismountLocationForPassenger(passenger);
   }

   public void tick() {
      super.tick();
      this.syncCargo();
      this.tickLerp();
      VehicleLights.update(this, this.isLightOn(), true);
      if (this.isPilotedHere()) {
         this.flyTick();
      } else {
         this.wasControlled = false;
         if (!this.level().isClientSide && !this.isVehicle()) {
            this.freeTick();
         } else {
            this.setDeltaMovement(Vec3.ZERO);
            if (!this.level().isClientSide) {
               this.lastRiddenVelocity = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
               this.wasRidden = true;
            }
         }
      }

      this.updateVisuals();
      if (!this.level().isClientSide) {
         VehicleImpact.tick(this, VehicleImpact.AIRLINER, this.getControllingPassenger());
         this.crashCheck();
         SpeedChunks.tick(this.chunkTracker, this);
         this.fuelTick();
      }
   }

   private boolean isPilotedHere() {
      return this.getControllingPassenger() instanceof Player pilot && pilot.isLocalPlayer();
   }

   private void tickLerp() {
      if (this.isPilotedHere()) {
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
      double friction = grounded ? 0.9 : 0.995;
      double vx = motion.x * friction;
      double vz = motion.z * friction;
      if (Math.abs(vx) < 0.004) {
         vx = 0.0;
      }

      if (Math.abs(vz) < 0.004) {
         vz = 0.0;
      }

      double vy = grounded ? -0.08 : Math.max(motion.y - 0.02, -0.3);
      this.setDeltaMovement(vx, vy, vz);
      if (vx != 0.0 || vz != 0.0 || !grounded) {
         this.move(MoverType.SELF, this.getDeltaMovement());
      }

      float pitch = this.getXRot();
      if (pitch != 0.0F) {
         this.setXRot(pitch + Mth.clamp(-pitch, -1.0F, 1.0F));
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
      return FlightPhysics.airlinerLoad((Integer)this.entityData.get(CARGO));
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
      double load = Math.max(Math.hypot(this.visualSpeed, this.visualClimb) / 9.0, 0.4 * this.rpm);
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
            60000.0 + 80.0 * this.getPassengers().size(),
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
         this.speed = (float)VehicleCrash.capSpeed(this.speed, cap);
      }
   }

   private void flyTick() {
      this.applyCrashCap();
      Level level = this.level();
      if (!this.wasControlled) {
         this.wasControlled = true;
         double heading = this.getYRot() * 0.017453292F;
         this.speed = (float)(this.visVelX * -Math.sin(heading) + this.visVelZ * Math.cos(heading));
         this.velY = this.visVelY;
      }

      boolean powered = this.rpm >= 0.6F;
      double height = this.heightAboveGround(8.0);
      boolean airborne = !this.onGround() && height > 0.35;
      boolean gearUp = this.isGearUp();
      float steer = (this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F);
      float absSpeed = Math.abs(this.speed);
      float rate = Mth.lerp(Mth.clamp(absSpeed / 9.0F, 0.0F, 1.0F), 1.8F, 0.9F) * Mth.clamp(absSpeed / 0.8F, 0.0F, 1.0F);
      this.setYRot(this.getYRot() + (powered ? steer * rate : 0.0F));
      float load = this.loadFactor();
      float vr = FlightPhysics.takeoffSpeed(3.6F, load);
      float vs = FlightPhysics.stallSpeed(2.8F, load);
      float airFloor = vs * 0.7F;
      float thrust = powered ? 1.0F : 0.0F;
      if (airborne) {
         if (this.inForward && !this.inBack) {
            this.speed = Math.min(9.0F, this.speed + 0.006F * thrust / load);
         } else if (this.inBack && !this.inForward) {
            this.speed = Math.max(airFloor, this.speed - 0.005F);
         } else {
            this.speed = Math.max(airFloor, this.speed - 0.0015F);
         }
      } else {
         if (this.inForward && !this.inBack) {
            this.speed = Math.min(9.0F, this.speed + 0.009F * thrust / load);
         } else if (this.inBack && !this.inForward) {
            this.speed = this.speed > 0.0F ? Math.max(0.0F, this.speed - 0.012F / (float)Math.sqrt(load)) : Math.max(-0.35F, this.speed - 0.01F);
         } else {
            this.speed = this.speed > 0.0F ? Math.max(0.0F, this.speed - 0.0012F) : Math.min(0.0F, this.speed + 0.01F);
         }

         if (gearUp && this.speed > 0.1F) {
            this.speed *= 0.93F;
            if (this.scrapeWarning-- <= 0) {
               this.scrapeWarning = 40;
               if (level.isClientSide && this.getControllingPassenger() instanceof Player player) {
                  player.displayClientMessage(Component.translatable("hud.beautifuldecor.airliner_gear_belly"), true);
               }
            }
         }
      }

      float heading = this.getYRot() * 0.017453292F;
      double hx = -Mth.sin(heading);
      double hz = Mth.cos(heading);
      if (this.speed > 1.0F) {
         double look = 12.0 + this.speed * 8.0;
         BlockPos ahead = new BlockPos(Mth.floor(this.getX() + hx * look), Mth.floor(this.getY()), Mth.floor(this.getZ() + hz * look));
         if (!level.hasChunkAt(ahead)) {
            this.speed = Math.max(1.0F, this.speed - 0.3F);
         }
      }

      boolean canLift = powered && (airborne || this.speed >= vr);
      float pitchTarget = 0.0F;
      float limitUp = 5.0F + 9.0F * (float)Mth.clamp((height - 1.0) / 4.0, 0.0, 1.0);
      float limitDown = 12.0F * (float)Mth.clamp((height - 1.5) / 6.0, 0.0, 1.0);
      double climbTarget;
      if (this.inUp && !this.inDown && canLift) {
         float frac = airborne ? FlightPhysics.liftFraction(this.speed, vs * 0.9F) : FlightPhysics.liftFraction(this.speed, vr);
         climbTarget = 0.55F * FlightPhysics.climbScale(load) * Math.max(frac, airborne ? 0.0F : 0.05F);
         pitchTarget = -limitUp * (0.4F + 0.6F * frac);
      } else if (this.inDown && !this.inUp && airborne) {
         climbTarget = -0.6F * (float)Math.sqrt(load) * Mth.clamp(height / 6.0, 0.25, 1.0);
         pitchTarget = limitDown;
      } else if (!airborne) {
         climbTarget = -0.08;
      } else {
         climbTarget = 0.0;
      }

      if (airborne) {
         float sink = FlightPhysics.stallSink(this.speed, vs);
         if (sink > 0.0F) {
            climbTarget = Math.min(climbTarget, (double)(-sink));
            pitchTarget = Math.max(pitchTarget, 0.0F);
         }
      }

      if (climbTarget > 0.0 && this.getY() + this.getBbHeight() + 1.0 >= level.getMaxBuildHeight()) {
         climbTarget = 0.0;
         pitchTarget = 0.0F;
      }

      this.velY = this.velY + Mth.clamp(climbTarget - this.velY, -0.04, 0.012 / load);
      float pitch = this.getXRot();
      this.setXRot(pitch + Mth.clamp(pitchTarget - pitch, -0.45F, 0.45F));
      double impact = this.velY;
      this.setDeltaMovement(hx * this.speed, this.velY, hz * this.speed);
      double lift = 0.0;
      if (!airborne && this.onGround() && !this.isGearUp() && Math.abs(this.speed) > 0.01F) {
         AABB swept = this.getBoundingBox().expandTowards(hx * this.speed, 0.0, hz * this.speed);
         if (!level.noCollision(this, swept)) {
            for (double h : new double[]{0.52, 1.02}) {
               if (level.noCollision(this, swept.move(0.0, h, 0.0))) {
                  lift = h;
                  break;
               }
            }
         }
      }

      Vec3 stepMove = this.getDeltaMovement();
      this.move(MoverType.SELF, lift > 0.0 ? new Vec3(stepMove.x, lift, stepMove.z) : stepMove);
      Vec3 after = this.getDeltaMovement();
      this.velY = after.y;
      if (this.horizontalCollision) {
         this.speed *= 0.5F;
      }

      if (airborne && this.onGround() && impact < -0.06) {
         FlightPhysics.Landing land = FlightPhysics.landing((float)(-impact), load);
         if (land.kind() != FlightPhysics.Kind.SOFT) {
            boolean crash = land.kind() == FlightPhysics.Kind.CRASH;
            this.speed *= crash ? 0.25F : 0.7F;
            this.velY = crash ? 0.0 : -impact * 0.3;
            if (level.isClientSide && this.getControllingPassenger() instanceof Player pilot) {
               pilot.displayClientMessage(Component.translatable(crash ? "hud.beautifuldecor.airliner_crash" : "hud.beautifuldecor.airliner_hard_landing"), true);
               level.playLocalSound(
                  this.getX(),
                  this.getY(),
                  this.getZ(),
                  crash ? SoundEvents.GENERIC_EXPLODE : SoundEvents.ANVIL_LAND,
                  SoundSource.NEUTRAL,
                  crash ? 1.5F : 1.0F,
                  crash ? 0.8F : 0.5F,
                  false
               );
            }
         }
      }
   }

   private void serverLandingCheck(double dy) {
      if (!this.level().isClientSide) {
         boolean air = !this.onGround();
         if (this.serverAir && !air && this.serverPrevDy < -0.06 && this.isVehicle()) {
            FlightPhysics.Landing land = FlightPhysics.landing((float)(-this.serverPrevDy), this.loadFactor());
            if (land.damage() > 0.0F) {
               for (Entity passenger : this.getPassengers()) {
                  passenger.hurt(this.level().damageSources().flyIntoWall(), land.damage());
               }

               this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.0F, 0.5F);
            }
         }

         this.serverAir = air;
         if (air) {
            this.serverPrevDy = dy;
         }
      }
   }

   private void updateVisuals() {
      double dx = this.getX() - this.xo;
      double dy = this.getY() - this.yo;
      double dz = this.getZ() - this.zo;
      this.visVelX = dx;
      this.visVelY = dy;
      this.visVelZ = dz;
      float yawRad = this.getYRot() * 0.017453292F;
      this.visualForward = (float)(dx * -Mth.sin(yawRad) + dz * Mth.cos(yawRad));
      this.visualSpeed = (float)Math.sqrt(dx * dx + dz * dz);
      this.visualClimb = (float)dy;
      this.yawDelta = Mth.wrapDegrees(this.getYRot() - this.yRotO);
      this.pitchDelta = this.getXRot() - this.xRotO;
      this.serverLandingCheck(dy);
      float targetRpm = this.isVehicle() && !this.fuelEmpty() ? 1.0F : 0.0F;
      this.rpm = this.rpm < targetRpm ? Math.min(targetRpm, this.rpm + 0.0045F) : Math.max(targetRpm, this.rpm - 0.003F);
      this.fanAngleO = this.fanAngle;
      this.fanAngle = this.fanAngle + this.rpm * 0.9F;
      if (this.fanAngle > 6.2831855F) {
         this.fanAngle -= 6.2831855F;
         this.fanAngleO -= 6.2831855F;
      }

      this.wheelAngleO = this.wheelAngle;
      if (this.onGround() && this.gearPos < 0.5F) {
         this.wheelAngle = this.wheelAngle + this.visualForward / 0.875F;
         if (this.wheelAngle > 50.265484F || this.wheelAngle < -50.265484F) {
            this.wheelAngle = 0.0F;
            this.wheelAngleO = 0.0F;
         }
      }

      this.gearPosO = this.gearPos;
      float gearTarget = this.isGearUp() ? 1.0F : 0.0F;
      this.gearPos = this.gearPos < gearTarget ? Math.min(gearTarget, this.gearPos + 0.03F) : Math.max(gearTarget, this.gearPos - 0.03F);
   }

   public float getRpm() {
      return this.rpm;
   }

   public float getFanAngle(float partialTick) {
      return Mth.lerp(partialTick, this.fanAngleO, this.fanAngle);
   }

   public float getWheelAngle(float partialTick) {
      return Mth.lerp(partialTick, this.wheelAngleO, this.wheelAngle);
   }

   public float getGearPosition(float partialTick) {
      return Mth.lerp(partialTick, this.gearPosO, this.gearPos);
   }

   public float getPitchVisual(float partialTick) {
      return Mth.lerp(partialTick, this.xRotO, this.getXRot());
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

   public float getPitchDelta() {
      return this.pitchDelta;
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
      return 6;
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
      this.entityData.set(GEAR_UP, tag.getBoolean("GearUp"));
      this.entityData.set(LIGHT, tag.getBoolean("Light"));
      this.entityData.set(FUEL, tag.contains("Fuel") ? tag.getInt("Fuel") : -1);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      VehiclePaint.write(this, tag);
      VehicleStorage.save(this.storage, tag);
      tag.putBoolean("GearUp", this.isGearUp());
      tag.putBoolean("Light", this.isLightOn());
      tag.putInt("Fuel", (Integer)this.entityData.get(FUEL));
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }
}
