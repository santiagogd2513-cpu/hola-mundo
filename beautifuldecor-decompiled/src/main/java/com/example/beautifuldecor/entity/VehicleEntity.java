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
   private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> CARRIER = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> CARRY_SLOT = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Float> CARRY_PROG = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Float> CRASH_CAP = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Integer> CRASH_SEQ = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> ROLL_SIDE = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Boolean> SIREN = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Integer> PAINT_BODY = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_HANDLE = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_RIM = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<String> PAINT_EXTRA = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<String> RADIO_URL = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<String> RADIO_NAME = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<Boolean> RADIO_ON = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Integer> RADIO_VOLUME = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> WHEEL_HP = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> BUMPER_HP = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> ENGINE_HP = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_HP = SynchedEntityData.m_135353_(VehicleEntity.class, EntityDataSerializers.f_135028_);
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
   private Vec3 lastRiddenVelocity = Vec3.f_82478_;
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
      this.f_19811_ = true;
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
      return Component.m_237115_("container.beautifuldecor.storage." + this.paintKind().texture());
   }

   public void m_142687_(RemovalReason reason) {
      VehicleLights.clear(this);
      if (reason.m_146965_()) {
         VehicleStorage.drop(this, this.storage);
      }

      super.m_142687_(reason);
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
      return this.skinHasSiren(this.getSkin());
   }

   public boolean skinHasSiren(int skin) {
      return this.policeSkin() >= 0 && skin == this.policeSkin();
   }

   @Override
   public boolean isSirenOn() {
      return this.hasSiren() && (Boolean)this.f_19804_.m_135370_(SIREN);
   }

   public void toggleSiren(ServerPlayer player) {
      if (this.hasSiren()) {
         boolean on = !this.isSirenOn();
         this.f_19804_.m_135381_(SIREN, on);
         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.6F, on ? 1.3F : 0.8F);
         player.m_5661_(Component.m_237115_(on ? "hud.beautifuldecor.siren_on" : "hud.beautifuldecor.siren_off"), true);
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
      return (Integer)this.f_19804_.m_135370_(WHEEL_HP);
   }

   public int getBumperHp() {
      return (Integer)this.f_19804_.m_135370_(BUMPER_HP);
   }

   public int getEngineHp() {
      return (Integer)this.f_19804_.m_135370_(ENGINE_HP);
   }

   public int getPaintHp() {
      return (Integer)this.f_19804_.m_135370_(PAINT_HP);
   }

   private static int clampHp(int v) {
      return Math.max(0, Math.min(100, v));
   }

   public void setWheelHp(int v) {
      this.f_19804_.m_135381_(WHEEL_HP, clampHp(v));
   }

   public void setBumperHp(int v) {
      this.f_19804_.m_135381_(BUMPER_HP, clampHp(v));
   }

   public void setEngineHp(int v) {
      this.f_19804_.m_135381_(ENGINE_HP, clampHp(v));
   }

   public void setPaintHp(int v) {
      this.f_19804_.m_135381_(PAINT_HP, clampHp(v));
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
      float sev = Mth.m_14036_((preSpeed - cap) / top, 0.0F, 1.0F);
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

   public boolean m_7310_(Entity passenger) {
      return !this.isRolled() && this.m_20197_().size() < this.seatCount();
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(LIGHT, Boolean.FALSE);
      this.f_19804_.m_135372_(SKIN, 0);
      this.f_19804_.m_135372_(SIREN, Boolean.FALSE);
      this.f_19804_.m_135372_(CARGO, 0);
      this.f_19804_.m_135372_(CARRIER, -1);
      this.f_19804_.m_135372_(ROLL_SIDE, 0);
      this.f_19804_.m_135372_(CRASH_CAP, 0.0F);
      this.f_19804_.m_135372_(FUEL, -1);
      this.f_19804_.m_135372_(CRASH_SEQ, 0);
      this.f_19804_.m_135372_(CARRY_SLOT, 0);
      this.f_19804_.m_135372_(CARRY_PROG, 0.0F);
      this.f_19804_.m_135372_(PAINT_BODY, -1);
      this.f_19804_.m_135372_(PAINT_HANDLE, -1);
      this.f_19804_.m_135372_(PAINT_RIM, -1);
      this.f_19804_.m_135372_(PAINT_EXTRA, "");
      this.f_19804_.m_135372_(RADIO_URL, "");
      this.f_19804_.m_135372_(RADIO_NAME, "");
      this.f_19804_.m_135372_(RADIO_ON, Boolean.FALSE);
      this.f_19804_.m_135372_(RADIO_VOLUME, 70);
      this.f_19804_.m_135372_(WHEEL_HP, 100);
      this.f_19804_.m_135372_(BUMPER_HP, 100);
      this.f_19804_.m_135372_(ENGINE_HP, 100);
      this.f_19804_.m_135372_(PAINT_HP, 100);
   }

   public String getRadioUrl() {
      return (String)this.f_19804_.m_135370_(RADIO_URL);
   }

   public String getRadioName() {
      return (String)this.f_19804_.m_135370_(RADIO_NAME);
   }

   public boolean isRadioOn() {
      return (Boolean)this.f_19804_.m_135370_(RADIO_ON);
   }

   public int getRadioVolume() {
      return (Integer)this.f_19804_.m_135370_(RADIO_VOLUME);
   }

   public boolean radioShouldPlay() {
      return !this.m_213877_() && this.isRadioOn() && !this.getRadioUrl().isEmpty() && this.m_20160_();
   }

   public void setRadioStation(String url, String name) {
      this.f_19804_.m_135381_(RADIO_URL, url);
      this.f_19804_.m_135381_(RADIO_NAME, name);
      this.f_19804_.m_135381_(RADIO_ON, Boolean.TRUE);
   }

   public void setRadioOn(boolean on) {
      this.f_19804_.m_135381_(RADIO_ON, on && !this.getRadioUrl().isEmpty());
   }

   public void setRadioVolume(int volume) {
      this.f_19804_.m_135381_(RADIO_VOLUME, RadioStations.clampVolume(volume));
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

   public boolean isLightOn() {
      return (Boolean)this.f_19804_.m_135370_(LIGHT);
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
      double yaw = this.m_146908_() * 0.017453292F;
      Vec3 eye = player.m_146892_();
      Vec3 look = player.m_20252_(1.0F);
      int best = -1;
      double bestT = 1.0E9;

      for (double[] b : this.cabButtons()) {
         double px = this.m_20185_() - Mth.m_14031_((float)yaw) * b[2] + Mth.m_14089_((float)yaw) * b[0];
         double py = this.m_20186_() + b[1];
         double pz = this.m_20189_() + Mth.m_14089_((float)yaw) * b[2] + Mth.m_14031_((float)yaw) * b[0];
         double t = (px - eye.f_82479_) * look.f_82479_ + (py - eye.f_82480_) * look.f_82480_ + (pz - eye.f_82481_) * look.f_82481_;
         if (!(t < 0.05) && !(t > 3.0)) {
            double cx = eye.f_82479_ + look.f_82479_ * t - px;
            double cy = eye.f_82480_ + look.f_82480_ * t - py;
            double cz = eye.f_82481_ + look.f_82481_ * t - pz;
            if (((int)b[4] != 3 || this.hasSiren()) && cx * cx + cy * cy + cz * cz < b[3] * b[3] && t < bestT) {
               bestT = t;
               best = (int)b[4];
            }
         }
      }

      return best;
   }

   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      if (this.fuelSpec() != null && player.m_21120_(hand).m_41720_() instanceof HoseItem) {
         return HoseItem.onTarget(player, hand, player.m_21120_(hand), this);
      } else if (this.fuelSpec() != null && player.m_21120_(hand).m_41720_() instanceof PumpNozzleItem) {
         return PumpNozzleItem.onTarget(player, hand, player.m_21120_(hand), this);
      } else if (player.m_20202_() == this && hand == InteractionHand.MAIN_HAND && !player.m_36341_()) {
         int action = this.buttonUnderCrosshair(player);
         if (action < 0) {
            return InteractionResult.PASS;
         } else {
            if (this.m_9236_().f_46443_) {
               if (action == 2) {
                  DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VehicleRadioScreen.tryOpen(Minecraft.m_91087_()));
               }
            } else if (player instanceof ServerPlayer sp && this.m_6688_() == player) {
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

            return InteractionResult.m_19078_(this.m_9236_().f_46443_);
         }
      } else if (this.isRolled()) {
         if (!this.m_9236_().f_46443_) {
            if (player.m_36341_()) {
               this.rightUp();
            } else if (player instanceof ServerPlayer spx) {
               spx.m_5661_(Component.m_237115_("hud.beautifuldecor.rolled_hint"), true);
            }
         }

         return InteractionResult.m_19078_(this.m_9236_().f_46443_);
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
         SoundEvent start = this.getStartSound();
         if (start != null && this.m_6688_() == player) {
            this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), start, SoundSource.NEUTRAL, 1.0F, 1.0F);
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

   @Nullable
   public LivingEntity m_6688_() {
      return this.m_146895_() instanceof LivingEntity living ? living : null;
   }

   public Vec3 m_7688_(LivingEntity passenger) {
      float yawRad = this.m_146908_() * 0.017453292F;
      double leftX = Mth.m_14089_(yawRad);
      double leftZ = Mth.m_14031_(yawRad);
      double distance = this.spec().dismountDistance();

      for (double side : new double[]{distance, -distance}) {
         for (double up : new double[]{0.0, 1.0}) {
            Vec3 target = new Vec3(this.m_20185_() + leftX * side, this.m_20186_() + up, this.m_20189_() + leftZ * side);
            AABB box = passenger.m_20191_().m_82383_(target.m_82546_(passenger.m_20182_()));
            if (this.m_9236_().m_45756_(passenger, box)) {
               return target;
            }
         }
      }

      return super.m_7688_(passenger);
   }

   public void toggleLight(ServerPlayer player) {
      boolean on = !this.isLightOn();
      this.f_19804_.m_135381_(LIGHT, on);
      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.6F, on ? 1.2F : 0.9F);
      player.m_5661_(Component.m_237115_(on ? "hud.beautifuldecor.motorcycle_light_on" : "hud.beautifuldecor.motorcycle_light_off"), true);
   }

   public void honk() {
      long now = this.m_9236_().m_46467_();
      if (now - this.lastHonkTick >= 8L) {
         this.lastHonkTick = now;
         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), this.getHornSound(), SoundSource.NEUTRAL, this.hornVolume(), 1.0F);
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

   public void m_6478_(MoverType type, Vec3 delta) {
      VehicleHull.Spec h = this.activeHull();
      if (h == null) {
         super.m_6478_(type, delta);
      } else {
         VehicleHull.refresh(this, h);
         super.m_6478_(type, delta);
         VehicleHull.fixPosition(this, h);
      }
   }

   public void m_8119_() {
      super.m_8119_();
      this.syncCargo();
      if (this.isCarried()) {
         this.carriedTick();
      } else {
         this.tickLerp();
         VehicleLights.update(this, this.isLightOn(), false);
         if (this.m_6109_()) {
            this.driveTick();
         } else if (this.m_9236_().f_46443_ || this.m_20160_()) {
            this.m_20256_(Vec3.f_82478_);
            if (!this.m_9236_().f_46443_) {
               this.lastRiddenVelocity = new Vec3(this.m_20185_() - this.f_19854_, 0.0, this.m_20189_() - this.f_19856_);
               this.wasRidden = true;
            }
         } else if (this.craneHold) {
            this.m_20256_(Vec3.f_82478_);
         } else {
            this.freeTick();
         }

         this.updateVisuals();
         this.refreshHull();
         if (!this.m_9236_().f_46443_) {
            this.fallCheck();
            VehicleImpact.tick(this, this.impactProfile(), this.m_6688_());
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
      return (Integer)this.f_19804_.m_135370_(FUEL);
   }

   @Override
   public void setFuelRaw(int mb) {
      this.f_19804_.m_135381_(FUEL, mb);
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
      if (!this.isCarried() && this.m_6688_() != null && this.m_9236_() instanceof ServerLevel sl) {
         Vec3 var5 = new Vec3(this.m_20185_() - this.f_19854_, 0.0, this.m_20189_() - this.f_19856_);
         double cap = VehicleCrash.process(
            sl, this, VehicleCrash.boxes(this), var5, this.totalMassKg(), this.m_20096_() ? VehicleCrash.Mode.GROUND : VehicleCrash.Mode.STRICT, 5.0
         );
         if (cap >= 0.0) {
            this.f_19804_.m_135381_(CRASH_CAP, (float)cap);
            this.f_19804_.m_135381_(CRASH_SEQ, (Integer)this.f_19804_.m_135370_(CRASH_SEQ) + 1);
            this.applyCrashDamage(this.speed, (float)cap);
         }
      }
   }

   private void applyCrashCap() {
      int seq = (Integer)this.f_19804_.m_135370_(CRASH_SEQ);
      if (this.crashSeen == -2147483648) {
         this.crashSeen = seq;
      } else if (seq != this.crashSeen) {
         this.crashSeen = seq;
         this.speed = (float)VehicleCrash.capSpeed(this.speed, ((Float)this.f_19804_.m_135370_(CRASH_CAP)).floatValue());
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
         this.m_146926_(this.m_146909_() + (float)Mth.m_14175_(this.lerpXRot - this.m_146909_()) / this.lerpSteps);
         this.lerpSteps--;
         this.m_6034_(x, y, z);
         this.m_19915_(this.m_146908_(), this.m_146909_());
      }
   }

   public void m_6453_(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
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
      return (Integer)this.f_19804_.m_135370_(CARRIER) != -1;
   }

   public int getCarrierId() {
      return (Integer)this.f_19804_.m_135370_(CARRIER);
   }

   public int getCarrySlot() {
      return (Integer)this.f_19804_.m_135370_(CARRY_SLOT);
   }

   public float getCarryProg() {
      return (Float)this.f_19804_.m_135370_(CARRY_PROG);
   }

   public void setCarryProg(float prog) {
      this.f_19804_.m_135381_(CARRY_PROG, prog);
   }

   public void attachTo(TrailerEntity trailer, int slot, float prog) {
      this.f_19804_.m_135381_(CARRIER, trailer.m_19879_());
      this.f_19804_.m_135381_(CARRY_SLOT, slot);
      this.f_19804_.m_135381_(CARRY_PROG, prog);
      this.carrierUuid = trailer.m_20148_();
      this.carryDir = 1;
      this.carryWait = 0;
      this.body.reset();
      this.m_146926_(0.0F);
      this.m_20256_(Vec3.f_82478_);
      this.speed = 0.0F;
   }

   public void detach() {
      this.f_19804_.m_135381_(CARRIER, -1);
      this.carrierUuid = null;
      this.carryDir = 0;
      this.m_20256_(Vec3.f_82478_);
      this.speed = 0.0F;
   }

   private void carriedTick() {
      int id = (Integer)this.f_19804_.m_135370_(CARRIER);
      if (id >= 0) {
         if (this.m_9236_().m_6815_(id) instanceof TrailerEntity t && !t.m_213877_()) {
            t.registerCarried(this);
         } else if (!this.m_9236_().f_46443_) {
            this.detach();
            return;
         }
      } else if (!this.m_9236_().f_46443_ && this.m_9236_() instanceof ServerLevel sl) {
         if ((this.carrierUuid == null ? null : sl.m_8791_(this.carrierUuid)) instanceof TrailerEntity t && !t.m_213877_()) {
            this.f_19804_.m_135381_(CARRIER, t.m_19879_());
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
      Vec3 motion = this.m_20184_();
      if (this.wasRidden) {
         this.wasRidden = false;
         motion = this.lastRiddenVelocity.m_82490_(0.9);
      }

      boolean grounded = this.m_20096_();
      boolean rolled = this.isRolled();
      double friction = grounded ? (rolled ? 0.93 : 0.82) : 0.99;
      double vx = motion.f_82479_ * friction;
      double vz = motion.f_82481_ * friction;
      if (Math.abs(vx) < 0.004) {
         vx = 0.0;
      }

      if (Math.abs(vz) < 0.004) {
         vz = 0.0;
      }

      double vy = grounded ? -0.04 : (motion.f_82480_ - 0.0375) * 0.99;
      this.m_20334_(vx, vy, vz);
      if (vx != 0.0 || vz != 0.0 || !grounded) {
         this.m_6478_(MoverType.SELF, this.m_20184_());
      }

      if (!rolled && (vx != 0.0 || vz != 0.0 || !this.m_20096_() || Math.abs(this.body.pitch) > 0.4 || this.f_19797_ % 20 == 0)) {
         double yawR = Math.toRadians(this.m_146908_());
         this.bodyTick(vx * -Math.sin(yawR) + vz * Math.cos(yawR), 0.0);
         if (this.slipDir != 0 && this.m_20096_()) {
            double push = 0.1 * this.slipDir;
            this.m_20256_(this.m_20184_().m_82520_(-Math.sin(yawR) * push * 0.5, 0.0, Math.cos(yawR) * push * 0.5));
         }
      }

      if (rolled && grounded && vx * vx + vz * vz > 0.01 && this.m_9236_() instanceof ServerLevel sl) {
         if (this.f_19797_ % 2 == 0) {
            sl.m_8767_(ParticleTypes.f_123797_, this.m_20185_(), this.m_20186_() + 0.1, this.m_20189_(), 4, 0.8, 0.1, 0.8, 0.15);
         }

         if (this.f_19797_ % 5 == 0) {
            sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 0.35F, 0.5F);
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
      Level level = this.m_9236_();
      int bx = Mth.m_14107_(x);
      int bz = Mth.m_14107_(z);
      int top = Mth.m_14107_(y + 1.2);
      MutableBlockPos pos = new MutableBlockPos();

      for (int by = top; by >= top - 8; by--) {
         pos.m_122178_(bx, by, bz);
         if (!level.m_46805_(pos)) {
            return 0.0;
         }

         VoxelShape shape = level.m_8055_(pos).m_60812_(level, pos);
         if (!shape.m_83281_()) {
            return Mth.m_14008_(by + shape.m_83297_(Axis.Y) - y, -6.0, 1.2);
         }
      }

      return -6.0;
   }

   private void sampleBody(VehicleBody.Geometry g) {
      double yaw = Math.toRadians(this.m_146908_());
      double fx = -Math.sin(yaw);
      double fz = Math.cos(yaw);
      int n = this.sampleXs.length;

      for (int i = 0; i < n; i++) {
         double x = g.xRear() - 0.3 + (g.wheelbase() + 0.6) * i / (n - 1);
         this.sampleXs[i] = x;
         this.sampleHs[i] = this.groundRel(this.m_20185_() + fx * x, this.m_20189_() + fz * x, this.m_20186_());
      }
   }

   private double crossSlopeDeg(VehicleBody.Geometry g) {
      double yaw = Math.toRadians(this.m_146908_());
      double fx = -Math.sin(yaw);
      double fz = Math.cos(yaw);
      double lx = Math.cos(yaw);
      double lz = Math.sin(yaw);
      double cx = this.m_20185_() + fx * g.xCog();
      double cz = this.m_20189_() + fz * g.xCog();
      double half = g.track() * 0.5;
      double left = this.groundRel(cx + lx * half, cz + lz * half, this.m_20186_());
      double right = this.groundRel(cx - lx * half, cz - lz * half, this.m_20186_());
      return !(left <= -5.9) && !(right <= -5.9) ? Math.toDegrees(Math.atan2(right - left, g.track())) : 0.0;
   }

   private void bodyTick(double forwardBt, double accelMs2) {
      VehicleBody.Geometry g = this.geometry();
      if (g != null && !this.isRolled() && !this.isCarried()) {
         this.body.pitch = this.m_146909_();
         this.sampleBody(g);
         double vy = this.m_20186_() - this.f_19855_;
         VehicleBody.step(this.body, g, this.sampleXs, this.sampleHs, this.m_20096_(), forwardBt, vy, accelMs2);
         this.slipDir = this.body.slip;
         this.m_146926_((float)this.body.pitch);
      }
   }

   public boolean isRolled() {
      return (Integer)this.f_19804_.m_135370_(ROLL_SIDE) != 0;
   }

   public float getRollOver(float partialTick) {
      return Mth.m_14179_(partialTick, this.rollAngleO, this.rollAngle);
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
         boolean driven = this.m_6688_() != null;
         float absV = Math.abs(this.visualSpeed);
         double lateral = absV * Math.toRadians(Math.abs(this.yawDelta));
         this.lateralEma = this.lateralEma + (lateral - this.lateralEma) * 0.5;
         boolean tip = driven && this.m_20096_() && absV > 0.25F && this.lateralEma > this.spec().lateralGrip() * limit;
         this.tipTicks = tip ? this.tipTicks + 1 : Math.max(0, this.tipTicks - 1);
         float drop = this.prevAbsSpeed - absV;
         boolean crash = driven && this.prevAbsSpeed > 1.0F && drop > 0.9F && Math.abs(this.yawDelta) > 1.5F;
         this.prevAbsSpeed = absV;
         VehicleBody.Geometry geo = this.geometry();
         if (geo != null && geo.wheels() > 2 && this.m_20096_() && this.f_19797_ % 3 == 0) {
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
         float pitch = this.m_146909_();
         if (!this.m_20096_() || !(Math.abs(pitch) > 62.0F)) {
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
         this.f_19804_.m_135381_(ROLL_SIDE, side);
         this.body.reset();
         this.m_146926_(0.0F);
         side = Integer.signum(side);
         float yawRad = this.m_146908_() * 0.017453292F;
         double speedNow = this.visualSpeed;
         Vec3 slide = new Vec3(-Mth.m_14031_(yawRad) * speedNow, 0.0, Mth.m_14089_(yawRad) * speedNow);
         this.lastRiddenVelocity = slide;
         this.wasRidden = true;
         this.speed = 0.0F;
         double mps = Math.abs(speedNow) * 20.0;
         float damage = (float)Math.max(0.0, Math.min(20.0, (mps - 6.0) * 0.45));
         Vec3 side3 = new Vec3(Mth.m_14089_(yawRad), 0.0, Mth.m_14031_(yawRad)).m_82490_(side * 0.35);

         for (Entity passenger : new ArrayList(this.m_20197_())) {
            passenger.m_8127_();
            passenger.m_20256_(slide.m_82490_(0.8).m_82549_(side3).m_82520_(0.0, 0.3, 0.0));
            passenger.f_19864_ = true;
            if (damage > 0.0F) {
               passenger.m_6469_(this.m_9236_().m_269111_().m_269515_(), damage);
            }
         }

         if (this.m_9236_() instanceof ServerLevel sl) {
            sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 1.2F, 0.5F);
            sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11983_, SoundSource.NEUTRAL, 0.8F, 0.7F);
            sl.m_8767_(ParticleTypes.f_123759_, this.m_20185_(), this.m_20186_() + 0.5, this.m_20189_(), (int)Math.min(40.0, 8.0 + mps), 1.0, 0.3, 1.0, 0.05);
         }

         this.onRolledOver();
      }
   }

   protected void onRolledOver() {
   }

   public void rightUp() {
      if (this.isRolled()) {
         this.f_19804_.m_135381_(ROLL_SIDE, 0);
         this.body.reset();
         this.m_146926_(0.0F);
         this.m_20256_(Vec3.f_82478_);
         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11671_, SoundSource.NEUTRAL, 0.8F, 0.6F);
      }
   }

   private void tickRollAngle() {
      this.rollAngleO = this.rollAngle;
      float goal = ((Integer)this.f_19804_.m_135370_(ROLL_SIDE)).intValue() * 90.0F;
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

   protected VehiclePhysics.Params physics() {
      return new VehiclePhysics.Params(
         1500.0, 120000.0, 3.0, 7.5, 3.5, 0.8, 0.015, 0.9, this.spec().maxSpeed() * this.damageSpeedFactor() * 20.0, this.spec().reverseSpeed() * 20.0
      );
   }

   public double totalMassKg() {
      return this.physics().massKg() + 80.0 * this.m_20197_().size() + ((Integer)this.f_19804_.m_135370_(CARGO)).intValue();
   }

   private void driveTick() {
      VehicleEntity.Spec spec = this.spec();
      float maxSpeed = spec.maxSpeed() * this.damageSpeedFactor();
      float reverseSpeed = spec.reverseSpeed();
      Level level = this.m_9236_();
      boolean grounded = this.m_20096_();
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
         boolean cloudySide = level.m_5776_() ? WeatherState.isCloudyClient() : WeatherState.server(level).cloudy();
         int hailSide = level.m_5776_() ? WeatherState.hailLevelClient() : WeatherState.server(level).hailLevel();
         double grip = WeatherState.grip(level, cloudySide, hailSide);
         v = (float)VehiclePhysics.step(this.physics(), v, this.totalMassKg(), slope, drive, braking, this.inBrake, grip);
      } else {
         v *= 0.999F;
      }

      v = Mth.m_14036_(v, -reverseSpeed, maxSpeed * 1.6F);
      float vBefore = this.speed;
      if (this.slipDir != 0 && grounded) {
         v = this.slipDir > 0 ? Math.max(v, 0.1F) : Math.min(v, -0.1F);
      }

      float yawRad0 = this.m_146908_() * 0.017453292F;
      double hx = -Mth.m_14031_(yawRad0);
      double hz = Mth.m_14089_(yawRad0);
      if (v > 0.9F) {
         double look = 10.0 + v * 4.0;
         BlockPos ahead = new BlockPos(Mth.m_14107_(this.m_20185_() + hx * look), Mth.m_14107_(this.m_20186_()), Mth.m_14107_(this.m_20189_() + hz * look));
         if (!level.m_46805_(ahead)) {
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

      this.m_146922_(this.m_146908_() + turn);
      this.yawDelta = turn;
      float yawRad = this.m_146908_() * 0.017453292F;
      hx = -Mth.m_14031_(yawRad);
      hz = Mth.m_14089_(yawRad);
      double dx = hx * v;
      double dz = hz * v;
      double vy = grounded ? -0.04 : (bounce > 0.0 ? bounce : (this.m_20184_().f_82480_ - 0.0375) * 0.99);
      double lift = 0.0;
      if (grounded && absV > 0.01F) {
         AABB swept = this.m_20191_().m_82363_(dx, 0.0, dz);
         if (!level.m_45756_(this, swept)) {
            for (double h : spec.stepLifts()) {
               if (level.m_45756_(this, swept.m_82386_(0.0, h, 0.0))) {
                  lift = h;
                  break;
               }
            }
         }
      }

      double beforeX = this.m_20185_();
      double beforeZ = this.m_20189_();
      double beforeY = this.m_20186_();
      this.m_20334_(dx, vy, dz);
      this.m_6478_(MoverType.SELF, new Vec3(dx, lift > 0.0 ? lift : vy, dz));
      if (!grounded && this.m_20096_() && vy < -0.3) {
         v *= (float)(1.0 - Math.min(0.45, (-vy - 0.3) * 0.8));
         if (vy < -0.55) {
            this.bounceVy = Math.min(0.28, -vy * 0.22);
         }

         absV = Math.abs(v);
      }

      double flat = Math.sqrt((this.m_20185_() - beforeX) * (this.m_20185_() - beforeX) + (this.m_20189_() - beforeZ) * (this.m_20189_() - beforeZ));
      if (grounded && flat > 0.03) {
         double raw = Mth.m_14008_((this.m_20186_() - beforeY) / flat, -0.6, 0.6);
         this.slopeSmooth = this.slopeSmooth + (raw - this.slopeSmooth) * 0.12;
      } else {
         this.slopeSmooth *= 0.9;
      }

      if (this.f_19862_) {
         double moved = Math.sqrt((this.m_20185_() - beforeX) * (this.m_20185_() - beforeX) + (this.m_20189_() - beforeZ) * (this.m_20189_() - beforeZ));
         if (absV > 1.5F && moved < absV * 0.4) {
            level.m_7785_(this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 0.7F, 0.6F, false);
         }

         v = (v < 0.0F ? -1.0F : 1.0F) * (float)Math.min(absV * 0.5, moved);
      }

      this.speed = v;
      this.bodyTick(v, (v - vBefore) * 400.0);
   }

   private void updateVisuals() {
      VehicleEntity.Spec spec = this.spec();
      double dx = this.m_20185_() - this.f_19854_;
      double dz = this.m_20189_() - this.f_19856_;
      float yawRad = this.m_146908_() * 0.017453292F;
      float signed = (float)(dx * -Mth.m_14031_(yawRad) + dz * Mth.m_14089_(yawRad));
      this.visualSpeed = signed;
      if (!this.m_6109_()) {
         this.yawDelta = Mth.m_14177_(this.m_146908_() - this.f_19859_);
      }

      this.wheelRotO = this.wheelRot;
      this.wheelRot = this.wheelRot + Mth.m_14036_(signed / spec.wheelRadius(), -2.2F, 2.2F);
      this.airPitchO = this.airPitch;
      VehicleBody.Geometry geo = this.geometry();
      if (geo != null && !this.isCarried()) {
         this.airPitch = this.m_146909_();
         if (this.airPitch - this.airPitchO > 180.0F) {
            this.airPitchO += 360.0F;
         } else if (this.airPitch - this.airPitchO < -180.0F) {
            this.airPitchO -= 360.0F;
         }

         this.pivotXO = this.pivotX;
         this.pivotYO = this.pivotY;
         this.airBlend = this.airBlend + ((this.m_20096_() ? 0.0F : 1.0F) - this.airBlend) * 0.35F;
         double t = Mth.m_14008_(Math.abs(this.airPitch) / 4.0, 0.0, 1.0);
         double groundX = Mth.m_14139_(t, (geo.xFront() + geo.xRear()) * 0.5, this.airPitch >= 0.0F ? geo.xFront() : geo.xRear());
         this.pivotX = (float)Mth.m_14139_(this.airBlend, groundX, geo.xCog());
         this.pivotY = (float)Mth.m_14139_(this.airBlend, 0.0, geo.cogHeight());
      } else {
         this.airPitch = 0.0F;
      }

      this.tickRollAngle();
      this.leanO = this.lean;
      float target;
      if (this.m_20160_()) {
         target = Mth.m_14036_(-this.yawDelta * Math.min(1.0F, Math.abs(signed) * 1.2F) * spec.leanGain(), -spec.maxLean(), spec.maxLean());
      } else {
         target = Math.abs(signed) < 0.02F ? spec.parkedLean() : 0.0F;
      }

      this.lean = this.lean + (target - this.lean) * 0.25F;
      this.steerO = this.steer;
      float steerTarget = this.m_20160_() ? Mth.m_14036_(this.yawDelta * spec.steerGain(), -spec.maxSteerVisual(), spec.maxSteerVisual()) : 0.0F;
      this.steer = this.steer + (steerTarget - this.steer) * 0.4F;
   }

   public float getVisualSpeed() {
      return this.visualSpeed;
   }

   public float getYawDelta() {
      return this.yawDelta;
   }

   public float getWheelRot(float partialTick) {
      return Mth.m_14179_(partialTick, this.wheelRotO, this.wheelRot);
   }

   public float getAirPitch(float partialTick) {
      return Mth.m_14179_(partialTick, this.airPitchO, this.airPitch);
   }

   public float getPivotX(float partialTick) {
      return Mth.m_14179_(partialTick, this.pivotXO, this.pivotX);
   }

   public float getPivotY(float partialTick) {
      return Mth.m_14179_(partialTick, this.pivotYO, this.pivotY);
   }

   private void fallCheck() {
      double dy = this.m_20186_() - this.f_19855_;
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
      if (this.m_9236_() instanceof ServerLevel sl) {
         double metersPerSecond = impact * 20.0;
         double fallHeight = metersPerSecond * metersPerSecond / 30.0;
         boolean twoWheels = this instanceof MotorcycleEntity || this instanceof BicycleEntity;
         float damage = (float)(twoWheels ? fallHeight - 3.0 : (fallHeight - 4.0) * 0.6);
         if (damage >= 1.0F) {
            for (Entity p : this.m_20197_()) {
               if (p instanceof LivingEntity living) {
                  living.m_6469_(this.m_269291_().m_268989_(), damage);
               }
            }
         }

         sl.m_6263_(
            null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, (float)Math.min(1.2, 0.3 + impact * 0.8), 0.7F
         );
         sl.m_8767_(
            ParticleTypes.f_123759_, this.m_20185_(), this.m_20186_() + 0.2, this.m_20189_(), (int)Math.min(30.0, metersPerSecond * 1.5), 0.8, 0.2, 0.8, 0.04
         );
      }
   }

   public float getLean(float partialTick) {
      return Mth.m_14179_(partialTick, this.leanO, this.lean);
   }

   public float getSteer(float partialTick) {
      return Mth.m_14179_(partialTick, this.steerO, this.steer);
   }

   public boolean isParked() {
      return !this.m_20160_() && Math.abs(this.visualSpeed) < 0.02F;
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

   protected void m_7378_(CompoundTag tag) {
      this.f_19804_.m_135381_(LIGHT, tag.m_128471_("Light"));
      this.f_19804_.m_135381_(SKIN, Math.max(0, Math.min(this.skinCount() - 1, tag.m_128451_("Skin"))));
      this.f_19804_.m_135381_(SIREN, tag.m_128471_("Siren"));
      VehiclePaint.read(this, tag);
      String url = RadioStations.cleanUrl(tag.m_128461_("RadioUrl"));
      this.f_19804_.m_135381_(RADIO_URL, url == null ? "" : url);
      this.f_19804_.m_135381_(RADIO_NAME, url == null ? "" : RadioStations.cleanName(tag.m_128461_("RadioName")));
      this.f_19804_.m_135381_(RADIO_ON, url != null && tag.m_128471_("RadioOn"));
      this.f_19804_.m_135381_(RADIO_VOLUME, tag.m_128441_("RadioVolume") ? RadioStations.clampVolume(tag.m_128451_("RadioVolume")) : 70);
      VehicleStorage.load(this.storage, tag);
      this.f_19804_.m_135381_(ROLL_SIDE, Mth.m_14045_(tag.m_128451_("RollSide"), -2, 2));
      this.f_19804_.m_135381_(FUEL, tag.m_128441_("Fuel") ? tag.m_128451_("Fuel") : -1);
      this.f_19804_.m_135381_(WHEEL_HP, tag.m_128441_("WheelHp") ? clampHp(tag.m_128451_("WheelHp")) : 100);
      this.f_19804_.m_135381_(BUMPER_HP, tag.m_128441_("BumperHp") ? clampHp(tag.m_128451_("BumperHp")) : 100);
      this.f_19804_.m_135381_(ENGINE_HP, tag.m_128441_("EngineHp") ? clampHp(tag.m_128451_("EngineHp")) : 100);
      this.f_19804_.m_135381_(PAINT_HP, tag.m_128441_("PaintHp") ? clampHp(tag.m_128451_("PaintHp")) : 100);
      this.rollAngle = this.rollAngleO = ((Integer)this.f_19804_.m_135370_(ROLL_SIDE)).intValue() * 90.0F;
      if (tag.m_128403_("CarrierUuid")) {
         this.carrierUuid = tag.m_128342_("CarrierUuid");
         this.f_19804_.m_135381_(CARRIER, -2);
         this.f_19804_.m_135381_(CARRY_SLOT, tag.m_128451_("CarrySlot"));
         this.f_19804_.m_135381_(CARRY_PROG, tag.m_128457_("CarryProg"));
         this.carryWait = 0;
      }
   }

   protected void m_7380_(CompoundTag tag) {
      tag.m_128379_("Light", this.isLightOn());
      tag.m_128405_("Skin", this.getSkin());
      tag.m_128379_("Siren", this.isSirenOn());
      VehiclePaint.write(this, tag);
      tag.m_128359_("RadioUrl", this.getRadioUrl());
      tag.m_128359_("RadioName", this.getRadioName());
      tag.m_128379_("RadioOn", this.isRadioOn());
      tag.m_128405_("RadioVolume", this.getRadioVolume());
      VehicleStorage.save(this.storage, tag);
      tag.m_128405_("RollSide", (Integer)this.f_19804_.m_135370_(ROLL_SIDE));
      tag.m_128405_("Fuel", (Integer)this.f_19804_.m_135370_(FUEL));
      tag.m_128405_("WheelHp", (Integer)this.f_19804_.m_135370_(WHEEL_HP));
      tag.m_128405_("BumperHp", (Integer)this.f_19804_.m_135370_(BUMPER_HP));
      tag.m_128405_("EngineHp", (Integer)this.f_19804_.m_135370_(ENGINE_HP));
      tag.m_128405_("PaintHp", (Integer)this.f_19804_.m_135370_(PAINT_HP));
      if (this.isCarried() && this.carrierUuid != null) {
         tag.m_128362_("CarrierUuid", this.carrierUuid);
         tag.m_128405_("CarrySlot", this.getCarrySlot());
         tag.m_128350_("CarryProg", this.getCarryProg());
      }
   }

   public Packet<ClientGamePacketListener> m_5654_() {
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
