package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.client.VehicleRadioScreen;
import com.example.beautifuldecor.item.HoseItem;
import com.example.beautifuldecor.item.PumpNozzleItem;
import com.example.beautifuldecor.radio.RadioStations;
import com.example.beautifuldecor.weather.WeatherState;
import java.util.ArrayList;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public abstract class VehicleEntity extends Entity implements PaintableVehicle, HasVehicleStorage, SkinnableVehicle, FuelVehicle {
   private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> CARRIER = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> CARRY_SLOT = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> CARRY_PROG = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> CRASH_CAP = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> CRASH_SEQ = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ROLL_SIDE = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> SIREN = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> PAINT_BODY = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_HANDLE = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_RIM = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> PAINT_EXTRA = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<String> RADIO_URL = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<String> RADIO_NAME = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Boolean> RADIO_ON = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> RADIO_VOLUME = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> WHEEL_HP = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> BUMPER_HP = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ENGINE_HP = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_HP = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
   private static final float UNLOADED_LIMIT = 0.9F;
   public static final int ACTION_SIREN = 3;
   public static final int ACTION_LIGHT = 0;
   public static final int ACTION_HORN = 1;
   public static final int ACTION_RADIO = 2;
   private int lerpSteps;
   private double lerpX;
   private double lerpY;
   private double lerpZ;
   private double lerpYRot;
   private double lerpXRot;
   private float speed;
   private boolean inForward;
   private boolean inBack;
   private boolean inLeft;
   private boolean inRight;
   private boolean inBrake;
   private float wheelRot;
   private float wheelRotO;
   private float lean;
   private float leanO;
   private float steer;
   private float steerO;
   private float visualSpeed;
   private float yawDelta;
   @Nullable
   private int[] paintPreview;
   private final PaintExtras paintExtras = new PaintExtras();
   private Vec3 lastRiddenVelocity = Vec3.ZERO;
   private boolean wasRidden;
   public static final double GRAVITY = 0.0375;
   private float airPitch;
   private float airPitchO;
   private float pivotX;
   private float pivotXO;
   private float pivotY;
   private float pivotYO;
   private float airBlend;
   private int flipTicks;
   private int slipDir;
   private int tipSlopeTicks;
   private final VehicleBody.Sim body = new VehicleBody.Sim();
   private final double[] sampleXs = new double[9];
   private final double[] sampleHs = new double[9];
   @Nullable
   private VehicleBody.Geometry geometryCache;
   private boolean geometryDone;
   private double bounceVy;
   private double fallPeak;
   private long lastHonkTick = -100L;
   @Nullable
   private final SimpleContainer storage;
   private static final double[][] NO_BUTTONS = new double[0][];
   private final SpeedChunks.Tracker chunkTracker = new SpeedChunks.Tracker();
   private int crashSeen = -2147483648;
   private int carryWait;
   @Nullable
   private UUID carrierUuid;
   public int carryDir;
   public boolean craneHold;
   private float rollAngle;
   private float rollAngleO;
   private double lateralEma;
   private int tipTicks;
   private float prevAbsSpeed;
   private double slopeSmooth;

   protected VehicleEntity(EntityType<? extends VehicleEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
      int rows = this.storageRows();
      this.storage = rows > 0 ? new VehicleStorage.Box(this, rows) : null;
   }

   @Override
   public int storageRows() {
      return 0;
   }

   @Nullable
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

   protected abstract VehicleEntity.Spec spec();

   @Nullable
   protected abstract SoundEvent getStartSound();

   protected abstract SoundEvent getHornSound();

   @Override
   public int skinCount() {
      return 1;
   }

   public int policeSkin() {
      return -1;
   }

   @Override
   public String skinKey(int skin) {
      return "skin.beautifuldecor.generic." + skin;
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
      return this.skinHasSiren(this.getSkin());
   }

   public boolean skinHasSiren(int skin) {
      return this.policeSkin() >= 0 && skin == this.policeSkin();
   }

   @Override
   public boolean isSirenOn() {
      return this.hasSiren() && (Boolean)this.entityData.get(SIREN);
   }

   public void toggleSiren(ServerPlayer player) {
      if (this.hasSiren()) {
         boolean on = !this.isSirenOn();
         this.entityData.set(SIREN, on);
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.6F, on ? 1.3F : 0.8F);
         player.displayClientMessage(Component.translatable(on ? "hud.beautifuldecor.siren_on" : "hud.beautifuldecor.siren_off"), true);
      }
   }

   public boolean hasCabButtons() {
      return false;
   }

   protected double[][] cabButtons() {
      return NO_BUTTONS;
   }

   protected float hornVolume() {
      return 1.6F;
   }

   @Nullable
   public SoundEvent getEngineLoop() {
      return null;
   }

   protected int seatCount() {
      return 1;
   }

   public VehicleEntity.Spec getSpec() {
      return this.spec();
   }

   public float getMaxSpeed() {
      return this.spec().maxSpeed();
   }

   public int getWheelHp() {
      return (Integer)this.entityData.get(WHEEL_HP);
   }

   public int getBumperHp() {
      return (Integer)this.entityData.get(BUMPER_HP);
   }

   public int getEngineHp() {
      return (Integer)this.entityData.get(ENGINE_HP);
   }

   public int getPaintHp() {
      return (Integer)this.entityData.get(PAINT_HP);
   }

   private static int clampHp(int v) {
      return Math.max(0, Math.min(100, v));
   }

   public void setWheelHp(int v) {
      this.entityData.set(WHEEL_HP, clampHp(v));
   }

   public void setBumperHp(int v) {
      this.entityData.set(BUMPER_HP, clampHp(v));
   }

   public void setEngineHp(int v) {
      this.entityData.set(ENGINE_HP, clampHp(v));
   }

   public void setPaintHp(int v) {
      this.entityData.set(PAINT_HP, clampHp(v));
   }

   public void repairFully() {
      this.setWheelHp(100);
      this.setBumperHp(100);
      this.setEngineHp(100);
      this.setPaintHp(100);
   }

   public void washPaint() {
      this.setPaintHp(100);
   }

   public float damageSpeedFactor() {
      float avg = (this.getWheelHp() + this.getEngineHp()) / 200.0F;
      return 0.4F + 0.6F * avg;
   }

   private void applyCrashDamage(float preSpeed, float cap) {
      float top = Math.max(4.0F, this.spec().maxSpeed());
      float sev = Mth.clamp((preSpeed - cap) / top, 0.0F, 1.0F);
      if (!(sev <= 0.0F)) {
         this.setBumperHp(this.getBumperHp() - (int)(sev * 25.0F));
         this.setWheelHp(this.getWheelHp() - (int)(sev * 15.0F));
         this.setEngineHp(this.getEngineHp() - (int)(sev * 10.0F));
         this.setPaintHp(this.getPaintHp() - (int)(sev * 8.0F));
      }
   }

   public float[] getGearFractions() {
      return new float[]{0.0F, 0.105F, 0.21F, 0.358F, 0.526F, 0.737F, 1.0F};
   }

   public boolean canAddPassenger(Entity passenger) {
      return !this.isRolled() && this.getPassengers().size() < this.seatCount();
   }

   protected void defineSynchedData() {
      this.entityData.define(LIGHT, Boolean.FALSE);
      this.entityData.define(SKIN, 0);
      this.entityData.define(SIREN, Boolean.FALSE);
      this.entityData.define(CARGO, 0);
      this.entityData.define(CARRIER, -1);
      this.entityData.define(ROLL_SIDE, 0);
      this.entityData.define(CRASH_CAP, 0.0F);
      this.entityData.define(FUEL, -1);
      this.entityData.define(CRASH_SEQ, 0);
      this.entityData.define(CARRY_SLOT, 0);
      this.entityData.define(CARRY_PROG, 0.0F);
      this.entityData.define(PAINT_BODY, -1);
      this.entityData.define(PAINT_HANDLE, -1);
      this.entityData.define(PAINT_RIM, -1);
      this.entityData.define(PAINT_EXTRA, "");
      this.entityData.define(RADIO_URL, "");
      this.entityData.define(RADIO_NAME, "");
      this.entityData.define(RADIO_ON, Boolean.FALSE);
      this.entityData.define(RADIO_VOLUME, 70);
      this.entityData.define(WHEEL_HP, 100);
      this.entityData.define(BUMPER_HP, 100);
      this.entityData.define(ENGINE_HP, 100);
      this.entityData.define(PAINT_HP, 100);
   }

   public String getRadioUrl() {
      return (String)this.entityData.get(RADIO_URL);
   }

   public String getRadioName() {
      return (String)this.entityData.get(RADIO_NAME);
   }

   public boolean isRadioOn() {
      return (Boolean)this.entityData.get(RADIO_ON);
   }

   public int getRadioVolume() {
      return (Integer)this.entityData.get(RADIO_VOLUME);
   }

   public boolean radioShouldPlay() {
      return !this.isRemoved() && this.isRadioOn() && !this.getRadioUrl().isEmpty() && this.isVehicle();
   }

   public void setRadioStation(String url, String name) {
      this.entityData.set(RADIO_URL, url);
      this.entityData.set(RADIO_NAME, name);
      this.entityData.set(RADIO_ON, Boolean.TRUE);
   }

   public void setRadioOn(boolean on) {
      this.entityData.set(RADIO_ON, on && !this.getRadioUrl().isEmpty());
   }

   public void setRadioVolume(int volume) {
      this.entityData.set(RADIO_VOLUME, RadioStations.clampVolume(volume));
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

   public boolean isLightOn() {
      return (Boolean)this.entityData.get(LIGHT);
   }

   public double[][] headlightOffsets() {
      return new double[][]{{-0.62, 0.72, 1.0}, {0.62, 0.72, 1.0}};
   }

   public boolean canRiderInteract() {
      return this.cabButtons().length > 0;
   }

   protected void cabAction(ServerPlayer player, int action) {
   }

   private int buttonUnderCrosshair(Player player) {
      double yaw = this.getYRot() * 0.017453292F;
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getViewVector(1.0F);
      int best = -1;
      double bestT = 1.0E9;

      for (double[] b : this.cabButtons()) {
         double px = this.getX() - Mth.sin((float)yaw) * b[2] + Mth.cos((float)yaw) * b[0];
         double py = this.getY() + b[1];
         double pz = this.getZ() + Mth.cos((float)yaw) * b[2] + Mth.sin((float)yaw) * b[0];
         double t = (px - eye.x) * look.x + (py - eye.y) * look.y + (pz - eye.z) * look.z;
         if (!(t < 0.05) && !(t > 3.0)) {
            double cx = eye.x + look.x * t - px;
            double cy = eye.y + look.y * t - py;
            double cz = eye.z + look.z * t - pz;
            if (((int)b[4] != 3 || this.hasSiren()) && cx * cx + cy * cy + cz * cz < b[3] * b[3] && t < bestT) {
               bestT = t;
               best = (int)b[4];
            }
         }
      }

      return best;
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (this.fuelSpec() != null && player.getItemInHand(hand).getItem() instanceof HoseItem) {
         return HoseItem.onTarget(player, hand, player.getItemInHand(hand), this);
      } else if (this.fuelSpec() != null && player.getItemInHand(hand).getItem() instanceof PumpNozzleItem) {
         return PumpNozzleItem.onTarget(player, hand, player.getItemInHand(hand), this);
      } else if (player.getVehicle() == this && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
         int action = this.buttonUnderCrosshair(player);
         if (action < 0) {
            return InteractionResult.PASS;
         } else {
            if (this.level().isClientSide) {
               if (action == 2) {
                  DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VehicleRadioScreen.tryOpen(Minecraft.getInstance()));
               }
            } else if (player instanceof ServerPlayer sp && this.getControllingPassenger() == player) {
               if (action == 0) {
                  this.toggleLight(sp);
               } else if (action == 1) {
                  this.honk();
               } else if (action == 3) {
                  this.toggleSiren(sp);
               } else {
                  this.cabAction(sp, action);
               }
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide);
         }
      } else if (this.isRolled()) {
         if (!this.level().isClientSide) {
            if (player.isSecondaryUseActive()) {
               this.rightUp();
            } else if (player instanceof ServerPlayer spx) {
               spx.displayClientMessage(Component.translatable("hud.beautifuldecor.rolled_hint"), true);
            }
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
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
         SoundEvent start = this.getStartSound();
         if (start != null && this.getControllingPassenger() == player) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), start, SoundSource.NEUTRAL, 1.0F, 1.0F);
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

   @Nullable
   public LivingEntity getControllingPassenger() {
      return this.getFirstPassenger() instanceof LivingEntity living ? living : null;
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      float yawRad = this.getYRot() * 0.017453292F;
      double leftX = Mth.cos(yawRad);
      double leftZ = Mth.sin(yawRad);
      double distance = this.spec().dismountDistance();

      for (double side : new double[]{distance, -distance}) {
         for (double up : new double[]{0.0, 1.0}) {
            Vec3 target = new Vec3(this.getX() + leftX * side, this.getY() + up, this.getZ() + leftZ * side);
            AABB box = passenger.getBoundingBox().move(target.subtract(passenger.position()));
            if (this.level().noCollision(passenger, box)) {
               return target;
            }
         }
      }

      return super.getDismountLocationForPassenger(passenger);
   }

   public void toggleLight(ServerPlayer player) {
      boolean on = !this.isLightOn();
      this.entityData.set(LIGHT, on);
      this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.6F, on ? 1.2F : 0.9F);
      player.displayClientMessage(Component.translatable(on ? "hud.beautifuldecor.motorcycle_light_on" : "hud.beautifuldecor.motorcycle_light_off"), true);
   }

   public void honk() {
      long now = this.level().getGameTime();
      if (now - this.lastHonkTick >= 8L) {
         this.lastHonkTick = now;
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), this.getHornSound(), SoundSource.NEUTRAL, this.hornVolume(), 1.0F);
      }
   }

   protected VehicleHull.Spec hull() {
      return null;
   }

   protected final void refreshHull() {
      VehicleHull.Spec h = this.activeHull();
      if (h != null) {
         VehicleHull.refresh(this, h);
      }
   }

   public void move(MoverType type, Vec3 delta) {
      VehicleHull.Spec h = this.activeHull();
      if (h == null) {
         super.move(type, delta);
      } else {
         VehicleHull.refresh(this, h);
         super.move(type, delta);
         VehicleHull.fixPosition(this, h);
      }
   }

   public void tick() {
      super.tick();
      this.syncCargo();
      if (this.isCarried()) {
         this.carriedTick();
      } else {
         this.tickLerp();
         VehicleLights.update(this, this.isLightOn(), false);
         if (this.isControlledByLocalInstance()) {
            this.driveTick();
         } else if (this.level().isClientSide || this.isVehicle()) {
            this.setDeltaMovement(Vec3.ZERO);
            if (!this.level().isClientSide) {
               this.lastRiddenVelocity = new Vec3(this.getX() - this.xo, 0.0, this.getZ() - this.zo);
               this.wasRidden = true;
            }
         } else if (this.craneHold) {
            this.setDeltaMovement(Vec3.ZERO);
         } else {
            this.freeTick();
         }

         this.updateVisuals();
         this.refreshHull();
         if (!this.level().isClientSide) {
            this.fallCheck();
            VehicleImpact.tick(this, this.impactProfile(), this.getControllingPassenger());
            this.crashCheck();
            SpeedChunks.tick(this.chunkTracker, this);
            this.fuelTick();
            this.rollCheck();
            this.pitchCheck();
         }
      }
   }

   @Nullable
   @Override
   public FuelVehicle.Spec fuelSpec() {
      return null;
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
      if (this.fuelSpec() != null && !this.isCarried()) {
         double top = Math.max(0.01, (double)this.spec().maxSpeed());
         double load = Math.abs(this.visualSpeed) / top;
         double mass = Math.min(1.6, Math.sqrt(Math.max(1.0, this.totalMassKg() / Math.max(1.0, this.physics().massKg()))));
         FuelSystem.tick(this, this, load, mass);
      }
   }

   private void crashCheck() {
      if (!this.isCarried() && this.getControllingPassenger() != null && this.level() instanceof ServerLevel sl) {
         Vec3 var5 = new Vec3(this.getX() - this.xo, 0.0, this.getZ() - this.zo);
         double cap = VehicleCrash.process(
            sl, this, VehicleCrash.boxes(this), var5, this.totalMassKg(), this.onGround() ? VehicleCrash.Mode.GROUND : VehicleCrash.Mode.STRICT, 5.0
         );
         if (cap >= 0.0) {
            this.entityData.set(CRASH_CAP, (float)cap);
            this.entityData.set(CRASH_SEQ, (Integer)this.entityData.get(CRASH_SEQ) + 1);
            this.applyCrashDamage(this.speed, (float)cap);
         }
      }
   }

   private void applyCrashCap() {
      int seq = (Integer)this.entityData.get(CRASH_SEQ);
      if (this.crashSeen == -2147483648) {
         this.crashSeen = seq;
      } else if (seq != this.crashSeen) {
         this.crashSeen = seq;
         this.speed = (float)VehicleCrash.capSpeed(this.speed, ((Float)this.entityData.get(CRASH_CAP)).floatValue());
      }
   }

   protected VehicleImpact.Profile impactProfile() {
      if (this instanceof BicycleEntity) {
         return VehicleImpact.BICYCLE;
      } else if (this instanceof MotorcycleEntity) {
         return VehicleImpact.MOTORCYCLE;
      } else if (this instanceof DeliveryTruckEntity truck) {
         return truck.prizeTier > 0 ? null : VehicleImpact.TRUCK;
      } else {
         return VehicleImpact.CAR;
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
         this.setXRot(this.getXRot() + (float)Mth.wrapDegrees(this.lerpXRot - this.getXRot()) / this.lerpSteps);
         this.lerpSteps--;
         this.setPos(x, y, z);
         this.setRot(this.getYRot(), this.getXRot());
      }
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      if (!this.isCarried()) {
         this.lerpX = x;
         this.lerpY = y;
         this.lerpZ = z;
         this.lerpYRot = yRot;
         this.lerpXRot = xRot;
         this.lerpSteps = 10;
      }
   }

   public boolean isCarried() {
      return (Integer)this.entityData.get(CARRIER) != -1;
   }

   public int getCarrierId() {
      return (Integer)this.entityData.get(CARRIER);
   }

   public int getCarrySlot() {
      return (Integer)this.entityData.get(CARRY_SLOT);
   }

   public float getCarryProg() {
      return (Float)this.entityData.get(CARRY_PROG);
   }

   public void setCarryProg(float prog) {
      this.entityData.set(CARRY_PROG, prog);
   }

   public void attachTo(TrailerEntity trailer, int slot, float prog) {
      this.entityData.set(CARRIER, trailer.getId());
      this.entityData.set(CARRY_SLOT, slot);
      this.entityData.set(CARRY_PROG, prog);
      this.carrierUuid = trailer.getUUID();
      this.carryDir = 1;
      this.carryWait = 0;
      this.body.reset();
      this.setXRot(0.0F);
      this.setDeltaMovement(Vec3.ZERO);
      this.speed = 0.0F;
   }

   public void detach() {
      this.entityData.set(CARRIER, -1);
      this.carrierUuid = null;
      this.carryDir = 0;
      this.setDeltaMovement(Vec3.ZERO);
      this.speed = 0.0F;
   }

   private void carriedTick() {
      int id = (Integer)this.entityData.get(CARRIER);
      if (id >= 0) {
         if (this.level().getEntity(id) instanceof TrailerEntity t && !t.isRemoved()) {
            t.registerCarried(this);
         } else if (!this.level().isClientSide) {
            this.detach();
            return;
         }
      } else if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
         if ((this.carrierUuid == null ? null : sl.getEntity(this.carrierUuid)) instanceof TrailerEntity t && !t.isRemoved()) {
            this.entityData.set(CARRIER, t.getId());
            this.carryDir = 0;
         } else if (++this.carryWait > 600) {
            this.detach();
         }
      }

      this.updateVisuals();
      this.refreshHull();
      VehicleLights.update(this, this.isLightOn(), false);
   }

   private void freeTick() {
      Vec3 motion = this.getDeltaMovement();
      if (this.wasRidden) {
         this.wasRidden = false;
         motion = this.lastRiddenVelocity.scale(0.9);
      }

      boolean grounded = this.onGround();
      boolean rolled = this.isRolled();
      double friction = grounded ? (rolled ? 0.93 : 0.82) : 0.99;
      double vx = motion.x * friction;
      double vz = motion.z * friction;
      if (Math.abs(vx) < 0.004) {
         vx = 0.0;
      }

      if (Math.abs(vz) < 0.004) {
         vz = 0.0;
      }

      double vy = grounded ? -0.04 : (motion.y - 0.0375) * 0.99;
      this.setDeltaMovement(vx, vy, vz);
      if (vx != 0.0 || vz != 0.0 || !grounded) {
         this.move(MoverType.SELF, this.getDeltaMovement());
      }

      if (!rolled && (vx != 0.0 || vz != 0.0 || !this.onGround() || Math.abs(this.body.pitch) > 0.4 || this.tickCount % 20 == 0)) {
         double yawR = Math.toRadians(this.getYRot());
         this.bodyTick(vx * -Math.sin(yawR) + vz * Math.cos(yawR), 0.0);
         if (this.slipDir != 0 && this.onGround()) {
            double push = 0.1 * this.slipDir;
            this.setDeltaMovement(this.getDeltaMovement().add(-Math.sin(yawR) * push * 0.5, 0.0, Math.cos(yawR) * push * 0.5));
         }
      }

      if (rolled && grounded && vx * vx + vz * vz > 0.01 && this.level() instanceof ServerLevel sl) {
         if (this.tickCount % 2 == 0) {
            sl.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 0.1, this.getZ(), 4, 0.8, 0.1, 0.8, 0.15);
         }

         if (this.tickCount % 5 == 0) {
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.35F, 0.5F);
         }
      }
   }

   protected double tipLimit() {
      VehicleBody.Geometry g = this.geometry();
      return g == null ? 1.25 : g.tipLimit();
   }

   protected double cogHeight() {
      VehicleHull.Spec h = this.hull();
      return h == null ? 0.8 : 0.42 * h.height();
   }

   protected int wheelCount() {
      return 4;
   }

   public final boolean isEnclosed() {
      return this.wheelCount() != 2;
   }

   @Nullable
   public final VehicleBody.Geometry geometry() {
      if (!this.geometryDone) {
         this.geometryDone = true;
         VehicleHull.Spec h = this.hull();
         this.geometryCache = h == null ? null : VehicleBody.Geometry.of(h.width(), h.length(), h.front(), this.cogHeight(), this.wheelCount());
      }

      return this.geometryCache;
   }

   private double groundRel(double x, double z, double y) {
      Level level = this.level();
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int top = Mth.floor(y + 1.2);
      MutableBlockPos pos = new MutableBlockPos();

      for (int by = top; by >= top - 8; by--) {
         pos.set(bx, by, bz);
         if (!level.hasChunkAt(pos)) {
            return 0.0;
         }

         VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
         if (!shape.isEmpty()) {
            return Mth.clamp(by + shape.max(Axis.Y) - y, -6.0, 1.2);
         }
      }

      return -6.0;
   }

   private void sampleBody(VehicleBody.Geometry g) {
      double yaw = Math.toRadians(this.getYRot());
      double fx = -Math.sin(yaw);
      double fz = Math.cos(yaw);
      int n = this.sampleXs.length;

      for (int i = 0; i < n; i++) {
         double x = g.xRear() - 0.3 + (g.wheelbase() + 0.6) * i / (n - 1);
         this.sampleXs[i] = x;
         this.sampleHs[i] = this.groundRel(this.getX() + fx * x, this.getZ() + fz * x, this.getY());
      }
   }

   private double crossSlopeDeg(VehicleBody.Geometry g) {
      double yaw = Math.toRadians(this.getYRot());
      double fx = -Math.sin(yaw);
      double fz = Math.cos(yaw);
      double lx = Math.cos(yaw);
      double lz = Math.sin(yaw);
      double cx = this.getX() + fx * g.xCog();
      double cz = this.getZ() + fz * g.xCog();
      double half = g.track() * 0.5;
      double left = this.groundRel(cx + lx * half, cz + lz * half, this.getY());
      double right = this.groundRel(cx - lx * half, cz - lz * half, this.getY());
      return !(left <= -5.9) && !(right <= -5.9) ? Math.toDegrees(Math.atan2(right - left, g.track())) : 0.0;
   }

   private void bodyTick(double forwardBt, double accelMs2) {
      VehicleBody.Geometry g = this.geometry();
      if (g != null && !this.isRolled() && !this.isCarried()) {
         this.body.pitch = this.getXRot();
         this.sampleBody(g);
         double vy = this.getY() - this.yo;
         VehicleBody.step(this.body, g, this.sampleXs, this.sampleHs, this.onGround(), forwardBt, vy, accelMs2);
         this.slipDir = this.body.slip;
         this.setXRot((float)this.body.pitch);
      }
   }

   public boolean isRolled() {
      return (Integer)this.entityData.get(ROLL_SIDE) != 0;
   }

   public float getRollOver(float partialTick) {
      return Mth.lerp(partialTick, this.rollAngleO, this.rollAngle);
   }

   @Nullable
   public VehicleHull.Spec baseHull() {
      return this.hull();
   }

   protected final VehicleHull.Spec activeHull() {
      VehicleHull.Spec h = this.hull();
      return h != null && !(Math.abs(this.rollAngle) < 45.0F) && !(Math.abs(this.rollAngle) > 135.0F)
         ? new VehicleHull.Spec(h.height(), h.length(), h.front(), h.width())
         : h;
   }

   private void rollCheck() {
      double limit = this.tipLimit();
      if (!(limit <= 0.0) && !this.isRolled() && !this.isCarried()) {
         boolean driven = this.getControllingPassenger() != null;
         float absV = Math.abs(this.visualSpeed);
         double lateral = absV * Math.toRadians(Math.abs(this.yawDelta));
         this.lateralEma = this.lateralEma + (lateral - this.lateralEma) * 0.5;
         boolean tip = driven && this.onGround() && absV > 0.25F && this.lateralEma > this.spec().lateralGrip() * limit;
         this.tipTicks = tip ? this.tipTicks + 1 : Math.max(0, this.tipTicks - 1);
         float drop = this.prevAbsSpeed - absV;
         boolean crash = driven && this.prevAbsSpeed > 1.0F && drop > 0.9F && Math.abs(this.yawDelta) > 1.5F;
         this.prevAbsSpeed = absV;
         VehicleBody.Geometry geo = this.geometry();
         if (geo != null && geo.wheels() > 2 && this.onGround() && this.tickCount % 3 == 0) {
            double slope = this.crossSlopeDeg(geo);
            this.tipSlopeTicks = Math.abs(slope) > geo.tipAngleDeg() * 0.9 ? this.tipSlopeTicks + 1 : 0;
            if (this.tipSlopeTicks >= 4) {
               this.tipSlopeTicks = 0;
               this.rollOver(slope > 0.0 ? 1 : -1);
               return;
            }
         }

         if (this.tipTicks >= 3 || crash) {
            this.rollOver(this.yawDelta >= 0.0F ? 1 : -1);
         }
      }
   }

   private void pitchCheck() {
      if (this.geometry() != null && !this.isRolled() && !this.isCarried()) {
         float pitch = this.getXRot();
         if (!this.onGround() || !(Math.abs(pitch) > 62.0F)) {
            this.flipTicks = 0;
         } else if (++this.flipTicks >= 2) {
            this.flipTicks = 0;
            this.rollOver(pitch < 0.0F ? -2 : 2);
         }
      } else {
         this.flipTicks = 0;
      }
   }

   public void rollOver(int side) {
      if (!this.isRolled() && side != 0) {
         this.entityData.set(ROLL_SIDE, side);
         this.body.reset();
         this.setXRot(0.0F);
         side = Integer.signum(side);
         float yawRad = this.getYRot() * 0.017453292F;
         double speedNow = this.visualSpeed;
         Vec3 slide = new Vec3(-Mth.sin(yawRad) * speedNow, 0.0, Mth.cos(yawRad) * speedNow);
         this.lastRiddenVelocity = slide;
         this.wasRidden = true;
         this.speed = 0.0F;
         double mps = Math.abs(speedNow) * 20.0;
         float damage = (float)Math.max(0.0, Math.min(20.0, (mps - 6.0) * 0.45));
         Vec3 side3 = new Vec3(Mth.cos(yawRad), 0.0, Mth.sin(yawRad)).scale(side * 0.35);

         for (Entity passenger : new ArrayList<>(this.getPassengers())) {
            passenger.stopRiding();
            passenger.setDeltaMovement(slide.scale(0.8).add(side3).add(0.0, 0.3, 0.0));
            passenger.hurtMarked = true;
            if (damage > 0.0F) {
               passenger.hurt(this.level().damageSources().flyIntoWall(), damage);
            }
         }

         if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.2F, 0.5F);
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 0.8F, 0.7F);
            sl.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.5, this.getZ(), (int)Math.min(40.0, 8.0 + mps), 1.0, 0.3, 1.0, 0.05);
         }

         this.onRolledOver();
      }
   }

   protected void onRolledOver() {
   }

   public void rightUp() {
      if (this.isRolled()) {
         this.entityData.set(ROLL_SIDE, 0);
         this.body.reset();
         this.setXRot(0.0F);
         this.setDeltaMovement(Vec3.ZERO);
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.8F, 0.6F);
      }
   }

   private void tickRollAngle() {
      this.rollAngleO = this.rollAngle;
      float goal = ((Integer)this.entityData.get(ROLL_SIDE)).intValue() * 90.0F;
      float diff = goal - this.rollAngle;
      if (Math.abs(diff) < 0.6F) {
         this.rollAngle = goal;
      } else {
         this.rollAngle = this.rollAngle + (diff * 0.2F + Math.signum(diff) * 0.5F);
      }
   }

   public void setRiderInput(boolean forward, boolean back, boolean left, boolean right, boolean brake) {
      this.inForward = forward;
      this.inBack = back;
      this.inLeft = left;
      this.inRight = right;
      this.inBrake = brake;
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

   protected VehiclePhysics.Params physics() {
      return new VehiclePhysics.Params(
         1500.0, 120000.0, 3.0, 7.5, 3.5, 0.8, 0.015, 0.9, this.spec().maxSpeed() * this.damageSpeedFactor() * 20.0, this.spec().reverseSpeed() * 20.0
      );
   }

   public double totalMassKg() {
      return this.physics().massKg() + 80.0 * this.getPassengers().size() + ((Integer)this.entityData.get(CARGO)).intValue();
   }

   private void driveTick() {
      VehicleEntity.Spec spec = this.spec();
      float maxSpeed = spec.maxSpeed() * this.damageSpeedFactor();
      float reverseSpeed = spec.reverseSpeed();
      Level level = this.level();
      boolean grounded = this.onGround();
      double bounce = this.bounceVy;
      if (bounce > 0.0) {
         this.bounceVy = 0.0;
         grounded = false;
      }

      this.applyCrashCap();
      float v = this.speed;
      if (grounded) {
         int drive = 0;
         boolean braking = false;
         boolean engine = !this.fuelEmpty();
         if (this.inForward) {
            if (v < -0.02F) {
               braking = true;
            } else if (engine) {
               drive++;
            }
         }

         if (this.inBack) {
            if (v > 0.03F) {
               braking = true;
            } else if (engine) {
               drive--;
            }
         }

         double tan = this.slopeSmooth;
         double slope = tan / Math.sqrt(1.0 + tan * tan);
         boolean cloudySide = level.isClientSide() ? WeatherState.isCloudyClient() : WeatherState.server(level).cloudy();
         int hailSide = level.isClientSide() ? WeatherState.hailLevelClient() : WeatherState.server(level).hailLevel();
         double grip = WeatherState.grip(level, cloudySide, hailSide);
         v = (float)VehiclePhysics.step(this.physics(), v, this.totalMassKg(), slope, drive, braking, this.inBrake, grip);
      } else {
         v *= 0.999F;
      }

      v = Mth.clamp(v, -reverseSpeed, maxSpeed * 1.6F);
      float vBefore = this.speed;
      if (this.slipDir != 0 && grounded) {
         v = this.slipDir > 0 ? Math.max(v, 0.1F) : Math.min(v, -0.1F);
      }

      float yawRad0 = this.getYRot() * 0.017453292F;
      double hx = -Mth.sin(yawRad0);
      double hz = Mth.cos(yawRad0);
      if (v > 0.9F) {
         double look = 10.0 + v * 4.0;
         BlockPos ahead = new BlockPos(Mth.floor(this.getX() + hx * look), Mth.floor(this.getY()), Mth.floor(this.getZ() + hz * look));
         if (!level.hasChunkAt(ahead)) {
            v = Math.max(0.9F, v - 0.6F);
         }
      }

      float steerInput = (this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F);
      float turn = 0.0F;
      float absV = Math.abs(v);
      if (steerInput != 0.0F && absV > 0.02F && grounded) {
         float byGrip = (float)Math.toDegrees(spec.lateralGrip() / Math.max(absV, 0.05F));
         turn = Math.min(spec.maxTurn(), byGrip) * Math.min(1.0F, absV / 0.35F);
         if (this.inBrake) {
            turn *= 1.4F;
         }

         turn *= steerInput * (v < 0.0F ? -1.0F : 1.0F);
      }

      this.setYRot(this.getYRot() + turn);
      this.yawDelta = turn;
      float yawRad = this.getYRot() * 0.017453292F;
      hx = -Mth.sin(yawRad);
      hz = Mth.cos(yawRad);
      double dx = hx * v;
      double dz = hz * v;
      double vy = grounded ? -0.04 : (bounce > 0.0 ? bounce : (this.getDeltaMovement().y - 0.0375) * 0.99);
      double lift = 0.0;
      if (grounded && absV > 0.01F) {
         AABB swept = this.getBoundingBox().expandTowards(dx, 0.0, dz);
         if (!level.noCollision(this, swept)) {
            for (double h : spec.stepLifts()) {
               if (level.noCollision(this, swept.move(0.0, h, 0.0))) {
                  lift = h;
                  break;
               }
            }
         }
      }

      double beforeX = this.getX();
      double beforeZ = this.getZ();
      double beforeY = this.getY();
      this.setDeltaMovement(dx, vy, dz);
      this.move(MoverType.SELF, new Vec3(dx, lift > 0.0 ? lift : vy, dz));
      if (!grounded && this.onGround() && vy < -0.3) {
         v *= (float)(1.0 - Math.min(0.45, (-vy - 0.3) * 0.8));
         if (vy < -0.55) {
            this.bounceVy = Math.min(0.28, -vy * 0.22);
         }

         absV = Math.abs(v);
      }

      double flat = Math.sqrt((this.getX() - beforeX) * (this.getX() - beforeX) + (this.getZ() - beforeZ) * (this.getZ() - beforeZ));
      if (grounded && flat > 0.03) {
         double raw = Mth.clamp((this.getY() - beforeY) / flat, -0.6, 0.6);
         this.slopeSmooth = this.slopeSmooth + (raw - this.slopeSmooth) * 0.12;
      } else {
         this.slopeSmooth *= 0.9;
      }

      if (this.horizontalCollision) {
         double moved = Math.sqrt((this.getX() - beforeX) * (this.getX() - beforeX) + (this.getZ() - beforeZ) * (this.getZ() - beforeZ));
         if (absV > 1.5F && moved < absV * 0.4) {
            level.playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.7F, 0.6F, false);
         }

         v = (v < 0.0F ? -1.0F : 1.0F) * (float)Math.min(absV * 0.5, moved);
      }

      this.speed = v;
      this.bodyTick(v, (v - vBefore) * 400.0);
   }

   private void updateVisuals() {
      VehicleEntity.Spec spec = this.spec();
      double dx = this.getX() - this.xo;
      double dz = this.getZ() - this.zo;
      float yawRad = this.getYRot() * 0.017453292F;
      float signed = (float)(dx * -Mth.sin(yawRad) + dz * Mth.cos(yawRad));
      this.visualSpeed = signed;
      if (!this.isControlledByLocalInstance()) {
         this.yawDelta = Mth.wrapDegrees(this.getYRot() - this.yRotO);
      }

      this.wheelRotO = this.wheelRot;
      this.wheelRot = this.wheelRot + Mth.clamp(signed / spec.wheelRadius(), -2.2F, 2.2F);
      this.airPitchO = this.airPitch;
      VehicleBody.Geometry geo = this.geometry();
      if (geo != null && !this.isCarried()) {
         this.airPitch = this.getXRot();
         if (this.airPitch - this.airPitchO > 180.0F) {
            this.airPitchO += 360.0F;
         } else if (this.airPitch - this.airPitchO < -180.0F) {
            this.airPitchO -= 360.0F;
         }

         this.pivotXO = this.pivotX;
         this.pivotYO = this.pivotY;
         this.airBlend = this.airBlend + ((this.onGround() ? 0.0F : 1.0F) - this.airBlend) * 0.35F;
         double t = Mth.clamp(Math.abs(this.airPitch) / 4.0, 0.0, 1.0);
         double groundX = Mth.lerp(t, (geo.xFront() + geo.xRear()) * 0.5, this.airPitch >= 0.0F ? geo.xFront() : geo.xRear());
         this.pivotX = (float)Mth.lerp(this.airBlend, groundX, geo.xCog());
         this.pivotY = (float)Mth.lerp(this.airBlend, 0.0, geo.cogHeight());
      } else {
         this.airPitch = 0.0F;
      }

      this.tickRollAngle();
      this.leanO = this.lean;
      float target;
      if (this.isVehicle()) {
         target = Mth.clamp(-this.yawDelta * Math.min(1.0F, Math.abs(signed) * 1.2F) * spec.leanGain(), -spec.maxLean(), spec.maxLean());
      } else {
         target = Math.abs(signed) < 0.02F ? spec.parkedLean() : 0.0F;
      }

      this.lean = this.lean + (target - this.lean) * 0.25F;
      this.steerO = this.steer;
      float steerTarget = this.isVehicle() ? Mth.clamp(this.yawDelta * spec.steerGain(), -spec.maxSteerVisual(), spec.maxSteerVisual()) : 0.0F;
      this.steer = this.steer + (steerTarget - this.steer) * 0.4F;
   }

   public float getVisualSpeed() {
      return this.visualSpeed;
   }

   public float getYawDelta() {
      return this.yawDelta;
   }

   public float getWheelRot(float partialTick) {
      return Mth.lerp(partialTick, this.wheelRotO, this.wheelRot);
   }

   public float getAirPitch(float partialTick) {
      return Mth.lerp(partialTick, this.airPitchO, this.airPitch);
   }

   public float getPivotX(float partialTick) {
      return Mth.lerp(partialTick, this.pivotXO, this.pivotX);
   }

   public float getPivotY(float partialTick) {
      return Mth.lerp(partialTick, this.pivotYO, this.pivotY);
   }

   private void fallCheck() {
      double dy = this.getY() - this.yo;
      if (dy < this.fallPeak) {
         this.fallPeak = dy;
      }

      if (dy > -0.03) {
         double impact = -this.fallPeak;
         this.fallPeak = 0.0;
         if (impact > 0.4) {
            this.landed(impact);
         }
      }
   }

   private void landed(double impact) {
      if (this.level() instanceof ServerLevel sl) {
         double metersPerSecond = impact * 20.0;
         double fallHeight = metersPerSecond * metersPerSecond / 30.0;
         boolean twoWheels = this instanceof MotorcycleEntity || this instanceof BicycleEntity;
         float damage = (float)(twoWheels ? fallHeight - 3.0 : (fallHeight - 4.0) * 0.6);
         if (damage >= 1.0F) {
            for (Entity p : this.getPassengers()) {
               if (p instanceof LivingEntity living) {
                  living.hurt(this.damageSources().fall(), damage);
               }
            }
         }

         sl.playSound(
            null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, (float)Math.min(1.2, 0.3 + impact * 0.8), 0.7F
         );
         sl.sendParticles(
            ParticleTypes.POOF, this.getX(), this.getY() + 0.2, this.getZ(), (int)Math.min(30.0, metersPerSecond * 1.5), 0.8, 0.2, 0.8, 0.04
         );
      }
   }

   public float getLean(float partialTick) {
      return Mth.lerp(partialTick, this.leanO, this.lean);
   }

   public float getSteer(float partialTick) {
      return Mth.lerp(partialTick, this.steerO, this.steer);
   }

   public boolean isParked() {
      return !this.isVehicle() && Math.abs(this.visualSpeed) < 0.02F;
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

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(LIGHT, tag.getBoolean("Light"));
      this.entityData.set(SKIN, Math.max(0, Math.min(this.skinCount() - 1, tag.getInt("Skin"))));
      this.entityData.set(SIREN, tag.getBoolean("Siren"));
      VehiclePaint.read(this, tag);
      String url = RadioStations.cleanUrl(tag.getString("RadioUrl"));
      this.entityData.set(RADIO_URL, url == null ? "" : url);
      this.entityData.set(RADIO_NAME, url == null ? "" : RadioStations.cleanName(tag.getString("RadioName")));
      this.entityData.set(RADIO_ON, url != null && tag.getBoolean("RadioOn"));
      this.entityData.set(RADIO_VOLUME, tag.contains("RadioVolume") ? RadioStations.clampVolume(tag.getInt("RadioVolume")) : 70);
      VehicleStorage.load(this.storage, tag);
      this.entityData.set(ROLL_SIDE, Mth.clamp(tag.getInt("RollSide"), -2, 2));
      this.entityData.set(FUEL, tag.contains("Fuel") ? tag.getInt("Fuel") : -1);
      this.entityData.set(WHEEL_HP, tag.contains("WheelHp") ? clampHp(tag.getInt("WheelHp")) : 100);
      this.entityData.set(BUMPER_HP, tag.contains("BumperHp") ? clampHp(tag.getInt("BumperHp")) : 100);
      this.entityData.set(ENGINE_HP, tag.contains("EngineHp") ? clampHp(tag.getInt("EngineHp")) : 100);
      this.entityData.set(PAINT_HP, tag.contains("PaintHp") ? clampHp(tag.getInt("PaintHp")) : 100);
      this.rollAngle = this.rollAngleO = ((Integer)this.entityData.get(ROLL_SIDE)).intValue() * 90.0F;
      if (tag.hasUUID("CarrierUuid")) {
         this.carrierUuid = tag.getUUID("CarrierUuid");
         this.entityData.set(CARRIER, -2);
         this.entityData.set(CARRY_SLOT, tag.getInt("CarrySlot"));
         this.entityData.set(CARRY_PROG, tag.getFloat("CarryProg"));
         this.carryWait = 0;
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putBoolean("Light", this.isLightOn());
      tag.putInt("Skin", this.getSkin());
      tag.putBoolean("Siren", this.isSirenOn());
      VehiclePaint.write(this, tag);
      tag.putString("RadioUrl", this.getRadioUrl());
      tag.putString("RadioName", this.getRadioName());
      tag.putBoolean("RadioOn", this.isRadioOn());
      tag.putInt("RadioVolume", this.getRadioVolume());
      VehicleStorage.save(this.storage, tag);
      tag.putInt("RollSide", (Integer)this.entityData.get(ROLL_SIDE));
      tag.putInt("Fuel", (Integer)this.entityData.get(FUEL));
      tag.putInt("WheelHp", (Integer)this.entityData.get(WHEEL_HP));
      tag.putInt("BumperHp", (Integer)this.entityData.get(BUMPER_HP));
      tag.putInt("EngineHp", (Integer)this.entityData.get(ENGINE_HP));
      tag.putInt("PaintHp", (Integer)this.entityData.get(PAINT_HP));
      if (this.isCarried() && this.carrierUuid != null) {
         tag.putUUID("CarrierUuid", this.carrierUuid);
         tag.putInt("CarrySlot", this.getCarrySlot());
         tag.putFloat("CarryProg", this.getCarryProg());
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }

   public record Spec(
      float maxSpeed,
      float reverseSpeed,
      float acceleration,
      float maxTurn,
      float lateralGrip,
      float coastDrag,
      float wheelRadius,
      float maxLean,
      float leanGain,
      float parkedLean,
      float steerGain,
      float maxSteerVisual,
      double[] stepLifts,
      float dismountDistance,
      float lookLimit,
      float fovBoost,
      float pitchLow,
      float pitchHigh
   ) {
   }
}
