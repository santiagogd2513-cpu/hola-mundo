package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class BicycleEntity extends VehicleEntity {
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(0.82, 1.81, -0.01, 1.24);
   public static final float MAX_SPEED = 0.556F;
   private static final VehicleEntity.Spec SPEC = new VehicleEntity.Spec(
      0.556F, 0.12F, 0.02F, 8.0F, 0.028F, 0.985F, 0.34F, 22.0F, 3.2F, 8.0F, 0.09F, 0.6F, new double[]{0.52}, 1.0F, 120.0F, 9.0F, 1.0F, 1.0F
   );
   private static final VehiclePhysics.Params PHYSICS = new VehiclePhysics.Params(
      95.0, 700.0, 1.4, 3.8, 2.0, 0.5, 0.006, 0.1, 11.119999885559082, 2.3999999463558197
   );

   @Override
   protected VehicleHull.Spec hull() {
      return HULL;
   }

   @Override
   protected int wheelCount() {
      return 2;
   }

   @Override
   public int skinCount() {
      return 5;
   }

   @Override
   public String skinKey(int skin) {
      return "skin.beautifuldecor.bicycle." + skin;
   }

   public BicycleEntity(EntityType<? extends BicycleEntity> type, Level level) {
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
   protected SoundEvent getStartSound() {
      return null;
   }

   @Override
   protected SoundEvent getHornSound() {
      return (SoundEvent)ModSounds.BICYCLE_BELL.get();
   }

   @Override
   protected float hornVolume() {
      return 1.0F;
   }

   public double getPassengersRidingOffset() {
      return 0.55;
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return VehiclePaint.Kind.BICYCLE;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.BICYCLE.get());
   }

   @Override
   public double[][] headlightOffsets() {
      return new double[][]{{0.0, 1.0, 0.4}};
   }
}
