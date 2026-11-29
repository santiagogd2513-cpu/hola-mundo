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
   private static final EntityDataAccessor<Boolean> BLADE_DOWN = SynchedEntityData.m_135353_(BulldozerEntity.class, EntityDataSerializers.f_135035_);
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

   public double m_6048_() {
      return 0.845;
   }

   public void m_19956_(Entity passenger, MoveFunction callback) {
      if (this.m_20363_(passenger)) {
         float yawRad = this.m_146908_() * 0.017453292F;
         double side = SEATS[0][0];
         double forward = SEATS[0][1];
         double ox = Mth.m_14089_(yawRad) * side - Mth.m_14031_(yawRad) * forward;
         double oz = Mth.m_14031_(yawRad) * side + Mth.m_14089_(yawRad) * forward;
         double y = this.m_20186_() + this.m_6048_() + passenger.m_6049_();
         callback.m_20372_(passenger, this.m_20185_() + ox, y, this.m_20189_() + oz);
      }
   }

   @Override
   protected void m_8097_() {
      super.m_8097_();
      this.f_19804_.m_135372_(BLADE_DOWN, false);
   }

   public boolean isBladeDown() {
      return (Boolean)this.f_19804_.m_135370_(BLADE_DOWN);
   }

   public float getBladeAnim(float partial) {
      return Mth.m_14179_(partial, this.bladeO, this.blade);
   }

   @Override
   protected void cabAction(ServerPlayer player, int action) {
      if (action == 10) {
         boolean down = !this.isBladeDown();
         this.f_19804_.m_135381_(BLADE_DOWN, down);
         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12312_, SoundSource.NEUTRAL, 0.9F, down ? 0.6F : 0.8F);
         player.m_5661_(Component.m_237115_(down ? "hud.beautifuldecor.bulldozer_blade_down" : "hud.beautifuldecor.bulldozer_blade_up"), true);
      }
   }

   @Override
   public void m_8119_() {
      super.m_8119_();
      this.bladeO = this.blade;
      this.blade = this.blade + Mth.m_14036_((this.isBladeDown() ? 1.0F : 0.0F) - this.blade, -0.06F, 0.06F);
      if (!this.m_9236_().f_46443_ && this.isBladeDown() && this.blade > 0.9F && Math.abs(this.getVisualSpeed()) > 0.01F) {
         this.breakAhead();
      }
   }

   private void breakAhead() {
      if (this.m_9236_() instanceof ServerLevel level && level.m_46469_().m_46207_(GameRules.f_46132_)) {
         float yaw = this.m_146908_() * 0.017453292F;
         double fx = -Mth.m_14031_(yaw);
         double fz = Mth.m_14089_(yaw);
         double lx = Mth.m_14089_(yaw);
         double lz = Mth.m_14031_(yaw);
         ServerPlayer driver = this.m_6688_() instanceof ServerPlayer sp ? sp : null;
         double dir = this.getVisualSpeed() >= 0.0F ? 1.0 : -1.0;
         if (!(dir < 0.0)) {
            for (double d : new double[]{2.7, 3.2}) {
               for (int side = -1; side <= 1; side++) {
                  for (int dy = 0; dy <= 2; dy++) {
                     BlockPos pos = BlockPos.m_274561_(this.m_20185_() + fx * d + lx * side, this.m_20186_() + 0.1 + dy, this.m_20189_() + fz * d + lz * side);
                     BlockState state = level.m_8055_(pos);
                     if (!state.m_60795_()
                        && state.m_60819_().m_76178_()
                        && !(state.m_60800_(level, pos) < 0.0F)
                        && (driver == null || !MinecraftForge.EVENT_BUS.post(new BreakEvent(level, pos, state, driver)))) {
                        level.m_46953_(pos, true, (Entity)(driver != null ? driver : this));
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   protected void m_7378_(CompoundTag tag) {
      super.m_7378_(tag);
      this.f_19804_.m_135381_(BLADE_DOWN, tag.m_128471_("BladeDown"));
      this.blade = this.bladeO = this.isBladeDown() ? 1.0F : 0.0F;
   }

   @Override
   protected void m_7380_(CompoundTag tag) {
      super.m_7380_(tag);
      tag.m_128379_("BladeDown", this.isBladeDown());
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.BULLDOZER;
   }

   public ItemStack m_142340_() {
      return new ItemStack((ItemLike)ModItems.BULLDOZER.get());
   }

   @Override
   public double[][] headlightOffsets() {
      return new double[][]{{-0.95, 1.15, 1.5}, {0.95, 1.15, 1.5}};
   }
}
