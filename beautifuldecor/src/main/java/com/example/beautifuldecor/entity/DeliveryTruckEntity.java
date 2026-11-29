package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import com.example.beautifuldecor.lottery.PrizeTruckDriver;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

public class DeliveryTruckEntity extends VehicleEntity {
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(2.12, 6.38, -1.25, 2.75);
   public static final float MAX_SPEED = 0.764F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      0.764F, 0.3F, 0.02F, 3.4F, 0.027F, 0.988F, 0.47F, 2.2F, -0.7F, 0.0F, 0.09F, 0.5F, new double[]{0.52, 1.02}, 2.2F, 140.0F, 9.0F, 0.72F, 1.28F
   );
   private static final double SEAT_SIDE = 0.4375;
   private static final double SEAT_FORWARD = 0.5625;
   public int prizeTier;
   public int prizeStage;
   public int prizeTicks;
   public UUID prizeOwner;
   public Vec3 prizeTarget = Vec3.ZERO;
   public Vec3 prizeSpawn = Vec3.ZERO;
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      7500.0, 150000.0, 1.6, 5.0, 3.0, 3.6, 0.012, 1.2, 15.27999997138977, 6.000000238418579
   );
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.DIESEL.get(), 16000, 50.0);
   private static final double[][] BUTTONS = new double[][]{{0.4375, 1.28, 0.91, 0.19, 1.0}, {0.125, 1.31, 1.03, 0.1, 0.0}, {-0.125, 1.31, 1.03, 0.1, 2.0}};

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected double cogHeight() {
      return 1.25;
   }

   public DeliveryTruckEntity(EntityType<? extends DeliveryTruckEntity> type, Level level) {
      super(type, level);
   }

   public void startPrize(int tier, UUID owner, Vec3 target, Vec3 spawn) {
      this.prizeTier = tier;
      this.prizeOwner = owner;
      this.prizeTarget = target;
      this.prizeSpawn = spawn;
      this.prizeStage = 1;
      this.prizeTicks = 0;
   }

   @Override
   public void tick() {
      if (this.prizeTier > 0 && !this.level().isClientSide) {
         PrizeTruckDriver.drive(this);
         if (this.isRemoved()) {
            return;
         }
      }

      super.tick();
   }

   @Override
   public boolean canAddPassenger(Entity passenger) {
      return this.prizeTier == 0 && super.canAddPassenger(passenger);
   }

   @Override
   public InteractionResult interact(Player player, InteractionHand hand) {
      return this.prizeTier > 0 ? InteractionResult.PASS : super.interact(player, hand);
   }

   @Override
   public boolean hurt(DamageSource source, float amount) {
      return this.prizeTier > 0 ? false : super.hurt(source, amount);
   }

   @Override
   protected void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.getInt("PrizeTier") > 0) {
         this.discard();
      }
   }

   @Override
   protected void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putInt("PrizeTier", this.prizeTier);
   }

   @Override
   public int storageRows() {
      return 6;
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
      return this.prizeTier > 0 ? null : FUEL_SPEC;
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
   protected float hornVolume() {
      return 2.0F;
   }

   @Override
   public SoundEvent getEngineLoop() {
      return (SoundEvent)ModSounds.DELIVERY_TRUCK_ENGINE.get();
   }

   @Override
   public float[] getGearFractions() {
      return new float[]{0.0F, 0.2F, 0.4F, 0.6F, 0.8F, 1.0F, 1.01F};
   }

   public double getPassengersRidingOffset() {
      return 0.5;
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         int index = this.getPassengers().indexOf(passenger);
         double side = index == 0 ? 0.4375 : -0.4375;
         float yawRad = this.getYRot() * 0.017453292F;
         double ox = Mth.cos(yawRad) * side - Mth.sin(yawRad) * 0.5625;
         double oz = Mth.sin(yawRad) * side + Mth.cos(yawRad) * 0.5625;
         double y = this.getY() + this.getPassengersRidingOffset() + passenger.getMyRidingOffset();
         callback.accept(passenger, this.getX() + ox, y, this.getZ() + oz);
      }
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.DELIVERY_TRUCK;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.DELIVERY_TRUCK.get());
   }

   @Override
   public double[][] headlightOffsets() {
      return new double[][]{{-0.95, 1.15, 1.5}, {0.95, 1.15, 1.5}};
   }
}
