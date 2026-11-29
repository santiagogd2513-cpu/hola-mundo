package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.FuelPumpBlock;
import com.example.beautifuldecor.entity.HoseTarget;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModFluids;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public class FuelPumpBlockEntity extends BlockEntity implements HoseTarget {
   public static final int CAPACITY = 16000;
   private final FluidTank gasoline = new FluidTank(16000, fs -> fs.getFluid() == ModFluids.GASOLINE.get()) {
      protected void onContentsChanged() {
         FuelPumpBlockEntity.this.setChanged();
      }
   };
   private final FluidTank diesel = new FluidTank(16000, fs -> fs.getFluid() == ModFluids.DIESEL.get()) {
      protected void onContentsChanged() {
         FuelPumpBlockEntity.this.setChanged();
      }
   };
   private final IFluidHandler handler = new IFluidHandler() {
      public int getTanks() {
         return 2;
      }

      @Nonnull
      public FluidStack getFluidInTank(int tank) {
         return (tank == 0 ? FuelPumpBlockEntity.this.gasoline : FuelPumpBlockEntity.this.diesel).getFluid();
      }

      public int getTankCapacity(int tank) {
         return 16000;
      }

      public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
         return stack.getFluid() == (tank == 0 ? (ForgeFlowingFluid)ModFluids.GASOLINE.get() : (ForgeFlowingFluid)ModFluids.DIESEL.get());
      }

      public int fill(FluidStack resource, FluidAction action) {
         FluidTank t = FuelPumpBlockEntity.this.tankFor(resource.getFluid());
         return t == null ? 0 : t.fill(resource, action);
      }

      @Nonnull
      public FluidStack drain(FluidStack resource, FluidAction action) {
         FluidTank t = FuelPumpBlockEntity.this.tankFor(resource.getFluid());
         return t == null ? FluidStack.EMPTY : t.drain(resource, action);
      }

      @Nonnull
      public FluidStack drain(int maxDrain, FluidAction action) {
         FluidTank t = FuelPumpBlockEntity.this.gasoline.isEmpty() ? FuelPumpBlockEntity.this.diesel : FuelPumpBlockEntity.this.gasoline;
         return t.drain(maxDrain, action);
      }
   };
   private final LazyOptional<IFluidHandler> holder = LazyOptional.of(() -> this.handler);

   public FuelPumpBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.FUEL_PUMP.get(), pos, state);
   }

   @Nullable
   private FluidTank tankFor(Fluid fluid) {
      if (fluid == ModFluids.GASOLINE.get()) {
         return this.gasoline;
      } else {
         return fluid == ModFluids.DIESEL.get() ? this.diesel : null;
      }
   }

   public IFluidHandler handler() {
      return this.handler;
   }

   public int amountGasoline() {
      return this.gasoline.getFluidAmount();
   }

   public int amountDiesel() {
      return this.diesel.getFluidAmount();
   }

   public int amountOf(Fluid fluid) {
      FluidTank t = this.tankFor(fluid);
      return t == null ? 0 : t.getFluidAmount();
   }

   private Direction facing() {
      BlockState s = this.getBlockState();
      return s.hasProperty(FuelPumpBlock.FACING) ? (Direction)s.getValue(FuelPumpBlock.FACING) : Direction.NORTH;
   }

   public Vec3 holster(boolean diesel) {
      Direction f = this.facing();
      Direction right = f.getCounterClockWise();
      double side = diesel ? 0.2 : -0.2;
      return new Vec3(
         this.worldPosition.getX() + 0.5 + f.getStepX() * 0.33 + right.getStepX() * side,
         this.worldPosition.getY() + 0.5,
         this.worldPosition.getZ() + 0.5 + f.getStepZ() * 0.33 + right.getStepZ() * side
      );
   }

   @Override
   public Vec3 hosePort(float partialTick) {
      Direction back = this.facing().getOpposite();
      return new Vec3(
         this.worldPosition.getX() + 0.5 + back.getStepX() * 0.42, this.worldPosition.getY() + 0.45, this.worldPosition.getZ() + 0.5 + back.getStepZ() * 0.42
      );
   }

   @Override
   public boolean acceptsHose() {
      return true;
   }

   @Override
   public boolean hoseAccepts(FluidStack stack) {
      return !stack.isEmpty() && this.tankFor(stack.getFluid()) != null;
   }

   @Override
   public int hoseFill(FluidStack stack, boolean simulate) {
      FluidTank t = this.tankFor(stack.getFluid());
      return t == null ? 0 : t.fill(stack, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
   }

   @Override
   public FluidStack hoseDrain(int max, boolean simulate) {
      return this.handler.drain(max, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
   }

   @Override
   public FluidStack hoseDrainFluid(Fluid fluid, int max, boolean simulate) {
      FluidTank t = this.tankFor(fluid);
      return t == null ? FluidStack.EMPTY : t.drain(max, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("Gasoline", this.gasoline.getFluidAmount());
      tag.putInt("Diesel", this.diesel.getFluidAmount());
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      int g = Math.max(0, Math.min(16000, tag.getInt("Gasoline")));
      int d = Math.max(0, Math.min(16000, tag.getInt("Diesel")));
      this.gasoline.setFluid(g > 0 ? new FluidStack((Fluid)ModFluids.GASOLINE.get(), g) : FluidStack.EMPTY);
      this.diesel.setFluid(d > 0 ? new FluidStack((Fluid)ModFluids.DIESEL.get(), d) : FluidStack.EMPTY);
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
