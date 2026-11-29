package com.example.beautifuldecor.entity;

import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

public interface FuelVehicle extends HoseTarget {
   @Nullable
   FuelVehicle.Spec fuelSpec();

   int fuelRaw();

   void setFuelRaw(int var1);

   default int fuel() {
      FuelVehicle.Spec s = this.fuelSpec();
      if (s == null) {
         return 0;
      } else {
         int raw = this.fuelRaw();
         return raw < 0 ? s.capacity() : Math.min(raw, s.capacity());
      }
   }

   default void setFuel(int mb) {
      FuelVehicle.Spec s = this.fuelSpec();
      if (s != null) {
         this.setFuelRaw(Math.max(0, Math.min(s.capacity(), mb)));
      }
   }

   default boolean fuelEmpty() {
      return this.fuelSpec() != null && this.fuel() <= 0;
   }

   @Override
   default boolean acceptsHose() {
      return this.fuelSpec() != null;
   }

   @Override
   default boolean hoseAccepts(FluidStack stack) {
      FuelVehicle.Spec s = this.fuelSpec();
      return s != null && !stack.isEmpty() && stack.getFluid() == s.fluid().get();
   }

   @Override
   default int hoseFill(FluidStack stack, boolean simulate) {
      FuelVehicle.Spec s = this.fuelSpec();
      if (s != null && this.hoseAccepts(stack)) {
         int in = Math.max(0, Math.min(s.capacity() - this.fuel(), stack.getAmount()));
         if (!simulate && in > 0) {
            this.setFuel(this.fuel() + in);
         }

         return in;
      } else {
         return 0;
      }
   }

   @Override
   default FluidStack hoseDrain(int max, boolean simulate) {
      return FluidStack.EMPTY;
   }

   @Override
   default Vec3 hosePort(float partialTick) {
      Entity e = (Entity)this;
      Vec3 p = e.m_20318_(partialTick);
      double yaw = Math.toRadians(e.m_5675_(partialTick));
      double side = Math.max(0.5, Math.min(1.6, e.m_20205_() * 0.5)) + 0.05;
      return new Vec3(p.f_82479_ - Math.cos(yaw) * side, p.f_82480_ + Math.min(1.0, e.m_20206_() * 0.5), p.f_82481_ - Math.sin(yaw) * side);
   }

   public record Spec(Supplier<Fluid> fluid, int capacity, double minutesFull) {
   }
}
