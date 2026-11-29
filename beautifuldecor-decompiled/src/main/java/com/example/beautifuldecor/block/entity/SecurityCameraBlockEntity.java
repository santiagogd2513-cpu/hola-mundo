package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.SecurityCameraBlock;
import com.example.beautifuldecor.camera.CameraInfo;
import com.example.beautifuldecor.camera.CameraNight;
import com.example.beautifuldecor.camera.CameraSweep;
import com.example.beautifuldecor.camera.SecurityCameraHub;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class SecurityCameraBlockEntity extends BlockEntity {
   public static final Set<SecurityCameraBlockEntity> CLIENT = new HashSet<>();
   public static final float PITCH_WALL = 20.0F;
   public static final float PITCH_CEILING = 35.0F;
   public static final double LENS_FORWARD = 0.45;
   private String name = "";
   private String description = "";
   private boolean rotate;
   private CameraSweep.Arc arc;
   private long arcTick = -9223372036854775808L;
   private boolean night;
   private long nightTick = -9223372036854775808L;
   private boolean nightInit;

   public SecurityCameraBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.SECURITY_CAMERA.get(), pos, state);
   }

   public String getCameraName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public boolean isRotating() {
      return this.rotate;
   }

   public void applyEdit(ServerLevel level, String newName, String newDescription, boolean newRotate) {
      CameraInfo info = SecurityCameraHub.get(level).register(this.f_58858_, newName, newDescription, newRotate);
      info.set(newName, newDescription, newRotate);
      this.name = info.name();
      this.description = info.description();
      this.rotate = info.rotate();
      this.m_6596_();
      level.m_7260_(this.f_58858_, this.m_58900_(), this.m_58900_(), 3);
      SecurityCameraHub.get(level).changed(level, this.f_58858_);
   }

   public void onLoad() {
      super.onLoad();
      if (this.f_58857_ instanceof ServerLevel sl) {
         SecurityCameraHub hub = SecurityCameraHub.get(sl);
         if (!hub.contains(this.f_58858_)) {
            CameraInfo info = hub.register(this.f_58858_, this.name, this.description, this.rotate);
            this.name = info.name();
            this.m_6596_();
            hub.changed(sl, this.f_58858_);
         }
      } else if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CLIENT.add(this));
      }
   }

   public void m_7651_() {
      if (this.f_58857_ != null && this.f_58857_.f_46443_) {
         CLIENT.remove(this);
      }

      super.m_7651_();
   }

   public void onChunkUnloaded() {
      CLIENT.remove(this);
      super.onChunkUnloaded();
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128359_("Name", this.name);
      tag.m_128359_("Desc", this.description);
      tag.m_128379_("Rotate", this.rotate);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.name = CameraInfo.clean(tag.m_128461_("Name"), 32);
      this.description = CameraInfo.clean(tag.m_128461_("Desc"), 120);
      this.rotate = tag.m_128471_("Rotate");
   }

   public CompoundTag m_5995_() {
      CompoundTag tag = super.m_5995_();
      this.m_183515_(tag);
      return tag;
   }

   public void handleUpdateTag(CompoundTag tag) {
      this.m_142466_(tag);
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.m_195640_(this);
   }

   public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
      CompoundTag tag = pkt.m_131708_();
      if (tag != null) {
         this.m_142466_(tag);
         this.arcTick = -9223372036854775808L;
      }
   }

   private SecurityCameraBlock.Mount mount() {
      return (SecurityCameraBlock.Mount)this.m_58900_().m_61143_(SecurityCameraBlock.MOUNT);
   }

   private Direction facing() {
      return (Direction)this.m_58900_().m_61143_(SecurityCameraBlock.FACING);
   }

   public float baseYaw() {
      return this.facing().m_122435_();
   }

   public float pitch() {
      return this.mount() == SecurityCameraBlock.Mount.CEILING ? 35.0F : 20.0F;
   }

   public Vec3 pivot() {
      double dx = 0.0;
      double dy;
      double dz;
      if (this.mount() == SecurityCameraBlock.Mount.CEILING) {
         dy = 2.5;
         dz = 0.0;
      } else {
         dy = 0.5;
         dz = 1.5;
      }

      double rx;
      double rz;
      switch (this.facing()) {
         case EAST:
            rx = -dz;
            rz = dx;
            break;
         case SOUTH:
            rx = -dx;
            rz = -dz;
            break;
         case WEST:
            rx = dz;
            rz = -dx;
            break;
         default:
            rx = dx;
            rz = dz;
      }

      return new Vec3(this.f_58858_.m_123341_() + 0.5 + rx / 16.0, this.f_58858_.m_123342_() + 0.5 + dy / 16.0, this.f_58858_.m_123343_() + 0.5 + rz / 16.0);
   }

   public float currentYaw(Level level, float partialTick) {
      float base = this.baseYaw();
      if (!this.rotate) {
         return base;
      } else {
         long game = level.m_46467_();
         if (this.arc == null || game - this.arcTick >= 20L || game < this.arcTick) {
            this.arc = this.computeArc(level);
            this.arcTick = game;
         }

         double offset = (this.f_58858_.m_121878_() & 65535L) * 7.0;
         return CameraSweep.yaw(this.arc, base, true, (double)game + partialTick, offset);
      }
   }

   private CameraSweep.Arc computeArc(Level level) {
      float base = this.baseYaw();
      if (this.mount() != SecurityCameraBlock.Mount.CEILING) {
         Direction minus = Direction.m_122364_(base - 90.0F);
         Direction plus = Direction.m_122364_(base + 90.0F);
         return CameraSweep.wallArc(base, solid(level, this.f_58858_.m_121945_(minus)), solid(level, this.f_58858_.m_121945_(plus)));
      } else {
         boolean[] blocked = new boolean[4];

         for (int d = 0; d < 4; d++) {
            Direction dir = Direction.m_122407_(d);
            blocked[d] = solid(level, this.f_58858_.m_121945_(dir));
         }

         return CameraSweep.ceilingArc(blocked, base);
      }
   }

   private static boolean solid(Level level, BlockPos pos) {
      return level.m_8055_(pos).m_280555_();
   }

   public Vec3 lensPosition(float yaw) {
      double yawRad = Math.toRadians(yaw);
      double pitchRad = Math.toRadians(this.pitch());
      Vec3 p = this.pivot();
      double h = Math.cos(pitchRad) * 0.45;
      return new Vec3(p.f_82479_ - Math.sin(yawRad) * h, p.f_82480_ - Math.sin(pitchRad) * 0.45, p.f_82481_ + Math.cos(yawRad) * h);
   }

   public boolean isNightVision() {
      return this.night;
   }

   public boolean updateNight(Level level) {
      long game = level.m_46467_();
      if (game - this.nightTick < 10L && game >= this.nightTick) {
         return false;
      } else {
         this.nightTick = game;
         int brightness = level.m_45524_(this.f_58858_, level.m_7445_());
         boolean next = CameraNight.next(this.night, Mth.m_14045_(brightness, 0, 15), level.m_46468_());
         boolean changed = next != this.night && this.nightInit;
         this.night = next;
         this.nightInit = true;
         return changed;
      }
   }
}
