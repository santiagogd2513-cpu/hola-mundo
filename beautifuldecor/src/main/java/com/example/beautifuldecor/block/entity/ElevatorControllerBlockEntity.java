package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.ElevatorControllerBlock;
import com.example.beautifuldecor.elevator.ElevatorZone;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class ElevatorControllerBlockEntity extends BlockEntity {
   public static final int MAX_WIDTH = 50;
   public static final int MAX_DEPTH = 50;
   public static final int MAX_HEIGHT = 24;
   public static final int MAX_CELLS = 60000;
   public static final float MIN_SPEED = 1.0F;
   public static final float MAX_SPEED = 20.0F;
   public static final int MAX_NAME = 24;
   public static final int MAX_OFFSET = 64;
   private int width = 3;
   private int depth = 3;
   private int height = 4;
   private float speed = 4.0F;
   private int offX;
   private int offY;
   private int offZ;
   private String floorName = "";
   private boolean cabinHere;

   public ElevatorControllerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.ELEVATOR_CONTROLLER.get(), pos, state);
   }

   public int getWidth() {
      return this.width;
   }

   public int getDepth() {
      return this.depth;
   }

   public int getHeight() {
      return this.height;
   }

   public float getSpeed() {
      return this.speed;
   }

   public int getOffsetX() {
      return this.offX;
   }

   public int getOffsetY() {
      return this.offY;
   }

   public int getOffsetZ() {
      return this.offZ;
   }

   public String getFloorName() {
      return this.floorName;
   }

   public boolean isCabinHere() {
      return this.cabinHere;
   }

   public Direction getFacing() {
      return (Direction)this.getBlockState().getValue(ElevatorControllerBlock.FACING);
   }

   public void setShape(int width, int depth, int height, float speed) {
      this.width = Mth.clamp(width, 1, 50);
      this.depth = Mth.clamp(depth, 1, 50);
      this.height = Mth.clamp(height, 1, 24);

      while (this.width * this.depth * this.height > 60000 && this.height > 1) {
         this.height--;
      }

      this.speed = Mth.clamp(speed, 1.0F, 20.0F);
      this.setChanged();
   }

   public void setOffset(int x, int y, int z) {
      this.offX = Mth.clamp(x, -64, 64);
      this.offY = Mth.clamp(y, -64, 64);
      this.offZ = Mth.clamp(z, -64, 64);
      this.setChanged();
   }

   public void setFloorName(String name) {
      String clean = name == null ? "" : name.trim();
      this.floorName = clean.length() > 24 ? clean.substring(0, 24) : clean;
      this.setChanged();
   }

   public void copyShapeFrom(ElevatorControllerBlockEntity other) {
      this.setShape(other.width, other.depth, other.height, other.speed);
      this.setOffset(other.offX, other.offY, other.offZ);
   }

   public ElevatorZone zone() {
      return ElevatorZone.of(this.worldPosition, this.getFacing(), this.width, this.depth, this.height, this.offX, this.offY, this.offZ);
   }

   public void setCabinHereSilently(boolean here) {
      this.cabinHere = here;
      this.setChanged();
   }

   public void setCabinHere(boolean here) {
      if (this.cabinHere != here) {
         this.cabinHere = here;
         this.setChanged();
         if (this.level != null && !this.level.isClientSide) {
            ElevatorZone zone = this.zone();
            this.level
               .playSound(
                  null,
                  zone.minX() + zone.sizeX() / 2.0,
                  zone.minY() + 1.0,
                  zone.minZ() + zone.sizeZ() / 2.0,
                  (SoundEvent)ModSounds.ELEVATOR_DOOR.get(),
                  SoundSource.BLOCKS,
                  0.9F,
                  here ? 1.0F : 0.9F
               );
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("Width", this.width);
      tag.putInt("Depth", this.depth);
      tag.putInt("Height", this.height);
      tag.putFloat("Speed", this.speed);
      tag.putInt("OffX", this.offX);
      tag.putInt("OffY", this.offY);
      tag.putInt("OffZ", this.offZ);
      tag.putString("FloorName", this.floorName);
      tag.putBoolean("CabinHere", this.cabinHere);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("Width")) {
         this.width = Mth.clamp(tag.getInt("Width"), 1, 50);
         this.depth = Mth.clamp(tag.getInt("Depth"), 1, 50);
         this.height = Mth.clamp(tag.getInt("Height"), 1, 24);
         this.speed = Mth.clamp(tag.getFloat("Speed"), 1.0F, 20.0F);
      }

      this.offX = Mth.clamp(tag.getInt("OffX"), -64, 64);
      this.offY = Mth.clamp(tag.getInt("OffY"), -64, 64);
      this.offZ = Mth.clamp(tag.getInt("OffZ"), -64, 64);
      this.floorName = tag.getString("FloorName");
      this.cabinHere = tag.getBoolean("CabinHere");
   }
}
