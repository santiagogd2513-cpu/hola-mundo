package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public class MotorcycleEntity extends VehicleEntity {
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(0.93, 2.08, 0.07, 1.47);
   public static final float MAX_SPEED = 1.736F;
   public static final float REVERSE_SPEED = 0.35F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      1.736F, 0.35F, 0.045F, 6.0F, 0.064F, 0.988F, 0.34F, 17.0F, 2.6F, 9.0F, 0.07F, 0.6F, new double[]{0.52, 1.02}, 1.25F, 105.0F, 26.0F, 0.72F, 1.8F
   );
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      330.0, 55000.0, 7.0, 8.0, 3.0, 0.45, 0.015, 0.8, 34.719998836517334, 6.9999998807907104
   );
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.GASOLINE.get(), 4000, 45.0);
   private static final double[][] BUTTONS = new double[][]{
      {0.1875, 1.02, 0.38, 0.09, 0.0}, {-0.1875, 1.02, 0.38, 0.09, 1.0}, {0.0, 1.19, 0.36, 0.08, 2.0}, {0.0, 1.125, 0.03, 0.09, 3.0}
   };

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected int wheelCount() {
      return 2;
   }

   public MotorcycleEntity(EntityType<? extends MotorcycleEntity> type, Level level) {
      super(type, level);
   }

   @Override
   protected VehiclePhysics.Params physics() {
      return PHYSICS;
   }

   @Override
   protected VehicleEntity.Spec spec() {
      return SPEC;
   }

   @Override
   public FuelVehicle.Spec fuelSpec() {
      return FUEL_SPEC;
   }

   @Override
   protected SoundEvent getStartSound() {
      return (SoundEvent)ModSounds.MOTORCYCLE_START.get();
   }

   @Override
   public int skinCount() {
      return 3;
   }

   @Override
   public int policeSkin() {
      return 1;
   }

   @Override
   public String skinKey(int skin) {
      return "skin.beautifuldecor.motorcycle." + skin;
   }

   @Override
   public boolean hasCabButtons() {
      return true;
   }

   @Override
   protected double[][] cabButtons() {
      return BUTTONS;
   }

   @Override
   protected SoundEvent getHornSound() {
      return (SoundEvent)ModSounds.MOTORCYCLE_HORN.get();
   }

   @Override
   public SoundEvent getEngineLoop() {
      return (SoundEvent)ModSounds.MOTORCYCLE_ENGINE.get();
   }

   public double getPassengersRidingOffset() {
      return 0.47;
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.MOTORCYCLE;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.MOTORCYCLE.get());
   }

   @Override
   public double[][] headlightOffsets() {
      return new double[][]{{0.0, 0.95, 0.55}};
   }
}
