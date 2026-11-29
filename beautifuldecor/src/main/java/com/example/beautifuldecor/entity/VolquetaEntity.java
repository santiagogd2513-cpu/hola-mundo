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

public class VolquetaEntity extends BulkTruckEntity {
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(2.1, 6.4, -0.16, 2.6);
   public static final float MAX_SPEED = 0.7F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      0.7F, 0.3F, 0.018F, 3.6F, 0.03F, 0.99F, 0.5F, 2.0F, -0.9F, 0.0F, 0.09F, 0.55F, new double[]{0.52, 1.02}, 2.2F, 140.0F, 10.0F, 0.7F, 1.3F
   );
   private static final double[][] SEATS = new double[][]{{0.4375, 1.875}, {-0.4375, 1.875}};
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      9000.0, 260000.0, 2.0, 6.0, 3.0, 1.9, 0.017, 0.8, 13.999999761581421, 6.000000238418579
   );
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.DIESEL.get(), 24000, 60.0);
   private static final double[][] BUTTONS = new double[][]{
      {0.4375, 1.625, 2.125, 0.17, 1.0}, {0.125, 1.625, 2.28, 0.1, 0.0}, {-0.125, 1.625, 2.28, 0.1, 2.0}, {-0.375, 1.625, 2.28, 0.1, 10.0}
   };

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected double cogHeight() {
      return 1.2;
   }

   public VolquetaEntity(EntityType<? extends VolquetaEntity> type, Level level) {
      super(type, level);
   }

   @Override
   public int storageRows() {
      return 0;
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
      return 2;
   }

   @Override
   protected SoundEvent getStartSound() {
      return (SoundEvent)ModSounds.DELIVERY_TRUCK_START.get();
   }

   @Override
   protected SoundEvent getHornSound() {
      return (SoundEvent)ModSounds.DELIVERY_TRUCK_HORN.get();
   }

   @Override
   public SoundEvent getEngineLoop() {
      return (SoundEvent)ModSounds.DELIVERY_TRUCK_ENGINE.get();
   }

   @Override
   public float[] getGearFractions() {
      return new float[]{0.0F, 0.18F, 0.36F, 0.56F, 0.78F, 1.0F, 1.01F};
   }

   public double getPassengersRidingOffset() {
      return 0.72;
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
      return VehiclePaint.Kind.VOLQUETA;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.VOLQUETA.get());
   }

   @Override
   public int capacity() {
      return 1280;
   }

   @Override
   protected boolean accepts(int kind) {
      return kind != 0;
   }

   @Override
   protected boolean releaseReady() {
      return this.getTilt(1.0F) > 0.75F;
   }

   @Override
   protected double releaseDistance() {
      return 3.5;
   }
}
