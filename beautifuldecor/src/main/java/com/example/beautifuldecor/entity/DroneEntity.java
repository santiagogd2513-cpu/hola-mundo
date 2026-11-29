package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.ModBlock;
import com.example.beautifuldecor.init.ModBlocks;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class DroneEntity extends Entity {
   private static final EntityDataAccessor<Optional<UUID>> PILOT = SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.OPTIONAL_UUID);
   public static final double MAX_RANGE = 548.0;
   public static final float TOP_SPEED = 0.2904F;
   private static final double MAX_STEP = 1.5;
   private static final int CONTROL_TIMEOUT = 100;
   private static final int MAX_REJECTED_UPDATES = 5;
   public static final String PILOT_MARKER = "BeautifulDecorDronePilot";
   private static final Map<UUID, DroneEntity> PILOTS = new ConcurrentHashMap<>();
   private Vec3 pilotAnchor;
   private int lastControlTick;
   private int rejectedUpdates;
   private boolean localControl;
   private Vec3 localAnchor = Vec3.ZERO;
   private float inputForward;
   private float inputStrafe;
   private float inputVertical;
   private float leanForward;
   private float leanForwardO;
   private float leanSide;
   private float leanSideO;

   public DroneEntity(EntityType<? extends DroneEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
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
         DroneEntity drone = PILOTS.get(player.getUUID());
         if (drone == null) {
            return false;
         } else if (!drone.isRemoved() && drone.isPilotedBy(player)) {
            return true;
         } else {
            PILOTS.remove(player.getUUID(), drone);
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
         player.getPersistentData().putBoolean("BeautifulDecorDronePilot", true);
         player.setNoGravity(true);
         player.setDeltaMovement(Vec3.ZERO);
         this.setRot(player.getYRot(), player.getXRot());
         this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.DRONE_STARTUP.get(), SoundSource.PLAYERS, 0.85F, 1.0F);
         return true;
      } else {
         return false;
      }
   }

   public void stopPiloting(Player player) {
      if (this.releasePilot(player)) {
         this.packIntoBlock();
      }
   }

   private boolean releasePilot(Player player) {
      if (!this.isPilotedBy(player)) {
         return false;
      } else {
         this.entityData.set(PILOT, Optional.empty());
         PILOTS.remove(player.getUUID(), this);
         player.getPersistentData().remove("BeautifulDecorDronePilot");
         this.pilotAnchor = null;
         this.setDeltaMovement(Vec3.ZERO);
         player.setNoGravity(false);
         player.setDeltaMovement(Vec3.ZERO);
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

   private void packIntoBlock() {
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
            level.setBlock(target, (BlockState)((Block)ModBlocks.DRONE.get()).defaultBlockState().setValue(ModBlock.FACING, Direction.fromYRot(this.getYRot())), 3);
         } else {
            level.addFreshEntity(new ItemEntity(level, this.getX(), this.getY(), this.getZ(), new ItemStack((ItemLike)ModItems.DRONE.get())));
         }

         this.discard();
      }
   }

   public void acceptPilotUpdate(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
      if (!this.level().isClientSide && this.isPilotedBy(player)) {
         if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Float.isFinite(yaw) && Float.isFinite(pitch)) {
            this.lastControlTick = this.tickCount;
            Vec3 target = new Vec3(x, y, z);
            Vec3 current = this.position();
            double reach = 550.0;
            boolean valid = target.distanceToSqr(current) <= 2.25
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
               this.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));
            }
         }
      }
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         this.clientTick();
      } else {
         VehicleImpact.tick(this, VehicleImpact.DRONE, null);
         if (!this.isPiloted()) {
            this.setDeltaMovement(Vec3.ZERO);
         } else {
            UUID pilotId = this.getPilotUUID().orElse(null);
            ServerPlayer pilot = pilotId != null && this.level().getServer() != null ? this.level().getServer().getPlayerList().getPlayer(pilotId) : null;
            double farAway = 554.0;
            boolean invalid = pilot == null
               || pilot.level() != this.level()
               || !pilot.isAlive()
               || this.tickCount - this.lastControlTick > 100
               || this.pilotAnchor != null && this.position().distanceToSqr(this.pilotAnchor) > farAway * farAway;
            if (invalid) {
               if (pilot != null) {
                  this.releasePilot(pilot);
               } else {
                  this.forceRelease(pilotId);
               }

               this.packIntoBlock();
            } else {
               pilot.setNoGravity(true);
               if (this.tickCount - this.lastControlTick > 2) {
                  this.setDeltaMovement(Vec3.ZERO);
               }
            }
         }
      }
   }

   public boolean isLocalControl() {
      return this.localControl;
   }

   public void beginLocalControl(Vec3 anchor, float yaw, float pitch) {
      this.localControl = true;
      this.localAnchor = anchor;
      this.inputForward = 0.0F;
      this.inputStrafe = 0.0F;
      this.inputVertical = 0.0F;
      this.setViewRotation(yaw, pitch);
   }

   public void endLocalControl() {
      this.localControl = false;
      this.inputForward = 0.0F;
      this.inputStrafe = 0.0F;
      this.inputVertical = 0.0F;
   }

   public void setLocalInput(float forward, float strafe, float vertical) {
      this.inputForward = Mth.clamp(forward, -1.0F, 1.0F);
      this.inputStrafe = Mth.clamp(strafe, -1.0F, 1.0F);
      this.inputVertical = Mth.clamp(vertical, -1.0F, 1.0F);
   }

   public void setViewRotation(float yaw, float pitch) {
      this.setYRot(yaw);
      this.setXRot(pitch);
      this.yRotO = yaw;
      this.xRotO = pitch;
   }

   public float getLeanForward(float partialTick) {
      return Mth.lerp(partialTick, this.leanForwardO, this.leanForward);
   }

   public float getLeanSide(float partialTick) {
      return Mth.lerp(partialTick, this.leanSideO, this.leanSide);
   }

   private void clientTick() {
      if (this.localControl) {
         this.localFlightTick();
      }

      this.updateLean();
   }

   private void localFlightTick() {
      Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
      Vec3 right = Vec3.directionFromRotation(0.0F, this.getYRot() + 90.0F);
      Vec3 desired = forward.scale(this.inputForward).add(right.scale(this.inputStrafe)).add(0.0, this.inputVertical, 0.0);
      if (desired.lengthSqr() > 1.0) {
         desired = desired.normalize();
      }

      Vec3 targetVelocity = desired.scale(0.2903999984264374);
      Vec3 velocity = this.getDeltaMovement().scale(0.72).add(targetVelocity.scale(0.28));
      if (targetVelocity.lengthSqr() < 1.0E-4 && velocity.lengthSqr() < 4.0E-4) {
         velocity = Vec3.ZERO;
      }

      this.setDeltaMovement(velocity);
      if (velocity != Vec3.ZERO) {
         this.move(MoverType.SELF, velocity);
      }

      Vec3 offset = this.position().subtract(this.localAnchor);
      double distance = offset.length();
      if (distance > 548.0) {
         Vec3 clamped = this.localAnchor.add(offset.scale(548.0 / distance));
         this.setPos(clamped.x, clamped.y, clamped.z);
         this.setDeltaMovement(this.getDeltaMovement().scale(0.5));
      }

      double minY = this.level().getMinBuildHeight() + 1.0;
      double maxY = this.level().getMaxBuildHeight() - 1.0;
      if (this.getY() < minY || this.getY() > maxY) {
         this.setPos(this.getX(), Mth.clamp(this.getY(), minY, maxY), this.getZ());
      }
   }

   private void updateLean() {
      this.leanForwardO = this.leanForward;
      this.leanSideO = this.leanSide;
      Vec3 velocity = this.getDeltaMovement();
      Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
      Vec3 right = Vec3.directionFromRotation(0.0F, this.getYRot() + 90.0F);
      float targetForward = Mth.clamp((float)velocity.dot(forward) / 0.2904F, -1.0F, 1.0F);
      float targetSide = Mth.clamp((float)velocity.dot(right) / 0.2904F, -1.0F, 1.0F);
      this.leanForward = this.leanForward + (targetForward - this.leanForward) * 0.35F;
      this.leanSide = this.leanSide + (targetSide - this.leanSide) * 0.35F;
   }

   public boolean isControlledByLocalInstance() {
      return this.localControl || super.isControlledByLocalInstance();
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      if (!this.localControl) {
         super.lerpTo(x, y, z, yRot, xRot, steps, teleport);

         while (this.getYRot() - this.yRotO < -180.0F) {
            this.yRotO -= 360.0F;
         }

         while (this.getYRot() - this.yRotO >= 180.0F) {
            this.yRotO += 360.0F;
         }
      }
   }

   public void lerpMotion(double x, double y, double z) {
      if (!this.localControl) {
         super.lerpMotion(x, y, z);
      }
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

   public double getPassengersRidingOffset() {
      return 0.0;
   }
}
