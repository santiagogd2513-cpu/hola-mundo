package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public class ToyotaLandCruceroEntity extends VehicleEntity {
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(1.95, 5.0, -0.09, 2.05);
   public static final float MAX_SPEED = 1.3F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      1.3F, 0.38F, 0.032F, 4.5F, 0.046F, 0.99F, 0.375F, 2.6F, -0.9F, 0.0F, 0.09F, 0.55F, new double[]{0.52, 1.02}, 1.9F, 140.0F, 15.0F, 0.78F, 1.5F
   );
   private static final double[][] SEATS = new double[][]{
      {0.375, 0.25}, {-0.375, 0.25}, {0.375, -0.6}, {0.0, -0.6}, {-0.375, -0.6}, {0.3125, -1.5}, {-0.3125, -1.5}
   };
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      2400.0, 150000.0, 3.0, 7.0, 3.3, 1.5, 0.016, 0.95, 25.999999046325684, 7.599999904632568
   );
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.GASOLINE.get(), 10000, 40.0);
   private static final double[][] BUTTONS = new double[][]{{0.375, 1.0, 0.69, 0.17, 1.0}, {0.125, 1.0625, 0.69, 0.1, 0.0}, {-0.125, 1.0625, 0.69, 0.1, 2.0}};

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected double cogHeight() {
      return 0.88;
   }

   public ToyotaLandCruceroEntity(EntityType<? extends ToyotaLandCruceroEntity> type, Level level) {
      super(type, level);
   }

   @Override
   public int storageRows() {
      return 2;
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
   public boolean hasCabButtons() {
      return true;
   }

   @Override
   protected double[][] cabButtons() {
      return BUTTONS;
   }

   @Override
   protected int seatCount() {
      return 7;
   }

   @Override
   protected SoundEvent getStartSound() {
      return (SoundEvent)ModSounds.PICKUP_START.get();
   }

   @Override
   protected SoundEvent getHornSound() {
      return (SoundEvent)ModSounds.PICKUP_HORN.get();
   }

   @Override
   public SoundEvent getEngineLoop() {
      return (SoundEvent)ModSounds.PICKUP_ENGINE.get();
   }

   @Override
   public float[] getGearFractions() {
      return new float[]{0.0F, 0.18F, 0.36F, 0.56F, 0.78F, 1.0F, 1.01F};
   }

   public double getPassengersRidingOffset() {
      return 0.095;
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         int index = Math.min(this.getPassengers().indexOf(passenger), SEATS.length - 1);
         double side = SEATS[index][0];
         double forward = SEATS[index][1];
         float yawRad = this.getYRot() * 0.017453292F;
         double ox = Mth.cos(yawRad) * side - Mth.sin(yawRad) * forward;
         double oz = Mth.sin(yawRad) * side + Mth.cos(yawRad) * forward;
         double y = this.getY() + this.getPassengersRidingOffset() + passenger.getMyRidingOffset();
         callback.accept(passenger, this.getX() + ox, y, this.getZ() + oz);
      }
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.TOYOTA_LAND_CRUCERO;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.TOYOTA_LAND_CRUCERO.get());
   }
}
