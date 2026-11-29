package com.example.beautifuldecor.item;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;

public class RojoToroCanItem extends Item {
   public RojoToroCanItem() {
      super(
         new Properties()
            .stacksTo(16)
            .food(
               new Builder()
                  .nutrition(1)
                  .saturationMod(0.1F)
                  .alwaysEat()
                  .effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1), 1.0F)
                  .effect(new MobEffectInstance(MobEffects.JUMP, 1200, 1), 1.0F)
                  .build()
            )
      );
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.DRINK;
   }

   public SoundEvent getEatingSound() {
      return SoundEvents.GENERIC_DRINK;
   }

   public SoundEvent getDrinkingSound() {
      return SoundEvents.GENERIC_DRINK;
   }
}
