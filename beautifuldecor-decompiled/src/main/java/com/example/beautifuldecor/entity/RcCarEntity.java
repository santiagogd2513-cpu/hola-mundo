package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.ModBlock;
import com.example.beautifuldecor.init.ModBlocks;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RcCarEntity extends Entity {
   private static final EntityDataAccessor<Optional<UUID>> PILOT = SynchedEntityData.m_135353_(RcCarEntity.class, EntityDataSerializers.f_135041_);
   public static final double MAX_RANGE = 256.0;
   public static final float TOP_SPEED = 0.45F;
   public static final float REVERSE_SPEED = 0.2F;
   private static final double[] STEP_LIFTS = new double[]{0.25, 0.5625};
   private static final float UNLOADED_LIMIT = 0.2F;
   private static final float WHEEL_RADIUS = 0.08F;
   private static final float MAX_STEER_VISUAL = 0.5F;
   private static final double MAX_FALL_SPEED = 1.2;
   private static final double MAX_STEP = 2.0;
   private static final int CONTROL_TIMEOUT = 100;
   private static final int MAX_REJECTED_UPDATES = 5;
   private static final Map<UUID, RcCarEntity> PILOTS = new ConcurrentHashMap<>();
   private Vec3 pilotAnchor;
   private int lastControlTick;
   private int rejectedUpdates;
   private boolean localControl;
   private Vec3 localAnchor = Vec3.f_82478_;
   private float speed;
   private boolean inForward;
   private boolean inBack;
   private boolean inLeft;
   private boolean inRight;
   private boolean inBrake;
   private float viewYaw;
   private float viewPitch;
   private int lerpSteps;
   private double lerpX;
   private double lerpY;
   private double lerpZ;
   private double lerpYRot;
   private double lerpXRot;
   private float wheelRot;
   private float wheelRotO;
   private float steer;
   private float steerO;
   private float visualSpeed;
   private float yawDelta;

   public RcCarEntity(EntityType<? extends RcCarEntity> type, Level level) {
      super(type, level);
      this.m_20225_(true);
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(PILOT, Optional.empty());
   }

   public Optional<UUID> getPilotUUID() {
      return (Optional<UUID>)this.f_19804_.m_135370_(PILOT);
   }

   public boolean isPiloted() {
      return this.getPilotUUID().isPresent();
   }

   public boolean isPilotedBy(Player player) {
      return player != null && this.getPilotUUID().filter(player.m_20148_()::equals).isPresent();
   }

   public static boolean isPiloting(Player player) {
      if (player == null) {
         return false;
      } else {
         RcCarEntity car = PILOTS.get(player.m_20148_());
         if (car == null) {
            return false;
         } else if (!car.m_213877_() && car.isPilotedBy(player)) {
            return true;
         } else {
            PILOTS.remove(player.m_20148_(), car);
            return false;
         }
      }
   }

   public boolean startPiloting(ServerPlayer player) {
      if (!this.m_9236_().f_46443_ && !this.isPiloted()) {
         this.pilotAnchor = player.m_20182_();
         this.lastControlTick = this.f_19797_;
         this.rejectedUpdates = 0;
         this.f_19804_.m_135381_(PILOT, Optional.of(player.m_20148_()));
         PILOTS.put(player.m_20148_(), this);
         this.m_9236_().m_5594_(null, this.m_20183_(), (SoundEvent)ModSounds.RC_CAR_START.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
         return true;
      } else {
         return false;
      }
   }

   public void stopPiloting(Player player) {
      if (this.releasePilot(player)) {
         this.packIntoBlock(player);
      }
   }

   private boolean releasePilot(Player player) {
      if (!this.isPilotedBy(player)) {
         return false;
      } else {
         this.f_19804_.m_135381_(PILOT, Optional.empty());
         PILOTS.remove(player.m_20148_(), this);
         this.pilotAnchor = null;
         this.m_20256_(Vec3.f_82478_);
         return true;
      }
   }

   private void forceRelease(UUID pilotId) {
      this.f_19804_.m_135381_(PILOT, Optional.empty());
      if (pilotId != null) {
         PILOTS.remove(pilotId, this);
      }

      this.pilotAnchor = null;
      this.m_20256_(Vec3.f_82478_);
   }

   private void packIntoBlock(@Nullable Player pilot) {
      if (!this.m_9236_().f_46443_ && !this.m_213877_()) {
         Level level = this.m_9236_();
         MutableBlockPos cursor = this.m_20183_().m_122032_();
         int minY = level.m_141937_();
         int maxY = level.m_151558_() - 1;

         while (cursor.m_123342_() > minY && level.m_8055_(cursor.m_7495_()).m_60812_(level, cursor.m_7495_()).m_83281_()) {
            cursor.m_122173_(Direction.DOWN);
         }

         BlockPos target = cursor.m_7949_();

         for (int i = 0; i < 4 && target.m_123342_() < maxY && !level.m_8055_(target).m_247087_(); i++) {
            target = target.m_7494_();
         }

         if (target.m_123342_() > minY && level.m_8055_(target).m_247087_()) {
            level.m_7731_(target, (BlockState)((Block)ModBlocks.RC_CAR.get()).m_49966_().m_61124_(ModBlock.FACING, Direction.m_122364_(this.m_146908_())), 3);
         } else {
            this.giveBack(pilot);
         }

         this.m_146870_();
      }
   }

   private void giveBack(@Nullable Player pilot) {
      ItemStack stack = new ItemStack((ItemLike)ModItems.RC_CAR.get());
      if (pilot == null || pilot.m_9236_() != this.m_9236_()) {
         this.m_19983_(stack);
      } else if (!pilot.m_150109_().m_36054_(stack)) {
         pilot.m_19983_(stack);
      }
   }

   public void acceptPilotUpdate(ServerPlayer player, double x, double y, double z, float yaw) {
      if (!this.m_9236_().f_46443_ && this.isPilotedBy(player)) {
         if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Float.isFinite(yaw)) {
            this.lastControlTick = this.f_19797_;
            Vec3 target = new Vec3(x, y, z);
            Vec3 current = this.m_20182_();
            double reach = 258.0;
            boolean valid = target.m_82557_(current) <= 4.0
               && (this.pilotAnchor == null || target.m_82557_(this.pilotAnchor) <= reach * reach)
               && y > this.m_9236_().m_141937_() - 8.0
               && y < this.m_9236_().m_151558_() + 8.0
               && this.m_9236_().m_46805_(new BlockPos(Mth.m_14107_(x), Mth.m_14107_(y), Mth.m_14107_(z)));
            if (!valid) {
               this.rejectedUpdates++;
               if (this.rejectedUpdates >= 5) {
                  this.stopPiloting(player);
               }
            } else {
               this.rejectedUpdates = 0;
               this.m_20256_(target.m_82546_(current));
               this.m_6034_(x, y, z);
               this.m_146922_(yaw);
               this.m_146926_(0.0F);
            }
         }
      }
   }

   public void m_8119_() {
      super.m_8119_();
      this.tickLerp();
      if (this.m_9236_().f_46443_) {
         if (this.localControl) {
            this.localDriveTick();
         }
      } else {
         this.serverTick();
      }

      this.updateVisuals();
   }

   private void serverTick() {
      VehicleImpact.tick(this, VehicleImpact.RC_CAR, null);
      if (!this.isPiloted()) {
         this.freeTick();
      } else {
         UUID pilotId = this.getPilotUUID().orElse(null);
         ServerPlayer pilot = pilotId != null && this.m_9236_().m_7654_() != null ? this.m_9236_().m_7654_().m_6846_().m_11259_(pilotId) : null;
         double farAway = 262.0;
         boolean invalid = pilot == null
            || pilot.m_9236_() != this.m_9236_()
            || !pilot.m_6084_()
            || this.f_19797_ - this.lastControlTick > 100
            || this.pilotAnchor != null && this.m_20182_().m_82557_(this.pilotAnchor) > farAway * farAway
            || this.m_20186_() < this.m_9236_().m_141937_() - 4.0;
         if (invalid) {
            if (pilot != null) {
               this.releasePilot(pilot);
            } else {
               this.forceRelease(pilotId);
            }

            this.packIntoBlock(pilot);
         } else {
            if (this.f_19797_ - this.lastControlTick > 2) {
               this.m_20256_(Vec3.f_82478_);
            }
         }
      }
   }

   private void freeTick() {
      Vec3 motion = this.m_20184_();
      boolean grounded = this.m_20096_();
      double friction = grounded ? 0.8 : 0.99;
      double vx = motion.f_82479_ * friction;
      double vz = motion.f_82481_ * friction;
      if (Math.abs(vx) < 0.004) {
         vx = 0.0;
      }

      if (Math.abs(vz) < 0.004) {
         vz = 0.0;
      }

      double vy = grounded ? -0.04 : Math.max((motion.f_82480_ - 0.08) * 0.98, -1.2);
      this.m_20334_(vx, vy, vz);
      if (vx != 0.0 || vz != 0.0 || !grounded) {
         this.m_6478_(MoverType.SELF, this.m_20184_());
      }
   }

   public boolean isLocalControl() {
      return this.localControl;
   }

   public void beginLocalControl(Vec3 anchor, float viewYaw, float viewPitch) {
      this.localControl = true;
      this.localAnchor = anchor;
      this.speed = 0.0F;
      this.clearInput();
      this.lerpSteps = 0;
      this.setViewRotation(viewYaw, viewPitch);
   }

   public void endLocalControl() {
      this.localControl = false;
      this.speed = 0.0F;
      this.clearInput();
   }

   private void clearInput() {
      this.inForward = false;
      this.inBack = false;
      this.inLeft = false;
      this.inRight = false;
      this.inBrake = false;
   }

   public void setLocalInput(boolean forward, boolean back, boolean left, boolean right, boolean brake) {
      this.inForward = forward;
      this.inBack = back;
      this.inLeft = left;
      this.inRight = right;
      this.inBrake = brake;
   }

   public void setViewRotation(float yaw, float pitch) {
      this.viewYaw = yaw;
      this.viewPitch = pitch;
   }

   public float m_5675_(float partialTick) {
      return this.localControl ? this.viewYaw : super.m_5675_(partialTick);
   }

   public float m_5686_(float partialTick) {
      return this.localControl ? this.viewPitch : super.m_5686_(partialTick);
   }

   private void localDriveTick() {
      Level level = this.m_9236_();
      boolean grounded = this.m_20096_();
      float v = this.speed;
      v = RcCarPhysics.speedAfter(v, grounded, this.inForward, this.inBack, this.inBrake);
      float yawRad0 = this.m_146908_() * 0.017453292F;
      double hx = -Mth.m_14031_(yawRad0);
      double hz = Mth.m_14089_(yawRad0);
      if (v > 0.2F) {
         double look = 8.0 + v * 8.0;
         BlockPos ahead = new BlockPos(Mth.m_14107_(this.m_20185_() + hx * look), Mth.m_14107_(this.m_20186_()), Mth.m_14107_(this.m_20189_() + hz * look));
         if (!level.m_46805_(ahead)) {
            v = Math.max(0.2F, v - 0.1F);
         }
      }

      float steerInput = (this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F);
      float turn = RcCarPhysics.turnAfter(v, steerInput, this.inBrake);
      float absV = Math.abs(v);
      this.m_146922_(this.m_146908_() + turn);
      this.yawDelta = turn;
      float yawRad = this.m_146908_() * 0.017453292F;
      hx = -Mth.m_14031_(yawRad);
      hz = Mth.m_14089_(yawRad);
      double dx = hx * v;
      double dz = hz * v;
      double vy = grounded ? -0.04 : Math.max((this.m_20184_().f_82480_ - 0.08) * 0.98, -1.2);
      double lift = 0.0;
      if (grounded && absV > 0.01F) {
         AABB swept = this.m_20191_().m_82363_(dx, 0.0, dz);
         if (!level.m_45756_(this, swept)) {
            for (double h : STEP_LIFTS) {
               if (level.m_45756_(this, swept.m_82386_(0.0, h, 0.0))) {
                  lift = h;
                  break;
               }
            }
         }
      }

      double beforeX = this.m_20185_();
      double beforeY = this.m_20186_();
      double beforeZ = this.m_20189_();
      this.m_20334_(dx, vy, dz);
      this.m_6478_(MoverType.SELF, new Vec3(dx, vy + lift, dz));
      if (this.f_19862_) {
         double moved = Math.sqrt((this.m_20185_() - beforeX) * (this.m_20185_() - beforeX) + (this.m_20189_() - beforeZ) * (this.m_20189_() - beforeZ));
         if (absV > 0.25F && moved < absV * 0.4) {
            level.m_7785_(this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 0.25F, 1.8F, false);
         }

         v = (v < 0.0F ? -1.0F : 1.0F) * (float)Math.min(absV * 0.5, moved);
      }

      if (this.m_20182_().m_82557_(this.localAnchor) > 65536.0) {
         this.m_6034_(beforeX, beforeY, beforeZ);
         v = 0.0F;
      }

      this.speed = v;
   }

   private void updateVisuals() {
      if (this.m_9236_().f_46443_) {
         double dx = this.m_20185_() - this.f_19854_;
         double dz = this.m_20189_() - this.f_19856_;
         float yawRad = this.m_146908_() * 0.017453292F;
         float signed = (float)(dx * -Mth.m_14031_(yawRad) + dz * Mth.m_14089_(yawRad));
         this.visualSpeed = signed;
         if (!this.localControl) {
            this.yawDelta = Mth.m_14177_(this.m_146908_() - this.f_19859_);
         }

         this.wheelRotO = this.wheelRot;
         this.wheelRot = this.wheelRot + Mth.m_14036_(signed / 0.08F, -2.2F, 2.2F);
         this.steerO = this.steer;
         float target;
         if (this.localControl) {
            target = ((this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F)) * 0.5F;
         } else {
            target = Mth.m_14036_(this.yawDelta * 0.1F * (signed < -0.01F ? -1.0F : 1.0F), -0.5F, 0.5F);
         }

         this.steer = this.steer + (target - this.steer) * 0.4F;
      }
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

   public float getSteer(float partialTick) {
      return Mth.m_14179_(partialTick, this.steerO, this.steer);
   }

   private void tickLerp() {
      if (this.localControl) {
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
      if (!this.localControl) {
         this.lerpX = x;
         this.lerpY = y;
         this.lerpZ = z;
         this.lerpYRot = yRot;
         this.lerpXRot = xRot;
         this.lerpSteps = 3;
      }
   }

   public void m_6001_(double x, double y, double z) {
      if (!this.localControl) {
         super.m_6001_(x, y, z);
      }
   }

   public boolean m_6109_() {
      return this.localControl || super.m_6109_();
   }

   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      if (player.m_36341_() && !this.isPiloted()) {
         if (!this.m_9236_().f_46443_) {
            this.pickUp(player);
         }

         return InteractionResult.m_19078_(this.m_9236_().f_46443_);
      } else {
         return InteractionResult.PASS;
      }
   }

   private void pickUp(Player player) {
      if (!player.m_150110_().f_35937_) {
         this.giveBack(player);
      }

      this.m_146870_();
   }

   public boolean m_6469_(DamageSource source, float amount) {
      if (!this.m_213877_() && !this.m_9236_().f_46443_) {
         if (source.m_7639_() instanceof Player player && !this.isPiloted()) {
            this.pickUp(player);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Nullable
   public ItemStack m_142340_() {
      return new ItemStack((ItemLike)ModItems.RC_CAR.get());
   }

   public boolean m_142535_(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean m_6087_() {
      return !this.m_213877_();
   }

   public boolean m_6094_() {
      return false;
   }

   public void m_142687_(RemovalReason reason) {
      if (!this.m_9236_().f_46443_ && this.isPiloted()) {
         UUID pilotId = this.getPilotUUID().orElse(null);
         Player pilot = pilotId != null && this.m_9236_().m_7654_() != null ? this.m_9236_().m_7654_().m_6846_().m_11259_(pilotId) : null;
         if (pilot != null) {
            this.releasePilot(pilot);
         } else if (pilotId != null) {
            PILOTS.remove(pilotId, this);
         }
      }

      super.m_142687_(reason);
   }

   protected void m_7378_(CompoundTag tag) {
      this.f_19804_.m_135381_(PILOT, Optional.empty());
   }

   protected void m_7380_(CompoundTag tag) {
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }
}
