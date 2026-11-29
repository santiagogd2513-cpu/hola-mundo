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

public class FurdNoFiestaEntity extends VehicleEntity {
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(1.75, 4.0, 0.06, 1.56);
   public static final float MAX_SPEED = 1.39F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      1.39F, 0.4F, 0.04F, 5.0F, 0.052F, 0.99F, 0.31F, 3.0F, -0.9F, 0.0F, 0.09F, 0.55F, new double[]{0.52, 1.02}, 1.9F, 140.0F, 16.0F, 0.85F, 1.7F
   );
   private static final double[][] SEATS = new double[][]{{0.375, -0.125}, {-0.375, -0.125}, {0.375, -0.8125}, {0.0, -0.8125}, {-0.375, -0.8125}};
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      1150.0, 70000.0, 4.0, 8.5, 3.8, 0.7, 0.013, 1.0, 27.799999713897705, 8.00000011920929
   );
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.GASOLINE.get(), 6000, 35.0);
   private static final double[][] BUTTONS = new double[][]{{0.375, 0.72, 0.19, 0.15, 1.0}, {0.125, 0.625, 0.22, 0.09, 0.0}, {-0.125, 0.625, 0.22, 0.09, 2.0}};

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected double cogHeight() {
      return 0.55;
   }

   public FurdNoFiestaEntity(EntityType<? extends FurdNoFiestaEntity> type, Level level) {
      super(type, level);
   }

   @Override
   public int storageRows() {
      return 1;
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
      return 5;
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
      return new float[]{0.0F, 0.15F, 0.32F, 0.52F, 0.76F, 1.0F, 1.01F};
   }

   public double getPassengersRidingOffset() {
      return 0.03;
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
      return VehiclePaint.Kind.FURD_NOFIESTA;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.FURD_NOFIESTA.get());
   }
}
