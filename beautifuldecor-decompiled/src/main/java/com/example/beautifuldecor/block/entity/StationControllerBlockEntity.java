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
      this.dwellSec = Mth.m_14045_(dwell, 1, 600);
      this.departKmh = Mth.m_14045_(depart, 5, 300);
      this.travelKmh = Mth.m_14045_(travel, 5, 300);
      this.openHour = Mth.m_14045_(open, 0, 24);
      this.closeHour = Mth.m_14045_(close, 0, 24);
      this.m_6596_();
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128359_("Name", this.stationName);
      tag.m_128405_("Dwell", this.dwellSec);
      tag.m_128405_("Depart", this.departKmh);
      tag.m_128405_("Travel", this.travelKmh);
      tag.m_128405_("Open", this.openHour);
      tag.m_128405_("Close", this.closeHour);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.stationName = tag.m_128461_("Name");
      if (tag.m_128441_("Dwell")) {
         this.dwellSec = Mth.m_14045_(tag.m_128451_("Dwell"), 1, 600);
         this.departKmh = Mth.m_14045_(tag.m_128451_("Depart"), 5, 300);
         this.travelKmh = Mth.m_14045_(tag.m_128451_("Travel"), 5, 300);
         this.openHour = Mth.m_14045_(tag.m_128451_("Open"), 0, 24);
         this.closeHour = Mth.m_14045_(tag.m_128451_("Close"), 0, 24);
      }
   }
}
