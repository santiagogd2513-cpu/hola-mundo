package com.example.beautifuldecor.init;

import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.fluids.FluidType.Properties;
import net.minecraftforge.fluids.ForgeFlowingFluid.Flowing;
import net.minecraftforge.fluids.ForgeFlowingFluid.Source;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries.Keys;

public final class ModFluids {
   public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(Keys.FLUID_TYPES, "beautifuldecor");
   public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, "beautifuldecor");
   public static final RegistryObject<FluidType> GASOLINE_TYPE = FLUID_TYPES.register(
      "gasoline", () -> new FluidType(Properties.create().descriptionId("fluid_type.beautifuldecor.gasoline").density(750).viscosity(600))
   );
   public static final RegistryObject<FluidType> DIESEL_TYPE = FLUID_TYPES.register(
      "diesel", () -> new FluidType(Properties.create().descriptionId("fluid_type.beautifuldecor.diesel").density(830).viscosity(2400))
   );
   public static final RegistryObject<FluidType> OIL_TYPE = FLUID_TYPES.register(
      "oil", () -> new FluidType(Properties.create().descriptionId("fluid_type.beautifuldecor.oil").density(900).viscosity(6000))
   );
   public static final RegistryObject<FluidType> AVIATION_TYPE = FLUID_TYPES.register(
      "aviation", () -> new FluidType(Properties.create().descriptionId("fluid_type.beautifuldecor.aviation").density(800).viscosity(1000))
   );
   public static final RegistryObject<ForgeFlowingFluid> GASOLINE = FLUIDS.register("gasoline", () -> new Source(gasoline()));
   public static final RegistryObject<ForgeFlowingFluid> GASOLINE_FLOWING = FLUIDS.register("gasoline_flowing", () -> new Flowing(gasoline()));
   public static final RegistryObject<ForgeFlowingFluid> DIESEL = FLUIDS.register("diesel", () -> new Source(diesel()));
   public static final RegistryObject<ForgeFlowingFluid> DIESEL_FLOWING = FLUIDS.register("diesel_flowing", () -> new Flowing(diesel()));
   public static final RegistryObject<ForgeFlowingFluid> OIL = FLUIDS.register("oil", () -> new Source(oil()));
   public static final RegistryObject<ForgeFlowingFluid> OIL_FLOWING = FLUIDS.register("oil_flowing", () -> new Flowing(oil()));
   public static final RegistryObject<ForgeFlowingFluid> AVIATION = FLUIDS.register("aviation", () -> new Source(aviation()));
   public static final RegistryObject<ForgeFlowingFluid> AVIATION_FLOWING = FLUIDS.register("aviation_flowing", () -> new Flowing(aviation()));

   private static net.minecraftforge.fluids.ForgeFlowingFluid.Properties aviation() {
      return new net.minecraftforge.fluids.ForgeFlowingFluid.Properties(AVIATION_TYPE, AVIATION, AVIATION_FLOWING);
   }

   private static net.minecraftforge.fluids.ForgeFlowingFluid.Properties gasoline() {
      return new net.minecraftforge.fluids.ForgeFlowingFluid.Properties(GASOLINE_TYPE, GASOLINE, GASOLINE_FLOWING);
   }

   private static net.minecraftforge.fluids.ForgeFlowingFluid.Properties diesel() {
      return new net.minecraftforge.fluids.ForgeFlowingFluid.Properties(DIESEL_TYPE, DIESEL, DIESEL_FLOWING);
   }

   private static net.minecraftforge.fluids.ForgeFlowingFluid.Properties oil() {
      return new net.minecraftforge.fluids.ForgeFlowingFluid.Properties(OIL_TYPE, OIL, OIL_FLOWING);
   }

   private ModFluids() {
   }

   public static void register(IEventBus eventBus) {
      FLUID_TYPES.register(eventBus);
      FLUIDS.register(eventBus);
   }
}
