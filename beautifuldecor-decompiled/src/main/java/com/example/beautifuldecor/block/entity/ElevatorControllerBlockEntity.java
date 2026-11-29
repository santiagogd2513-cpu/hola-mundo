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
      return (Direction)this.m_58900_().m_61143_(ElevatorControllerBlock.FACING);
   }

   public void setShape(int width, int depth, int height, float speed) {
      this.width = Mth.m_14045_(width, 1, 50);
      this.depth = Mth.m_14045_(depth, 1, 50);
      this.height = Mth.m_14045_(height, 1, 24);

      while (this.width * this.depth * this.height > 60000 && this.height > 1) {
         this.height--;
      }

      this.speed = Mth.m_14036_(speed, 1.0F, 20.0F);
      this.m_6596_();
   }

   public void setOffset(int x, int y, int z) {
      this.offX = Mth.m_14045_(x, -64, 64);
      this.offY = Mth.m_14045_(y, -64, 64);
      this.offZ = Mth.m_14045_(z, -64, 64);
      this.m_6596_();
   }

   public void setFloorName(String name) {
      String clean = name == null ? "" : name.trim();
      this.floorName = clean.length() > 24 ? clean.substring(0, 24) : clean;
      this.m_6596_();
   }

   public void copyShapeFrom(ElevatorControllerBlockEntity other) {
      this.setShape(other.width, other.depth, other.height, other.speed);
      this.setOffset(other.offX, other.offY, other.offZ);
   }

   public ElevatorZone zone() {
      return ElevatorZone.of(this.f_58858_, this.getFacing(), this.width, this.depth, this.height, this.offX, this.offY, this.offZ);
   }

   public void setCabinHereSilently(boolean here) {
      this.cabinHere = here;
      this.m_6596_();
   }

   public void setCabinHere(boolean here) {
      if (this.cabinHere != here) {
         this.cabinHere = here;
         this.m_6596_();
         if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
            ElevatorZone zone = this.zone();
            this.f_58857_
               .m_6263_(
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

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("Width", this.width);
      tag.m_128405_("Depth", this.depth);
      tag.m_128405_("Height", this.height);
      tag.m_128350_("Speed", this.speed);
      tag.m_128405_("OffX", this.offX);
      tag.m_128405_("OffY", this.offY);
      tag.m_128405_("OffZ", this.offZ);
      tag.m_128359_("FloorName", this.floorName);
      tag.m_128379_("CabinHere", this.cabinHere);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      if (tag.m_128441_("Width")) {
         this.width = Mth.m_14045_(tag.m_128451_("Width"), 1, 50);
         this.depth = Mth.m_14045_(tag.m_128451_("Depth"), 1, 50);
         this.height = Mth.m_14045_(tag.m_128451_("Height"), 1, 24);
         this.speed = Mth.m_14036_(tag.m_128457_("Speed"), 1.0F, 20.0F);
      }

      this.offX = Mth.m_14045_(tag.m_128451_("OffX"), -64, 64);
      this.offY = Mth.m_14045_(tag.m_128451_("OffY"), -64, 64);
      this.offZ = Mth.m_14045_(tag.m_128451_("OffZ"), -64, 64);
      this.floorName = tag.m_128461_("FloorName");
      this.cabinHere = tag.m_128471_("CabinHere");
   }
}
