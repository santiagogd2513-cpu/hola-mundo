package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class StationControllerBlockEntity extends BlockEntity {
   public static final int MAX_NAME = 24;
   public static final int MAX_DWELL = 600;
   private String stationName = "";
   private int dwellSec = 20;
   private int departKmh = 40;
   private int travelKmh = 80;
   private int openHour = 0;
   private int closeHour = 24;

   public StationControllerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.STATION_CONTROLLER.get(), pos, state);
   }

   public String getStationName() {
      return this.stationName;
   }

   public int getDwellSec() {
      return this.dwellSec;
   }

   public int getDepartKmh() {
      return this.departKmh;
   }

   public int getTravelKmh() {
      return this.travelKmh;
   }

   public int getOpenHour() {
      return this.openHour;
   }

   public int getCloseHour() {
      return this.closeHour;
   }

   public void apply(String name, int dwell, int depart, int travel, int open, int close) {
      this.stationName = name == null ? "" : name.trim().substring(0, Math.min(name.trim().length(), 24));
      this.dwellSec = Mth.clamp(dwell, 1, 600);
      this.departKmh = Mth.clamp(depart, 5, 300);
      this.travelKmh = Mth.clamp(travel, 5, 300);
      this.openHour = Mth.clamp(open, 0, 24);
      this.closeHour = Mth.clamp(close, 0, 24);
      this.setChanged();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putString("Name", this.stationName);
      tag.putInt("Dwell", this.dwellSec);
      tag.putInt("Depart", this.departKmh);
      tag.putInt("Travel", this.travelKmh);
      tag.putInt("Open", this.openHour);
      tag.putInt("Close", this.closeHour);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.stationName = tag.getString("Name");
      if (tag.contains("Dwell")) {
         this.dwellSec = Mth.clamp(tag.getInt("Dwell"), 1, 600);
         this.departKmh = Mth.clamp(tag.getInt("Depart"), 5, 300);
         this.travelKmh = Mth.clamp(tag.getInt("Travel"), 5, 300);
         this.openHour = Mth.clamp(tag.getInt("Open"), 0, 24);
         this.closeHour = Mth.clamp(tag.getInt("Close"), 0, 24);
      }
   }
}
