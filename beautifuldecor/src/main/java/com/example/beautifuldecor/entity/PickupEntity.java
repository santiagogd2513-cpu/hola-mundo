package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public class PickupEntity extends VehicleEntity {
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(2.0, 4.81, 0.03, 2.25);
   public static final float MAX_SPEED = 1.111F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      1.111F, 0.4F, 0.03F, 4.5F, 0.034F, 0.99F, 0.45F, 3.0F, -0.9F, 0.0F, 0.09F, 0.55F, new double[]{0.52, 1.02}, 1.9F, 140.0F, 14.0F, 0.8F, 1.5F
   );
   private static final double SEAT_SIDE = 0.42;
   private static final double SEAT_FORWARD = 0.3;
   private static final double[][] BUTTONS = new double[][]{
      {0.42, 1.09, 0.52, 0.17, 1.0}, {0.125, 1.19, 0.53, 0.1, 0.0}, {-0.125, 1.19, 0.53, 0.1, 2.0}, {-0.375, 1.19, 0.53, 0.1, 3.0}
   };
   public static final int CRANE_SKIN = 5;
   @Nullable
   public CraneOps.Job craneJob;
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      2500.0, 190000.0, 3.5, 7.5, 3.5, 1.3, 0.015, 0.9, 22.219998836517334, 8.00000011920929
   );
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.GASOLINE.get(), 8000, 40.0);

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected double cogHeight() {
      return 0.85;
   }

   public PickupEntity(EntityType<? extends PickupEntity> type, Level level) {
      super(type, level);
   }

   @Override
   public boolean hasCabButtons() {
      return true;
   }

   @Override
   public int skinCount() {
      return 6;
   }

   public boolean isCrane() {
      return this.getSkin() == 5;
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.craneJob != null) {
         CraneOps.tick(this);
      }
   }

   @Override
   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && this.craneJob != null) {
         CraneOps.release(this);
      }

      super.remove(reason);
   }

   @Override
   public int policeSkin() {
      return 1;
   }

   @Override
   public boolean skinHasSiren(int skin) {
      return skin == 1 || skin == 4 || skin == 5;
   }

   @Override
   public String skinKey(int skin) {
      return "skin.beautifuldecor.ford_f150." + skin;
   }

   @Override
   protected double[][] cabButtons() {
      return BUTTONS;
   }

   @Override
   public int storageRows() {
      return 3;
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
   protected int seatCount() {
      return 2;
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
      return 0.37;
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         int index = this.getPassengers().indexOf(passenger);
         double side = index == 0 ? 0.42 : -0.42;
         float yawRad = this.getYRot() * 0.017453292F;
         double ox = Mth.cos(yawRad) * side - Mth.sin(yawRad) * 0.3;
         double oz = Mth.sin(yawRad) * side + Mth.cos(yawRad) * 0.3;
         double y = this.getY() + this.getPassengersRidingOffset() + passenger.getMyRidingOffset();
         callback.accept(passenger, this.getX() + ox, y, this.getZ() + oz);
      }
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.PICKUP;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.FORD_F150.get());
   }
}
