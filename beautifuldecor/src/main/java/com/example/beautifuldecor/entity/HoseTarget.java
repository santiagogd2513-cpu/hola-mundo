package com.example.beautifuldecor.entity;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

public interface HoseTarget {
   Vec3 hosePort(float var1);

   boolean acceptsHose();

   boolean hoseAccepts(FluidStack var1);

   int hoseFill(FluidStack var1, boolean var2);

   FluidStack hoseDrain(int var1, boolean var2);

   default FluidStack hoseDrainFluid(Fluid fluid, int max, boolean simulate) {
      FluidStack peek = this.hoseDrain(max, true);
      if (!peek.isEmpty() && peek.getFluid() == fluid) {
         return simulate ? peek : this.hoseDrain(max, false);
      } else {
         return FluidStack.EMPTY;
      }
   }
}
