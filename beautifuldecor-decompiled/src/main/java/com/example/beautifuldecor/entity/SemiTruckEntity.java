package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SemiTruckEntity extends VehicleEntity {
   public static final int ACTION_HITCH = 4;
   public static final int ACTION_RAMP = 5;
   public static final double HITCH_BACK = 2.25;
   public static final float MAX_SPEED = 0.72F;
   private static final EntityDataAccessor<Integer> TRAILER_ID = SynchedEntityData.m_135353_(SemiTruckEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> TRAILER_KG = SynchedEntityData.m_135353_(SemiTruckEntity.class, EntityDataSerializers.f_135028_);
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(2.8, 7.7, 0.0, 3.5);
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      0.72F, 0.28F, 0.016F, 2.8F, 0.024F, 0.988F, 0.5F, 1.8F, -0.5F, 0.0F, 0.08F, 0.45F, new double[]{0.52, 1.02}, 2.4F, 140.0F, 7.0F, 0.66F, 1.2F
   );
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      9000.0, 330000.0, 1.3, 4.5, 3.0, 4.2, 0.012, 1.2, 14.40000057220459, 5.600000023841858
   );
   private static final double SEAT_SIDE = 0.5;
   private static final double SEAT_FORWARD = 0.25;
   private static final double[][] BUTTONS = new double[][]{
      {0.5, 1.75, 0.75, 0.19, 1.0},
      {0.125, 1.81, 0.906, 0.1, 0.0},
      {-0.125, 1.81, 0.906, 0.1, 2.0},
      {-0.5, 1.81, 0.906, 0.12, 4.0},
      {-0.3125, 1.81, 0.906, 0.09, 5.0}
   };
   private static final FuelVehicle.Spec FUEL_SPEC = new FuelVehicle.Spec(() -> (Fluid)ModFluids.DIESEL.get(), 32000, 60.0);

   public SemiTruckEntity(EntityType<? extends SemiTruckEntity> type, Level level) {
      super(type, level);
   }

   @Override
   protected void m_8097_() {
      super.m_8097_();
      this.f_19804_.m_135372_(TRAILER_ID, -1);
      this.f_19804_.m_135372_(TRAILER_KG, 0);
   }

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected double cogHeight() {
      return 1.7;
   }

   @Override
   protected void onRolledOver() {
      if (this.getTrailerId() >= 0) {
         this.uncouple();
      }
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
   protected VehiclePhysics.Params physics() {
      return PHYSICS;
   }

   @Override
   protected VehicleImpact.Profile impactProfile() {
      return VehicleImpact.TRUCK;
   }

   @Override
   public double totalMassKg() {
      return super.totalMassKg() + ((Integer)this.f_19804_.m_135370_(TRAILER_KG)).intValue();
   }

   @Override
   public int storageRows() {
      return 3;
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
      return 2.4F;
   }

   @Override
   public SoundEvent getEngineLoop() {
      return (SoundEvent)ModSounds.DELIVERY_TRUCK_ENGINE.get();
   }

   @Override
   public float[] getGearFractions() {
      return new float[]{0.0F, 0.15F, 0.3F, 0.45F, 0.6F, 0.75F, 0.9F, 1.01F};
   }

   public double m_6048_() {
      return 0.9375;
   }

   public void m_19956_(Entity passenger, MoveFunction callback) {
      if (this.m_20363_(passenger)) {
         int index = this.m_20197_().indexOf(passenger);
         double side = index == 0 ? 0.5 : -0.5;
         float yawRad = this.m_146908_() * 0.017453292F;
         double ox = Mth.m_14089_(yawRad) * side - Mth.m_14031_(yawRad) * 0.25;
         double oz = Mth.m_14031_(yawRad) * side + Mth.m_14089_(yawRad) * 0.25;
         double y = this.m_20186_() + this.m_6048_() + passenger.m_6049_();
         callback.m_20372_(passenger, this.m_20185_() + ox, y, this.m_20189_() + oz);
      }
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.SEMI_TRUCK;
   }

   public ItemStack m_142340_() {
      return new ItemStack((ItemLike)ModItems.SEMI_TRUCK.get());
   }

   public Vec3 hitchPoint() {
      float yaw = this.m_146908_() * 0.017453292F;
      return new Vec3(this.m_20185_() + Mth.m_14031_(yaw) * 2.25, this.m_20186_(), this.m_20189_() - Mth.m_14089_(yaw) * 2.25);
   }

   public int getTrailerId() {
      return (Integer)this.f_19804_.m_135370_(TRAILER_ID);
   }

   @Nullable
   public TrailerEntity getTrailer() {
      int id = this.getTrailerId();
      if (id < 0) {
         return null;
      } else {
         return this.m_9236_().m_6815_(id) instanceof TrailerEntity t && !t.m_213877_() ? t : null;
      }
   }

   public void setTrailerId(int id) {
      this.f_19804_.m_135381_(TRAILER_ID, id);
      if (id < 0) {
         this.f_19804_.m_135381_(TRAILER_KG, 0);
      }
   }

   public void setTrailerKg(int kg) {
      if ((Integer)this.f_19804_.m_135370_(TRAILER_KG) != kg) {
         this.f_19804_.m_135381_(TRAILER_KG, kg);
      }
   }

   @Override
   public void m_8119_() {
      super.m_8119_();
      int id = this.getTrailerId();
      if (id >= 0) {
         if (this.m_9236_().m_6815_(id) instanceof TrailerEntity trailer && !trailer.m_213877_()) {
            trailer.follow(this);
         } else if (!this.m_9236_().f_46443_) {
            this.setTrailerId(-1);
         }
      } else if (!this.m_9236_().f_46443_ && this.f_19797_ % 4 == 0 && this.m_6688_() != null) {
         this.tryAutoCouple();
      }
   }

   private void tryAutoCouple() {
      if (this.getTrailer() == null && !(Math.abs(this.getVisualSpeed()) > 0.35F)) {
         TrailerEntity best = this.findFreeTrailer(1.0, 40.0);
         if (best != null) {
            this.couple(best);
         }
      }
   }

   @Nullable
   private TrailerEntity findFreeTrailer(double radius, double maxYawDiff) {
      Vec3 h = this.hitchPoint();
      AABB box = new AABB(h, h).m_82377_(radius, 2.0, radius);
      List<TrailerEntity> list = this.m_9236_().m_45976_(TrailerEntity.class, box);
      TrailerEntity best = null;
      double bestD = 1.7976931348623157E308;

      for (TrailerEntity t : list) {
         if (!t.isCoupled() && !t.m_213877_()) {
            double dx = t.m_20185_() - h.f_82479_;
            double dz = t.m_20189_() - h.f_82481_;
            double d = dx * dx + dz * dz;
            double yawDiff = Math.abs(Mth.m_14177_(t.m_146908_() - this.m_146908_()));
            if (d <= radius * radius && yawDiff <= maxYawDiff && d < bestD) {
               best = t;
               bestD = d;
            }
         }
      }

      return best;
   }

   private void couple(TrailerEntity trailer) {
      this.setTrailerId(trailer.m_19879_());
      trailer.setTractor(this);
      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11669_, SoundSource.NEUTRAL, 0.7F, 0.6F);
      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12311_, SoundSource.NEUTRAL, 0.8F, 0.7F);
   }

   public void uncouple() {
      TrailerEntity trailer = this.getTrailer();
      if (trailer != null) {
         trailer.release();
      }

      this.setTrailerId(-1);
      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12312_, SoundSource.NEUTRAL, 0.8F, 0.7F);
   }

   @Override
   protected void cabAction(ServerPlayer player, int action) {
      if (action == 5) {
         TrailerEntity t = this.getTrailer();
         if (t == null) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.ramp_no_trailer"), true);
         } else {
            t.cycleRamp(player);
         }
      } else if (action == 4) {
         if (this.getTrailerId() >= 0) {
            this.uncouple();
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.trailer_released"), true);
         } else {
            TrailerEntity near = this.findFreeTrailer(3.5, 75.0);
            if (near != null) {
               this.couple(near);
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.trailer_hitched"), true);
            } else {
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.trailer_none"), true);
            }
         }
      }
   }

   @Override
   public void m_142687_(RemovalReason reason) {
      if (!this.m_9236_().f_46443_ && this.getTrailerId() >= 0) {
         TrailerEntity trailer = this.getTrailer();
         if (trailer != null) {
            trailer.release();
         }
      }

      super.m_142687_(reason);
   }

   @Override
   public double[][] headlightOffsets() {
      return new double[][]{{-0.95, 1.15, 1.5}, {0.95, 1.15, 1.5}};
   }
}
