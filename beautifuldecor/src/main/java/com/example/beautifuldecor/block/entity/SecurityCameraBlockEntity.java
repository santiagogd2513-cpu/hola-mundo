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
      CameraInfo info = SecurityCameraHub.get(level).register(this.worldPosition, newName, newDescription, newRotate);
      info.set(newName, newDescription, newRotate);
      this.name = info.name();
      this.description = info.description();
      this.rotate = info.rotate();
      this.setChanged();
      level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      SecurityCameraHub.get(level).changed(level, this.worldPosition);
   }

   public void onLoad() {
      super.onLoad();
      if (this.level instanceof ServerLevel sl) {
         SecurityCameraHub hub = SecurityCameraHub.get(sl);
         if (!hub.contains(this.worldPosition)) {
            CameraInfo info = hub.register(this.worldPosition, this.name, this.description, this.rotate);
            this.name = info.name();
            this.setChanged();
            hub.changed(sl, this.worldPosition);
         }
      } else if (this.level != null && this.level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CLIENT.add(this));
      }
   }

   public void setRemoved() {
      if (this.level != null && this.level.isClientSide) {
         CLIENT.remove(this);
      }

      super.setRemoved();
   }

   public void onChunkUnloaded() {
      CLIENT.remove(this);
      super.onChunkUnloaded();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putString("Name", this.name);
      tag.putString("Desc", this.description);
      tag.putBoolean("Rotate", this.rotate);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.name = CameraInfo.clean(tag.getString("Name"), 32);
      this.description = CameraInfo.clean(tag.getString("Desc"), 120);
      this.rotate = tag.getBoolean("Rotate");
   }

   public CompoundTag getUpdateTag() {
      CompoundTag tag = super.getUpdateTag();
      this.saveAdditional(tag);
      return tag;
   }

   public void handleUpdateTag(CompoundTag tag) {
      this.load(tag);
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
      CompoundTag tag = pkt.getTag();
      if (tag != null) {
         this.load(tag);
         this.arcTick = -9223372036854775808L;
      }
   }

   private SecurityCameraBlock.Mount mount() {
      return (SecurityCameraBlock.Mount)this.getBlockState().getValue(SecurityCameraBlock.MOUNT);
   }

   private Direction facing() {
      return (Direction)this.getBlockState().getValue(SecurityCameraBlock.FACING);
   }

   public float baseYaw() {
      return this.facing().toYRot();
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

      return new Vec3(this.worldPosition.getX() + 0.5 + rx / 16.0, this.worldPosition.getY() + 0.5 + dy / 16.0, this.worldPosition.getZ() + 0.5 + rz / 16.0);
   }

   public float currentYaw(Level level, float partialTick) {
      float base = this.baseYaw();
      if (!this.rotate) {
         return base;
      } else {
         long game = level.getGameTime();
         if (this.arc == null || game - this.arcTick >= 20L || game < this.arcTick) {
            this.arc = this.computeArc(level);
            this.arcTick = game;
         }

         double offset = (this.worldPosition.asLong() & 65535L) * 7.0;
         return CameraSweep.yaw(this.arc, base, true, (double)game + partialTick, offset);
      }
   }

   private CameraSweep.Arc computeArc(Level level) {
      float base = this.baseYaw();
      if (this.mount() != SecurityCameraBlock.Mount.CEILING) {
         Direction minus = Direction.fromYRot(base - 90.0F);
         Direction plus = Direction.fromYRot(base + 90.0F);
         return CameraSweep.wallArc(base, solid(level, this.worldPosition.relative(minus)), solid(level, this.worldPosition.relative(plus)));
      } else {
         boolean[] blocked = new boolean[4];

         for (int d = 0; d < 4; d++) {
            Direction dir = Direction.from2DDataValue(d);
            blocked[d] = solid(level, this.worldPosition.relative(dir));
         }

         return CameraSweep.ceilingArc(blocked, base);
      }
   }

   private static boolean solid(Level level, BlockPos pos) {
      return level.getBlockState(pos).blocksMotion();
   }

   public Vec3 lensPosition(float yaw) {
      double yawRad = Math.toRadians(yaw);
      double pitchRad = Math.toRadians(this.pitch());
      Vec3 p = this.pivot();
      double h = Math.cos(pitchRad) * 0.45;
      return new Vec3(p.x - Math.sin(yawRad) * h, p.y - Math.sin(pitchRad) * 0.45, p.z + Math.cos(yawRad) * h);
   }

   public boolean isNightVision() {
      return this.night;
   }

   public boolean updateNight(Level level) {
      long game = level.getGameTime();
      if (game - this.nightTick < 10L && game >= this.nightTick) {
         return false;
      } else {
         this.nightTick = game;
         int brightness = level.getRawBrightness(this.worldPosition, level.getSkyDarken());
         boolean next = CameraNight.next(this.night, Mth.clamp(brightness, 0, 15), level.getDayTime());
         boolean changed = next != this.night && this.nightInit;
         this.night = next;
         this.nightInit = true;
         return changed;
      }
   }
}
