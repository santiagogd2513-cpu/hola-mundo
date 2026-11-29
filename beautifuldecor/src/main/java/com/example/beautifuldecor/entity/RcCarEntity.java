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
   private static final EntityDataAccessor<Optional<UUID>> PILOT = SynchedEntityData.defineId(RcCarEntity.class, EntityDataSerializers.OPTIONAL_UUID);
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
   private Vec3 localAnchor = Vec3.ZERO;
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
      this.setSilent(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(PILOT, Optional.empty());
   }

   public Optional<UUID> getPilotUUID() {
      return (Optional<UUID>)this.entityData.get(PILOT);
   }

   public boolean isPiloted() {
      return this.getPilotUUID().isPresent();
   }

   public boolean isPilotedBy(Player player) {
      return player != null && this.getPilotUUID().filter(player.getUUID()::equals).isPresent();
   }

   public static boolean isPiloting(Player player) {
      if (player == null) {
         return false;
      } else {
         RcCarEntity car = PILOTS.get(player.getUUID());
         if (car == null) {
            return false;
         } else if (!car.isRemoved() && car.isPilotedBy(player)) {
            return true;
         } else {
            PILOTS.remove(player.getUUID(), car);
            return false;
         }
      }
   }

   public boolean startPiloting(ServerPlayer player) {
      if (!this.level().isClientSide && !this.isPiloted()) {
         this.pilotAnchor = player.position();
         this.lastControlTick = this.tickCount;
         this.rejectedUpdates = 0;
         this.entityData.set(PILOT, Optional.of(player.getUUID()));
         PILOTS.put(player.getUUID(), this);
         this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.RC_CAR_START.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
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
         this.entityData.set(PILOT, Optional.empty());
         PILOTS.remove(player.getUUID(), this);
         this.pilotAnchor = null;
         this.setDeltaMovement(Vec3.ZERO);
         return true;
      }
   }

   private void forceRelease(UUID pilotId) {
      this.entityData.set(PILOT, Optional.empty());
      if (pilotId != null) {
         PILOTS.remove(pilotId, this);
      }

      this.pilotAnchor = null;
      this.setDeltaMovement(Vec3.ZERO);
   }

   private void packIntoBlock(@Nullable Player pilot) {
      if (!this.level().isClientSide && !this.isRemoved()) {
         Level level = this.level();
         MutableBlockPos cursor = this.blockPosition().mutable();
         int minY = level.getMinBuildHeight();
         int maxY = level.getMaxBuildHeight() - 1;

         while (cursor.getY() > minY && level.getBlockState(cursor.below()).getCollisionShape(level, cursor.below()).isEmpty()) {
            cursor.move(Direction.DOWN);
         }

         BlockPos target = cursor.immutable();

         for (int i = 0; i < 4 && target.getY() < maxY && !level.getBlockState(target).canBeReplaced(); i++) {
            target = target.above();
         }

         if (target.getY() > minY && level.getBlockState(target).canBeReplaced()) {
            level.setBlock(target, (BlockState)((Block)ModBlocks.RC_CAR.get()).defaultBlockState().setValue(ModBlock.FACING, Direction.fromYRot(this.getYRot())), 3);
         } else {
            this.giveBack(pilot);
         }

         this.discard();
      }
   }

   private void giveBack(@Nullable Player pilot) {
      ItemStack stack = new ItemStack((ItemLike)ModItems.RC_CAR.get());
      if (pilot == null || pilot.level() != this.level()) {
         this.spawnAtLocation(stack);
      } else if (!pilot.getInventory().add(stack)) {
         pilot.spawnAtLocation(stack);
      }
   }

   public void acceptPilotUpdate(ServerPlayer player, double x, double y, double z, float yaw) {
      if (!this.level().isClientSide && this.isPilotedBy(player)) {
         if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Float.isFinite(yaw)) {
            this.lastControlTick = this.tickCount;
            Vec3 target = new Vec3(x, y, z);
            Vec3 current = this.position();
            double reach = 258.0;
            boolean valid = target.distanceToSqr(current) <= 4.0
               && (this.pilotAnchor == null || target.distanceToSqr(this.pilotAnchor) <= reach * reach)
               && y > this.level().getMinBuildHeight() - 8.0
               && y < this.level().getMaxBuildHeight() + 8.0
               && this.level().hasChunkAt(new BlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z)));
            if (!valid) {
               this.rejectedUpdates++;
               if (this.rejectedUpdates >= 5) {
                  this.stopPiloting(player);
               }
            } else {
               this.rejectedUpdates = 0;
               this.setDeltaMovement(target.subtract(current));
               this.setPos(x, y, z);
               this.setYRot(yaw);
               this.setXRot(0.0F);
            }
         }
      }
   }

   public void tick() {
      super.tick();
      this.tickLerp();
      if (this.level().isClientSide) {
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
         ServerPlayer pilot = pilotId != null && this.level().getServer() != null ? this.level().getServer().getPlayerList().getPlayer(pilotId) : null;
         double farAway = 262.0;
         boolean invalid = pilot == null
            || pilot.level() != this.level()
            || !pilot.isAlive()
            || this.tickCount - this.lastControlTick > 100
            || this.pilotAnchor != null && this.position().distanceToSqr(this.pilotAnchor) > farAway * farAway
            || this.getY() < this.level().getMinBuildHeight() - 4.0;
         if (invalid) {
            if (pilot != null) {
               this.releasePilot(pilot);
            } else {
               this.forceRelease(pilotId);
            }

            this.packIntoBlock(pilot);
         } else {
            if (this.tickCount - this.lastControlTick > 2) {
               this.setDeltaMovement(Vec3.ZERO);
            }
         }
      }
   }

   private void freeTick() {
      Vec3 motion = this.getDeltaMovement();
      boolean grounded = this.onGround();
      double friction = grounded ? 0.8 : 0.99;
      double vx = motion.x * friction;
      double vz = motion.z * friction;
      if (Math.abs(vx) < 0.004) {
         vx = 0.0;
      }

      if (Math.abs(vz) < 0.004) {
         vz = 0.0;
      }

      double vy = grounded ? -0.04 : Math.max((motion.y - 0.08) * 0.98, -1.2);
      this.setDeltaMovement(vx, vy, vz);
      if (vx != 0.0 || vz != 0.0 || !grounded) {
         this.move(MoverType.SELF, this.getDeltaMovement());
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

   public float getViewYRot(float partialTick) {
      return this.localControl ? this.viewYaw : super.getViewYRot(partialTick);
   }

   public float getViewXRot(float partialTick) {
      return this.localControl ? this.viewPitch : super.getViewXRot(partialTick);
   }

   private void localDriveTick() {
      Level level = this.level();
      boolean grounded = this.onGround();
      float v = this.speed;
      v = RcCarPhysics.speedAfter(v, grounded, this.inForward, this.inBack, this.inBrake);
      float yawRad0 = this.getYRot() * 0.017453292F;
      double hx = -Mth.sin(yawRad0);
      double hz = Mth.cos(yawRad0);
      if (v > 0.2F) {
         double look = 8.0 + v * 8.0;
         BlockPos ahead = new BlockPos(Mth.floor(this.getX() + hx * look), Mth.floor(this.getY()), Mth.floor(this.getZ() + hz * look));
         if (!level.hasChunkAt(ahead)) {
            v = Math.max(0.2F, v - 0.1F);
         }
      }

      float steerInput = (this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F);
      float turn = RcCarPhysics.turnAfter(v, steerInput, this.inBrake);
      float absV = Math.abs(v);
      this.setYRot(this.getYRot() + turn);
      this.yawDelta = turn;
      float yawRad = this.getYRot() * 0.017453292F;
      hx = -Mth.sin(yawRad);
      hz = Mth.cos(yawRad);
      double dx = hx * v;
      double dz = hz * v;
      double vy = grounded ? -0.04 : Math.max((this.getDeltaMovement().y - 0.08) * 0.98, -1.2);
      double lift = 0.0;
      if (grounded && absV > 0.01F) {
         AABB swept = this.getBoundingBox().expandTowards(dx, 0.0, dz);
         if (!level.noCollision(this, swept)) {
            for (double h : STEP_LIFTS) {
               if (level.noCollision(this, swept.move(0.0, h, 0.0))) {
                  lift = h;
                  break;
               }
            }
         }
      }

      double beforeX = this.getX();
      double beforeY = this.getY();
      double beforeZ = this.getZ();
      this.setDeltaMovement(dx, vy, dz);
      this.move(MoverType.SELF, new Vec3(dx, vy + lift, dz));
      if (this.horizontalCollision) {
         double moved = Math.sqrt((this.getX() - beforeX) * (this.getX() - beforeX) + (this.getZ() - beforeZ) * (this.getZ() - beforeZ));
         if (absV > 0.25F && moved < absV * 0.4) {
            level.playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.25F, 1.8F, false);
         }

         v = (v < 0.0F ? -1.0F : 1.0F) * (float)Math.min(absV * 0.5, moved);
      }

      if (this.position().distanceToSqr(this.localAnchor) > 65536.0) {
         this.setPos(beforeX, beforeY, beforeZ);
         v = 0.0F;
      }

      this.speed = v;
   }

   private void updateVisuals() {
      if (this.level().isClientSide) {
         double dx = this.getX() - this.xo;
         double dz = this.getZ() - this.zo;
         float yawRad = this.getYRot() * 0.017453292F;
         float signed = (float)(dx * -Mth.sin(yawRad) + dz * Mth.cos(yawRad));
         this.visualSpeed = signed;
         if (!this.localControl) {
            this.yawDelta = Mth.wrapDegrees(this.getYRot() - this.yRotO);
         }

         this.wheelRotO = this.wheelRot;
         this.wheelRot = this.wheelRot + Mth.clamp(signed / 0.08F, -2.2F, 2.2F);
         this.steerO = this.steer;
         float target;
         if (this.localControl) {
            target = ((this.inRight ? 1.0F : 0.0F) - (this.inLeft ? 1.0F : 0.0F)) * 0.5F;
         } else {
            target = Mth.clamp(this.yawDelta * 0.1F * (signed < -0.01F ? -1.0F : 1.0F), -0.5F, 0.5F);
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
      return Mth.lerp(partialTick, this.wheelRotO, this.wheelRot);
   }

   public float getSteer(float partialTick) {
      return Mth.lerp(partialTick, this.steerO, this.steer);
   }

   private void tickLerp() {
      if (this.localControl) {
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
      if (!this.localControl) {
         this.lerpX = x;
         this.lerpY = y;
         this.lerpZ = z;
         this.lerpYRot = yRot;
         this.lerpXRot = xRot;
         this.lerpSteps = 3;
      }
   }

   public void lerpMotion(double x, double y, double z) {
      if (!this.localControl) {
         super.lerpMotion(x, y, z);
      }
   }

   public boolean isControlledByLocalInstance() {
      return this.localControl || super.isControlledByLocalInstance();
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (player.isSecondaryUseActive() && !this.isPiloted()) {
         if (!this.level().isClientSide) {
            this.pickUp(player);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }

   private void pickUp(Player player) {
      if (!player.getAbilities().instabuild) {
         this.giveBack(player);
      }

      this.discard();
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.isRemoved() && !this.level().isClientSide) {
         if (source.getEntity() instanceof Player player && !this.isPiloted()) {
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
   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.RC_CAR.get());
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean isPushable() {
      return false;
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && this.isPiloted()) {
         UUID pilotId = this.getPilotUUID().orElse(null);
         Player pilot = pilotId != null && this.level().getServer() != null ? this.level().getServer().getPlayerList().getPlayer(pilotId) : null;
         if (pilot != null) {
            this.releasePilot(pilot);
         } else if (pilotId != null) {
            PILOTS.remove(pilotId, this);
         }
      }

      super.remove(reason);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(PILOT, Optional.empty());
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }
}
