package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.TrafficLightBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class TrafficLightBlockEntity extends BlockEntity {
   public static final int[] CYCLE_PRESETS = new int[]{200, 400, 600, 900, 1200};
   private int cycleTicks = 600;
   private int timer = 0;
   private BlockPos partner;

   public TrafficLightBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.TRAFFIC_LIGHT.get(), pos, state);
   }

   public int getCycleTicks() {
      return this.cycleTicks;
   }

   public void setCycleTicks(int ticks) {
      this.cycleTicks = ticks;
      this.m_6596_();
   }

   public BlockPos getPartner() {
      return this.partner;
   }

   public void setPartner(BlockPos pos) {
      this.partner = pos == null ? null : pos.m_7949_();
      this.m_6596_();
   }

   private boolean isDriver() {
      return this.partner == null || this.f_58858_.m_121878_() < this.partner.m_121878_();
   }

   public static void tick(Level level, BlockPos pos, BlockState state, TrafficLightBlockEntity be) {
      if (!level.f_46443_) {
         boolean synced = false;
         TrafficLightBlockEntity otherBe = null;
         if (be.partner != null && level.m_46749_(be.partner) && level.m_7702_(be.partner) instanceof TrafficLightBlockEntity ob && pos.equals(ob.getPartner())
            )
          {
            otherBe = ob;
            synced = true;
         } else if (be.partner != null) {
            be.setPartner(null);
         }

         if (synced && !be.isDriver()) {
            TrafficLightBlock.LightColor driverColor = otherBe.m_58900_().m_61138_(TrafficLightBlock.COLOR)
               ? (TrafficLightBlock.LightColor)otherBe.m_58900_().m_61143_(TrafficLightBlock.COLOR)
               : TrafficLightBlock.LightColor.RED;
            TrafficLightBlock.LightColor mine = driverColor == TrafficLightBlock.LightColor.RED
               ? TrafficLightBlock.LightColor.GREEN
               : TrafficLightBlock.LightColor.RED;
            if (state.m_61143_(TrafficLightBlock.COLOR) != mine) {
               level.m_7731_(pos, (BlockState)state.m_61124_(TrafficLightBlock.COLOR, mine), 3);
            }

            be.timer = 0;
         } else {
            be.timer++;
            if (be.timer >= Math.max(40, be.cycleTicks)) {
               be.timer = 0;
               TrafficLightBlock.LightColor current = (TrafficLightBlock.LightColor)state.m_61143_(TrafficLightBlock.COLOR);

               level.m_7731_(pos, (BlockState)state.m_61124_(TrafficLightBlock.COLOR, switch (current) {
                  case RED -> TrafficLightBlock.LightColor.GREEN;
                  case GREEN -> TrafficLightBlock.LightColor.YELLOW;
                  default -> TrafficLightBlock.LightColor.RED;
               }), 3);
               TrafficLightBlock.playChangeSound(level, pos);
            }
         }
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("Timer", this.timer);
      tag.m_128405_("CycleTicks", this.cycleTicks);
      if (this.partner != null) {
         tag.m_128356_("PartnerPos", this.partner.m_121878_());
      }
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.timer = tag.m_128451_("Timer");
      this.cycleTicks = tag.m_128441_("CycleTicks") ? tag.m_128451_("CycleTicks") : 600;
      this.partner = tag.m_128441_("PartnerPos") ? BlockPos.m_122022_(tag.m_128454_("PartnerPos")) : null;
   }
}
