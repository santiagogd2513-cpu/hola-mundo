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

public class SupercarEntity extends VehicleEntity {
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(2.25, 4.94, -0.03, 1.56);
   public static final float MAX_SPEED = 6.0F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      6.0F, 0.5F, 0.22F, 5.5F, 0.46F, 0.99F, 0.34F, 1.5F, -0.5F, 0.0F, 0.09F, 0.45F, new double[]{0.52, 1.02}, 1.9F, 140.0F, 30.0F, 0.7F, 2.0F
   );
   private static final double SEAT_SIDE = 0.40625;
   private static final double SEAT_FORWARD = -0.3125;
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(1900.0, 850000.0, 9.0, 11.0, 4.0, 0.7, 0.012, 1.0, 120.0, 10.0);
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.GASOLINE.get(), 8000, 25.0);
   private static final double[][] BUTTONS = new double[][]{
      {0.406, 0.72, 0.19, 0.15, 1.0}, {0.125, 0.56, 0.22, 0.09, 0.0}, {-0.125, 0.56, 0.22, 0.09, 2.0}, {-0.3125, 0.56, 0.22, 0.09, 3.0}
   };

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected double cogHeight() {
      return 0.45;
   }

   public SupercarEntity(EntityType<? extends SupercarEntity> type, Level level) {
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
   public int skinCount() {
      return 5;
   }

   @Override
   public int policeSkin() {
      return 2;
   }

   @Override
   public String skinKey(int skin) {
      return "skin.beautifuldecor.bugotti_chillon." + skin;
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
      return (SoundEvent)ModSounds.BUGOTTI_CHILLON_START.get();
   }

   @Override
   protected SoundEvent getHornSound() {
      return (SoundEvent)ModSounds.BUGOTTI_CHILLON_HORN.get();
   }

   @Override
   public SoundEvent getEngineLoop() {
      return (SoundEvent)ModSounds.BUGOTTI_CHILLON_ENGINE.get();
   }

   @Override
   public float[] getGearFractions() {
      return new float[]{0.0F, 0.1F, 0.2F, 0.32F, 0.46F, 0.62F, 0.8F, 1.0F, 1.01F};
   }

   public double getPassengersRidingOffset() {
      return -0.03;
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         int index = this.getPassengers().indexOf(passenger);
         double side = index == 0 ? 0.40625 : -0.40625;
         float yawRad = this.getYRot() * 0.017453292F;
         double ox = Mth.cos(yawRad) * side - Mth.sin(yawRad) * -0.3125;
         double oz = Mth.sin(yawRad) * side + Mth.cos(yawRad) * -0.3125;
         double y = this.getY() + this.getPassengersRidingOffset() + passenger.getMyRidingOffset();
         callback.accept(passenger, this.getX() + ox, y, this.getZ() + oz);
      }
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.SUPERCAR;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.BUGOTTI_CHILLON.get());
   }
}
