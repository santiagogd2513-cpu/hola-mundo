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
   private static final EntityDataAccessor<Float> CRASH_CAP = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135029_);
   private static final EntityDataAccessor<Integer> CRASH_SEQ = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135035_);
   private static final double[] LIGHT_BUTTON = new double[]{0.5, 4.625, 21.25};
   private static final double PILOT_RAISE = 0.75;
   private static final EntityDataAccessor<Integer> PAINT_BODY = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_HANDLE = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_RIM = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<String> PAINT_EXTRA = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Boolean> GEAR_UP = SynchedEntityData.m_135353_(AirlinerEntity.class, EntityDataSerializers.f_135035_);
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
   private Vec3 lastRiddenVelocity = Vec3.f_82478_;
   private boolean wasRidden;
   private static final double[] GEAR_LEVER = new double[]{0.0, 4.875, 20.25};
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.AVIATION.get(), 64000, 45.0);
   private final SpeedChunks.Tracker chunkTracker = new SpeedChunks.Tracker();
   private int crashSeen = -2147483648;
   private boolean serverAir;
   private double serverPrevDy;
   private final SimpleContainer storage;

   public boolean isLightOn() {
      return (Boolean)this.f_19804_.m_135370_(LIGHT);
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
      this.f_19811_ = true;
      this.storage = new VehicleStorage.Box(this, 6);
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(PAINT_BODY, -1);
      this.f_19804_.m_135372_(PAINT_HANDLE, -1);
      this.f_19804_.m_135372_(PAINT_RIM, -1);
      this.f_19804_.m_135372_(PAINT_EXTRA, "");
      this.f_19804_.m_135372_(GEAR_UP, Boolean.FALSE);
      this.f_19804_.m_135372_(LIGHT, Boolean.FALSE);
      this.f_19804_.m_135372_(CRASH_CAP, 0.0F);
      this.f_19804_.m_135372_(FUEL, -1);
      this.f_19804_.m_135372_(CRASH_SEQ, 0);
      this.f_19804_.m_135372_(CARGO, 0);
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.AIRLINER;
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
      return this.m_20197_().size() < 130;
   }

   @Nullable
   public LivingEntity m_6688_() {
      return this.m_146895_() instanceof LivingEntity living ? living : null;
   }

   public double m_6048_() {
      return 3.6;
   }

   public static double[] seatOffset(int index) {
      return (double[])SEAT_POS[Mth.m_14045_(index, 0, 129)].clone();
   }

   public void m_19956_(Entity passenger, MoveFunction callback) {
      if (this.m_20363_(passenger)) {
         int index = Math.min(this.m_20197_().indexOf(passenger), 129);
         double[] seat = SEAT_POS[Math.max(index, 0)];
         double side = seat[0];
         double up = seat[1];
         double fwd = seat[2] + 1.5;
         double theta = -this.m_146909_() * 0.017453292F;
         double cos = Math.cos(theta);
         double sin = Math.sin(theta);
         double y = up * cos + fwd * sin;
         double f = fwd * cos - up * sin - 1.5;
         float yawRad = this.m_146908_() * 0.017453292F;
         double ox = Mth.m_14089_(yawRad) * side - Mth.m_14031_(yawRad) * f;
         double oz = Mth.m_14031_(yawRad) * side + Mth.m_14089_(yawRad) * f;
         callback.m_20372_(passenger, this.m_20185_() + ox, this.m_20186_() + y, this.m_20189_() + oz);
      }
   }

   public boolean canRiderInteract() {
      return true;
   }

   private boolean lookingAtGearLever(Player player) {
      float yaw = this.m_146908_() * 0.017453292F;
      double px = this.m_20185_() - Mth.m_14031_(yaw) * GEAR_LEVER[2] + Mth.m_14089_(yaw) * GEAR_LEVER[0];
      double py = this.m_20186_() + GEAR_LEVER[1];
      double pz = this.m_20189_() + Mth.m_14089_(yaw) * GEAR_LEVER[2] + Mth.m_14031_(yaw) * GEAR_LEVER[0];
      Vec3 eye = player.m_146892_();
      Vec3 look = player.m_20252_(1.0F);
      double t = (px - eye.f_82479_) * look.f_82479_ + (py - eye.f_82480_) * look.f_82480_ + (pz - eye.f_82481_) * look.f_82481_;
      if (!(t < 0.05) && !(t > 4.0)) {
         double cx = eye.f_82479_ + look.f_82479_ * t - px;
         double cy = eye.f_82480_ + look.f_82480_ * t - py;
         double cz = eye.f_82481_ + look.f_82481_ * t - pz;
         return cx * cx + cy * cy + cz * cz < 0.12249999999999998;
      } else {
         return false;
      }
   }

   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      if (player.m_21120_(hand).m_41720_() instanceof HoseItem) {
         return HoseItem.onTarget(player, hand, player.m_21120_(hand), this);
      } else if (player.m_21120_(hand).m_41720_() instanceof PumpNozzleItem) {
         return PumpNozzleItem.onTarget(player, hand, player.m_21120_(hand), this);
      } else if (player.m_20202_() == this && hand == InteractionHand.MAIN_HAND && !player.m_36341_()) {
         boolean gear = this.lookingAtGearLever(player);
         boolean light = !gear && this.lookingAt(player, LIGHT_BUTTON[0], LIGHT_BUTTON[1], LIGHT_BUTTON[2], 0.3);
         if (!gear && !light) {
            return InteractionResult.PASS;
         } else {
            if (!this.m_9236_().f_46443_ && this.m_6688_() == player && player instanceof ServerPlayer sp) {
               if (gear) {
                  this.requestGear(sp);
               } else {
                  this.toggleLight(sp);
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
               .m_6263_(
                  null, this.m_20185_(), this.m_20186_() + 2.0, this.m_20189_(), (SoundEvent)ModSounds.AIRLINER_START.get(), SoundSource.NEUTRAL, 3.0F, 1.0F
               );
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
      return new ItemStack((ItemLike)ModItems.AIRLINER.get());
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
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.airliner_exit_blocked"), true);
         } else {
            player.m_8127_();
         }
      }
   }

   public void requestGear(ServerPlayer player) {
      if (this.m_20363_(player) && this.m_6688_() == player) {
         boolean up = this.isGearUp();
         if (up || !this.m_20096_() && !(this.heightAboveGround(4.0) < 3.0)) {
            this.f_19804_.m_135381_(GEAR_UP, !up);
            this.m_9236_()
               .m_6263_(
                  null,
                  this.m_20185_(),
                  this.m_20186_() + 1.0,
                  this.m_20189_(),
                  up ? SoundEvents.f_12312_ : SoundEvents.f_12311_,
                  SoundSource.NEUTRAL,
                  3.0F,
                  0.55F
               );
            player.m_5661_(Component.m_237115_(up ? "hud.beautifuldecor.airliner_gear_down" : "hud.beautifuldecor.airliner_gear_up"), true);
         } else {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.airliner_gear_ground"), true);
         }
      }
   }

   public boolean isGearUp() {
      return (Boolean)this.f_19804_.m_135370_(GEAR_UP);
   }

   public Vec3 m_7688_(LivingEntity passenger) {
      float yawRad = this.m_146908_() * 0.017453292F;
      double leftX = Mth.m_14089_(yawRad);
      double leftZ = Mth.m_14031_(yawRad);
      double fwdX = -Mth.m_14031_(yawRad);
      double fwdZ = Mth.m_14089_(yawRad);

      for (double along : new double[]{15.0, -15.0, 0.0}) {
         for (double side : new double[]{5.5, -5.5, 7.0, -7.0}) {
            Vec3 base = new Vec3(this.m_20185_() + leftX * side + fwdX * along, this.m_20186_(), this.m_20189_() + leftZ * side + fwdZ * along);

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
      }

      return super.m_7688_(passenger);
   }

   public void m_8119_() {
      super.m_8119_();
      this.syncCargo();
      this.tickLerp();
      VehicleLights.update(this, this.isLightOn(), true);
      if (this.isPilotedHere()) {
         this.flyTick();
      } else {
         this.wasControlled = false;
         if (!this.m_9236_().f_46443_ && !this.m_20160_()) {
            this.freeTick();
         } else {
            this.m_20256_(Vec3.f_82478_);
            if (!this.m_9236_().f_46443_) {
               this.lastRiddenVelocity = new Vec3(this.m_20185_() - this.f_19854_, this.m_20186_() - this.f_19855_, this.m_20189_() - this.f_19856_);
               this.wasRidden = true;
            }
         }
      }

      this.updateVisuals();
      if (!this.m_9236_().f_46443_) {
         VehicleImpact.tick(this, VehicleImpact.AIRLINER, this.m_6688_());
         this.crashCheck();
         SpeedChunks.tick(this.chunkTracker, this);
         this.fuelTick();
      }
   }

   private boolean isPilotedHere() {
      return this.m_6688_() instanceof Player pilot && pilot.m_7578_();
   }

   private void tickLerp() {
      if (this.isPilotedHere()) {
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
      double friction = grounded ? 0.9 : 0.995;
      double vx = motion.f_82479_ * friction;
      double vz = motion.f_82481_ * friction;
      if (Math.abs(vx) < 0.004) {
         vx = 0.0;
      }

      if (Math.abs(vz) < 0.004) {
         vz = 0.0;
      }

      double vy = grounded ? -0.08 : Math.max(motion.f_82480_ - 0.02, -0.3);
      this.m_20334_(vx, vy, vz);
      if (vx != 0.0 || vz != 0.0 || !grounded) {
         this.m_6478_(MoverType.SELF, this.m_20184_());
      }

      float pitch = this.m_146909_();
      if (pitch != 0.0F) {
         this.m_146926_(pitch + Mth.m_14036_(-pitch, -1.0F, 1.0F));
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
      return FlightPhysics.airlinerLoad((Integer)this.f_19804_.m_135370_(CARGO));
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
      double load = Math.max(Math.hypot(this.visualSpeed, this.visualClimb) / 9.0, 0.4 * this.rpm);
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
            60000.0 + 80.0 * this.m_20197_().size(),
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
         this.speed = (float)VehicleCrash.capSpeed(this.speed, cap);
      }
   }

   private void flyTick() {
      this.applyCrashCap();
      Level level = this.m_9236_();
      if (!this.wasControlled) {
         this.wasControlled = true;
         double heading = this.m_146908_() * 0.017453292F;
         this.speed = (float)(this.visVelX * -Math.sin(heading) + this.visVelZ * Math.cos(heading));
         this.velY = this.visVelY;
      }

      boolean powered = this.rpm >= 0.6F;
      double height = this.heightAboveGround(8.0);
      boolean airborne = !this.m_20096_() && height > 0.35;
      boolean gearUp = this.isGearUp();
      float steer = (this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F);
      float absSpeed = Math.abs(this.speed);
      float rate = Mth.m_14179_(Mth.m_14036_(absSpeed / 9.0F, 0.0F, 1.0F), 1.8F, 0.9F) * Mth.m_14036_(absSpeed / 0.8F, 0.0F, 1.0F);
      this.m_146922_(this.m_146908_() + (powered ? steer * rate : 0.0F));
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
               if (level.f_46443_ && this.m_6688_() instanceof Player player) {
                  player.m_5661_(Component.m_237115_("hud.beautifuldecor.airliner_gear_belly"), true);
               }
            }
         }
      }

      float heading = this.m_146908_() * 0.017453292F;
      double hx = -Mth.m_14031_(heading);
      double hz = Mth.m_14089_(heading);
      if (this.speed > 1.0F) {
         double look = 12.0 + this.speed * 8.0;
         BlockPos ahead = new BlockPos(Mth.m_14107_(this.m_20185_() + hx * look), Mth.m_14107_(this.m_20186_()), Mth.m_14107_(this.m_20189_() + hz * look));
         if (!level.m_46805_(ahead)) {
            this.speed = Math.max(1.0F, this.speed - 0.3F);
         }
      }

      boolean canLift = powered && (airborne || this.speed >= vr);
      float pitchTarget = 0.0F;
      float limitUp = 5.0F + 9.0F * (float)Mth.m_14008_((height - 1.0) / 4.0, 0.0, 1.0);
      float limitDown = 12.0F * (float)Mth.m_14008_((height - 1.5) / 6.0, 0.0, 1.0);
      double climbTarget;
      if (this.inUp && !this.inDown && canLift) {
         float frac = airborne ? FlightPhysics.liftFraction(this.speed, vs * 0.9F) : FlightPhysics.liftFraction(this.speed, vr);
         climbTarget = 0.55F * FlightPhysics.climbScale(load) * Math.max(frac, airborne ? 0.0F : 0.05F);
         pitchTarget = -limitUp * (0.4F + 0.6F * frac);
      } else if (this.inDown && !this.inUp && airborne) {
         climbTarget = -0.6F * (float)Math.sqrt(load) * Mth.m_14008_(height / 6.0, 0.25, 1.0);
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

      if (climbTarget > 0.0 && this.m_20186_() + this.m_20206_() + 1.0 >= level.m_151558_()) {
         climbTarget = 0.0;
         pitchTarget = 0.0F;
      }

      this.velY = this.velY + Mth.m_14008_(climbTarget - this.velY, -0.04, 0.012 / load);
      float pitch = this.m_146909_();
      this.m_146926_(pitch + Mth.m_14036_(pitchTarget - pitch, -0.45F, 0.45F));
      double impact = this.velY;
      this.m_20334_(hx * this.speed, this.velY, hz * this.speed);
      double lift = 0.0;
      if (!airborne && this.m_20096_() && !this.isGearUp() && Math.abs(this.speed) > 0.01F) {
         AABB swept = this.m_20191_().m_82363_(hx * this.speed, 0.0, hz * this.speed);
         if (!level.m_45756_(this, swept)) {
            for (double h : new double[]{0.52, 1.02}) {
               if (level.m_45756_(this, swept.m_82386_(0.0, h, 0.0))) {
                  lift = h;
                  break;
               }
            }
         }
      }

      Vec3 stepMove = this.m_20184_();
      this.m_6478_(MoverType.SELF, lift > 0.0 ? new Vec3(stepMove.f_82479_, lift, stepMove.f_82481_) : stepMove);
      Vec3 after = this.m_20184_();
      this.velY = after.f_82480_;
      if (this.f_19862_) {
         this.speed *= 0.5F;
      }

      if (airborne && this.m_20096_() && impact < -0.06) {
         FlightPhysics.Landing land = FlightPhysics.landing((float)(-impact), load);
         if (land.kind() != FlightPhysics.Kind.SOFT) {
            boolean crash = land.kind() == FlightPhysics.Kind.CRASH;
            this.speed *= crash ? 0.25F : 0.7F;
            this.velY = crash ? 0.0 : -impact * 0.3;
            if (level.f_46443_ && this.m_6688_() instanceof Player pilot) {
               pilot.m_5661_(Component.m_237115_(crash ? "hud.beautifuldecor.airliner_crash" : "hud.beautifuldecor.airliner_hard_landing"), true);
               level.m_7785_(
                  this.m_20185_(),
                  this.m_20186_(),
                  this.m_20189_(),
                  crash ? SoundEvents.f_11913_ : SoundEvents.f_11668_,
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
      if (!this.m_9236_().f_46443_) {
         boolean air = !this.m_20096_();
         if (this.serverAir && !air && this.serverPrevDy < -0.06 && this.m_20160_()) {
            FlightPhysics.Landing land = FlightPhysics.landing((float)(-this.serverPrevDy), this.loadFactor());
            if (land.damage() > 0.0F) {
               for (Entity passenger : this.m_20197_()) {
                  passenger.m_6469_(this.m_9236_().m_269111_().m_269515_(), land.damage());
               }

               this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 1.0F, 0.5F);
            }
         }

         this.serverAir = air;
         if (air) {
            this.serverPrevDy = dy;
         }
      }
   }

   private void updateVisuals() {
      double dx = this.m_20185_() - this.f_19854_;
      double dy = this.m_20186_() - this.f_19855_;
      double dz = this.m_20189_() - this.f_19856_;
      this.visVelX = dx;
      this.visVelY = dy;
      this.visVelZ = dz;
      float yawRad = this.m_146908_() * 0.017453292F;
      this.visualForward = (float)(dx * -Mth.m_14031_(yawRad) + dz * Mth.m_14089_(yawRad));
      this.visualSpeed = (float)Math.sqrt(dx * dx + dz * dz);
      this.visualClimb = (float)dy;
      this.yawDelta = Mth.m_14177_(this.m_146908_() - this.f_19859_);
      this.pitchDelta = this.m_146909_() - this.f_19860_;
      this.serverLandingCheck(dy);
      float targetRpm = this.m_20160_() && !this.fuelEmpty() ? 1.0F : 0.0F;
      this.rpm = this.rpm < targetRpm ? Math.min(targetRpm, this.rpm + 0.0045F) : Math.max(targetRpm, this.rpm - 0.003F);
      this.fanAngleO = this.fanAngle;
      this.fanAngle = this.fanAngle + this.rpm * 0.9F;
      if (this.fanAngle > 6.2831855F) {
         this.fanAngle -= 6.2831855F;
         this.fanAngleO -= 6.2831855F;
      }

      this.wheelAngleO = this.wheelAngle;
      if (this.m_20096_() && this.gearPos < 0.5F) {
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
      return Mth.m_14179_(partialTick, this.fanAngleO, this.fanAngle);
   }

   public float getWheelAngle(float partialTick) {
      return Mth.m_14179_(partialTick, this.wheelAngleO, this.wheelAngle);
   }

   public float getGearPosition(float partialTick) {
      return Mth.m_14179_(partialTick, this.gearPosO, this.gearPos);
   }

   public float getPitchVisual(float partialTick) {
      return Mth.m_14179_(partialTick, this.f_19860_, this.m_146909_());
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
      return 6;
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
      this.f_19804_.m_135381_(GEAR_UP, tag.m_128471_("GearUp"));
      this.f_19804_.m_135381_(LIGHT, tag.m_128471_("Light"));
      this.f_19804_.m_135381_(FUEL, tag.m_128441_("Fuel") ? tag.m_128451_("Fuel") : -1);
   }

   protected void m_7380_(CompoundTag tag) {
      VehiclePaint.write(this, tag);
      VehicleStorage.save(this.storage, tag);
      tag.m_128379_("GearUp", this.isGearUp());
      tag.m_128379_("Light", this.isLightOn());
      tag.m_128405_("Fuel", (Integer)this.f_19804_.m_135370_(FUEL));
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }
}
