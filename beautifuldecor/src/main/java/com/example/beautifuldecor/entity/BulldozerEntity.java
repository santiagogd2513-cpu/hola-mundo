package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;

public class BulldozerEntity extends VehicleEntity {
   public static final int ACTION_BLADE = 10;
   private static final EntityDataAccessor<Boolean> BLADE_DOWN = SynchedEntityData.defineId(BulldozerEntity.class, EntityDataSerializers.BOOLEAN);
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(2.15, 3.8, 0.03, 2.65);
   public static final float MAX_SPEED = 0.26F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      0.26F, 0.2F, 0.012F, 3.2F, 0.02F, 0.97F, 0.44F, 0.5F, -0.2F, 0.0F, 0.0F, 0.0F, new double[]{0.52, 1.02}, 2.2F, 140.0F, 4.0F, 0.6F, 1.0F
   );
   private static final double[][] SEATS = new double[][]{{0.0, -0.375}};
   private float blade;
   private float bladeO;
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      18000.0, 220000.0, 1.6, 5.0, 3.0, 2.4, 0.03, 1.2, 5.199999809265137, 4.000000059604645
   );
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.DIESEL.get(), 16000, 75.0);
   private static final double[][] BUTTONS = new double[][]{
      {0.0, 1.5, 0.05, 0.15, 1.0}, {0.125, 1.56, 0.16, 0.09, 0.0}, {-0.125, 1.56, 0.16, 0.09, 2.0}, {-0.4375, 1.44, -0.19, 0.11, 10.0}
   };

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected double cogHeight() {
      return 0.85;
   }

   public BulldozerEntity(EntityType<? extends BulldozerEntity> type, Level level) {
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
      return 1;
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
      return new float[]{0.0F, 0.4F, 0.8F, 1.0F, 1.01F};
   }

   public double getPassengersRidingOffset() {
      return 0.845;
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         float yawRad = this.getYRot() * 0.017453292F;
         double side = SEATS[0][0];
         double forward = SEATS[0][1];
         double ox = Mth.cos(yawRad) * side - Mth.sin(yawRad) * forward;
         double oz = Mth.sin(yawRad) * side + Mth.cos(yawRad) * forward;
         double y = this.getY() + this.getPassengersRidingOffset() + passenger.getMyRidingOffset();
         callback.accept(passenger, this.getX() + ox, y, this.getZ() + oz);
      }
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(BLADE_DOWN, false);
   }

   public boolean isBladeDown() {
      return (Boolean)this.entityData.get(BLADE_DOWN);
   }

   public float getBladeAnim(float partial) {
      return Mth.lerp(partial, this.bladeO, this.blade);
   }

   @Override
   protected void cabAction(ServerPlayer player, int action) {
      if (action == 10) {
         boolean down = !this.isBladeDown();
         this.entityData.set(BLADE_DOWN, down);
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 0.9F, down ? 0.6F : 0.8F);
         player.displayClientMessage(Component.translatable(down ? "hud.beautifuldecor.bulldozer_blade_down" : "hud.beautifuldecor.bulldozer_blade_up"), true);
      }
   }

   @Override
   public void tick() {
      super.tick();
      this.bladeO = this.blade;
      this.blade = this.blade + Mth.clamp((this.isBladeDown() ? 1.0F : 0.0F) - this.blade, -0.06F, 0.06F);
      if (!this.level().isClientSide && this.isBladeDown() && this.blade > 0.9F && Math.abs(this.getVisualSpeed()) > 0.01F) {
         this.breakAhead();
      }
   }

   private void breakAhead() {
      if (this.level() instanceof ServerLevel level && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         float yaw = this.getYRot() * 0.017453292F;
         double fx = -Mth.sin(yaw);
         double fz = Mth.cos(yaw);
         double lx = Mth.cos(yaw);
         double lz = Mth.sin(yaw);
         ServerPlayer driver = this.getControllingPassenger() instanceof ServerPlayer sp ? sp : null;
         double dir = this.getVisualSpeed() >= 0.0F ? 1.0 : -1.0;
         if (!(dir < 0.0)) {
            for (double d : new double[]{2.7, 3.2}) {
               for (int side = -1; side <= 1; side++) {
                  for (int dy = 0; dy <= 2; dy++) {
                     BlockPos pos = BlockPos.containing(this.getX() + fx * d + lx * side, this.getY() + 0.1 + dy, this.getZ() + fz * d + lz * side);
                     BlockState state = level.getBlockState(pos);
                     if (!state.isAir()
                        && state.getFluidState().isEmpty()
                        && !(state.getDestroySpeed(level, pos) < 0.0F)
                        && (driver == null || !MinecraftForge.EVENT_BUS.post(new BreakEvent(level, pos, state, driver)))) {
                        level.destroyBlock(pos, true, (Entity)(driver != null ? driver : this));
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   protected void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.entityData.set(BLADE_DOWN, tag.getBoolean("BladeDown"));
      this.blade = this.bladeO = this.isBladeDown() ? 1.0F : 0.0F;
   }

   @Override
   protected void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("BladeDown", this.isBladeDown());
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.BULLDOZER;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.BULLDOZER.get());
   }

   @Override
   public double[][] headlightOffsets() {
      return new double[][]{{-0.95, 1.15, 1.5}, {0.95, 1.15, 1.5}};
   }
}
