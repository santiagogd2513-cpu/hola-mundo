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
      this.setChanged();
   }

   public BlockPos getPartner() {
      return this.partner;
   }

   public void setPartner(BlockPos pos) {
      this.partner = pos == null ? null : pos.immutable();
      this.setChanged();
   }

   private boolean isDriver() {
      return this.partner == null || this.worldPosition.asLong() < this.partner.asLong();
   }

   public static void tick(Level level, BlockPos pos, BlockState state, TrafficLightBlockEntity be) {
      if (!level.isClientSide) {
         boolean synced = false;
         TrafficLightBlockEntity otherBe = null;
         if (be.partner != null && level.isLoaded(be.partner) && level.getBlockEntity(be.partner) instanceof TrafficLightBlockEntity ob && pos.equals(ob.getPartner())
            )
          {
            otherBe = ob;
            synced = true;
         } else if (be.partner != null) {
            be.setPartner(null);
         }

         if (synced && !be.isDriver()) {
            TrafficLightBlock.LightColor driverColor = otherBe.getBlockState().hasProperty(TrafficLightBlock.COLOR)
               ? (TrafficLightBlock.LightColor)otherBe.getBlockState().getValue(TrafficLightBlock.COLOR)
               : TrafficLightBlock.LightColor.RED;
            TrafficLightBlock.LightColor mine = driverColor == TrafficLightBlock.LightColor.RED
               ? TrafficLightBlock.LightColor.GREEN
               : TrafficLightBlock.LightColor.RED;
            if (state.getValue(TrafficLightBlock.COLOR) != mine) {
               level.setBlock(pos, (BlockState)state.setValue(TrafficLightBlock.COLOR, mine), 3);
            }

            be.timer = 0;
         } else {
            be.timer++;
            if (be.timer >= Math.max(40, be.cycleTicks)) {
               be.timer = 0;
               TrafficLightBlock.LightColor current = (TrafficLightBlock.LightColor)state.getValue(TrafficLightBlock.COLOR);

               level.setBlock(pos, (BlockState)state.setValue(TrafficLightBlock.COLOR, switch (current) {
                  case RED -> TrafficLightBlock.LightColor.GREEN;
                  case GREEN -> TrafficLightBlock.LightColor.YELLOW;
                  default -> TrafficLightBlock.LightColor.RED;
               }), 3);
               TrafficLightBlock.playChangeSound(level, pos);
            }
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("Timer", this.timer);
      tag.putInt("CycleTicks", this.cycleTicks);
      if (this.partner != null) {
         tag.putLong("PartnerPos", this.partner.asLong());
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.timer = tag.getInt("Timer");
      this.cycleTicks = tag.contains("CycleTicks") ? tag.getInt("CycleTicks") : 600;
      this.partner = tag.contains("PartnerPos") ? BlockPos.of(tag.getLong("PartnerPos")) : null;
   }
}
