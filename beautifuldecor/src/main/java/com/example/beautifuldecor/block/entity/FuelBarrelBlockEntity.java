package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.FuelBarrelBlock;
import com.example.beautifuldecor.entity.HoseTarget;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.function.Predicate;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public class FuelBarrelBlockEntity extends BlockEntity implements HoseTarget {
   public static final int CAPACITY = 4000;
   private final Fluid fluid;
   private final FluidTank tank;
   private final LazyOptional<FluidTank> holder;

   public FuelBarrelBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.FUEL_BARREL.get(), pos, state);
      this.fluid = (Fluid)(state.getBlock() instanceof FuelBarrelBlock barrel ? barrel.fluid() : Fluids.WATER);
      this.tank = new FluidTank(4000, fs -> fs.getFluid() == this.fluid) {
         protected void onContentsChanged() {
            FuelBarrelBlockEntity.this.setChanged();
         }
      };
      this.tank.setFluid(new FluidStack(this.fluid, 4000));
      this.holder = LazyOptional.of(() -> this.tank);
   }

   public Fluid fluid() {
      return this.fluid;
   }

   public FluidTank tank() {
      return this.tank;
   }

   public int amount() {
      return this.tank.getFluidAmount();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("Amount", this.tank.getFluidAmount());
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("Amount")) {
         int amount = Math.max(0, Math.min(4000, tag.getInt("Amount")));
         this.tank.setFluid(amount > 0 ? new FluidStack(this.fluid, amount) : FluidStack.EMPTY);
      }
   }

   @Override
   public Vec3 hosePort(float partialTick) {
      return new Vec3(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.8, this.worldPosition.getZ() + 0.5);
   }

   @Override
   public boolean acceptsHose() {
      return true;
   }

   @Override
   public boolean hoseAccepts(FluidStack stack) {
      return !stack.isEmpty() && stack.getFluid() == this.fluid;
   }

   @Override
   public int hoseFill(FluidStack stack, boolean simulate) {
      return this.hoseAccepts(stack) ? this.tank.fill(stack, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE) : 0;
   }

   @Override
   public FluidStack hoseDrain(int max, boolean simulate) {
      return this.tank.drain(max, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
   }

   @Nonnull
   public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
      return cap == ForgeCapabilities.FLUID_HANDLER ? this.holder.cast() : super.getCapability(cap, side);
   }

   public void invalidateCaps() {
      super.invalidateCaps();
      this.holder.invalidate();
   }
}
