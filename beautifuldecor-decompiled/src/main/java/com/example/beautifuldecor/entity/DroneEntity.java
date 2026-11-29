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
   private static final EntityDataAccessor<Optional<UUID>> PILOT = SynchedEntityData.m_135353_(DroneEntity.class, EntityDataSerializers.f_135041_);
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
   private Vec3 localAnchor = Vec3.f_82478_;
   private float inputForward;
   private float inputStrafe;
   private float inputVertical;
   private float leanForward;
   private float leanForwardO;
   private float leanSide;
   private float leanSideO;

   public DroneEntity(EntityType<? extends DroneEntity> type, Level level) {
      super(type, level);
      this.m_20242_(true);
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
         DroneEntity drone = PILOTS.get(player.m_20148_());
         if (drone == null) {
            return false;
         } else if (!drone.m_213877_() && drone.isPilotedBy(player)) {
            return true;
         } else {
            PILOTS.remove(player.m_20148_(), drone);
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
         player.getPersistentData().m_128379_("BeautifulDecorDronePilot", true);
         player.m_20242_(true);
         player.m_20256_(Vec3.f_82478_);
         this.m_19915_(player.m_146908_(), player.m_146909_());
         this.m_9236_().m_5594_(null, this.m_20183_(), (SoundEvent)ModSounds.DRONE_STARTUP.get(), SoundSource.PLAYERS, 0.85F, 1.0F);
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
         this.f_19804_.m_135381_(PILOT, Optional.empty());
         PILOTS.remove(player.m_20148_(), this);
         player.getPersistentData().m_128473_("BeautifulDecorDronePilot");
         this.pilotAnchor = null;
         this.m_20256_(Vec3.f_82478_);
         player.m_20242_(false);
         player.m_20256_(Vec3.f_82478_);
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

   private void packIntoBlock() {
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
            level.m_7731_(target, (BlockState)((Block)ModBlocks.DRONE.get()).m_49966_().m_61124_(ModBlock.FACING, Direction.m_122364_(this.m_146908_())), 3);
         } else {
            level.m_7967_(new ItemEntity(level, this.m_20185_(), this.m_20186_(), this.m_20189_(), new ItemStack((ItemLike)ModItems.DRONE.get())));
         }

         this.m_146870_();
      }
   }

   public void acceptPilotUpdate(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
      if (!this.m_9236_().f_46443_ && this.isPilotedBy(player)) {
         if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Float.isFinite(yaw) && Float.isFinite(pitch)) {
            this.lastControlTick = this.f_19797_;
            Vec3 target = new Vec3(x, y, z);
            Vec3 current = this.m_20182_();
            double reach = 550.0;
            boolean valid = target.m_82557_(current) <= 2.25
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
               this.m_146926_(Mth.m_14036_(pitch, -90.0F, 90.0F));
            }
         }
      }
   }

   public void m_8119_() {
      super.m_8119_();
      if (this.m_9236_().f_46443_) {
         this.clientTick();
      } else {
         VehicleImpact.tick(this, VehicleImpact.DRONE, null);
         if (!this.isPiloted()) {
            this.m_20256_(Vec3.f_82478_);
         } else {
            UUID pilotId = this.getPilotUUID().orElse(null);
            ServerPlayer pilot = pilotId != null && this.m_9236_().m_7654_() != null ? this.m_9236_().m_7654_().m_6846_().m_11259_(pilotId) : null;
            double farAway = 554.0;
            boolean invalid = pilot == null
               || pilot.m_9236_() != this.m_9236_()
               || !pilot.m_6084_()
               || this.f_19797_ - this.lastControlTick > 100
               || this.pilotAnchor != null && this.m_20182_().m_82557_(this.pilotAnchor) > farAway * farAway;
            if (invalid) {
               if (pilot != null) {
                  this.releasePilot(pilot);
               } else {
                  this.forceRelease(pilotId);
               }

               this.packIntoBlock();
            } else {
               pilot.m_20242_(true);
               if (this.f_19797_ - this.lastControlTick > 2) {
                  this.m_20256_(Vec3.f_82478_);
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
      this.inputForward = Mth.m_14036_(forward, -1.0F, 1.0F);
      this.inputStrafe = Mth.m_14036_(strafe, -1.0F, 1.0F);
      this.inputVertical = Mth.m_14036_(vertical, -1.0F, 1.0F);
   }

   public void setViewRotation(float yaw, float pitch) {
      this.m_146922_(yaw);
      this.m_146926_(pitch);
      this.f_19859_ = yaw;
      this.f_19860_ = pitch;
   }

   public float getLeanForward(float partialTick) {
      return Mth.m_14179_(partialTick, this.leanForwardO, this.leanForward);
   }

   public float getLeanSide(float partialTick) {
      return Mth.m_14179_(partialTick, this.leanSideO, this.leanSide);
   }

   private void clientTick() {
      if (this.localControl) {
         this.localFlightTick();
      }

      this.updateLean();
   }

   private void localFlightTick() {
      Vec3 forward = Vec3.m_82498_(0.0F, this.m_146908_());
      Vec3 right = Vec3.m_82498_(0.0F, this.m_146908_() + 90.0F);
      Vec3 desired = forward.m_82490_(this.inputForward).m_82549_(right.m_82490_(this.inputStrafe)).m_82520_(0.0, this.inputVertical, 0.0);
      if (desired.m_82556_() > 1.0) {
         desired = desired.m_82541_();
      }

      Vec3 targetVelocity = desired.m_82490_(0.2903999984264374);
      Vec3 velocity = this.m_20184_().m_82490_(0.72).m_82549_(targetVelocity.m_82490_(0.28));
      if (targetVelocity.m_82556_() < 1.0E-4 && velocity.m_82556_() < 4.0E-4) {
         velocity = Vec3.f_82478_;
      }

      this.m_20256_(velocity);
      if (velocity != Vec3.f_82478_) {
         this.m_6478_(MoverType.SELF, velocity);
      }

      Vec3 offset = this.m_20182_().m_82546_(this.localAnchor);
      double distance = offset.m_82553_();
      if (distance > 548.0) {
         Vec3 clamped = this.localAnchor.m_82549_(offset.m_82490_(548.0 / distance));
         this.m_6034_(clamped.f_82479_, clamped.f_82480_, clamped.f_82481_);
         this.m_20256_(this.m_20184_().m_82490_(0.5));
      }

      double minY = this.m_9236_().m_141937_() + 1.0;
      double maxY = this.m_9236_().m_151558_() - 1.0;
      if (this.m_20186_() < minY || this.m_20186_() > maxY) {
         this.m_6034_(this.m_20185_(), Mth.m_14008_(this.m_20186_(), minY, maxY), this.m_20189_());
      }
   }

   private void updateLean() {
      this.leanForwardO = this.leanForward;
      this.leanSideO = this.leanSide;
      Vec3 velocity = this.m_20184_();
      Vec3 forward = Vec3.m_82498_(0.0F, this.m_146908_());
      Vec3 right = Vec3.m_82498_(0.0F, this.m_146908_() + 90.0F);
      float targetForward = Mth.m_14036_((float)velocity.m_82526_(forward) / 0.2904F, -1.0F, 1.0F);
      float targetSide = Mth.m_14036_((float)velocity.m_82526_(right) / 0.2904F, -1.0F, 1.0F);
      this.leanForward = this.leanForward + (targetForward - this.leanForward) * 0.35F;
      this.leanSide = this.leanSide + (targetSide - this.leanSide) * 0.35F;
   }

   public boolean m_6109_() {
      return this.localControl || super.m_6109_();
   }

   public void m_6453_(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      if (!this.localControl) {
         super.m_6453_(x, y, z, yRot, xRot, steps, teleport);

         while (this.m_146908_() - this.f_19859_ < -180.0F) {
            this.f_19859_ -= 360.0F;
         }

         while (this.m_146908_() - this.f_19859_ >= 180.0F) {
            this.f_19859_ += 360.0F;
         }
      }
   }

   public void m_6001_(double x, double y, double z) {
      if (!this.localControl) {
         super.m_6001_(x, y, z);
      }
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

   public double m_6048_() {
      return 0.0;
   }
}
