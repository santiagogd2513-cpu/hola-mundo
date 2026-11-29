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
            .m_41487_(16)
            .m_41489_(
               new Builder()
                  .m_38760_(1)
                  .m_38758_(0.1F)
                  .m_38765_()
                  .m_38762_(new MobEffectInstance(MobEffects.f_19596_, 1200, 1), 1.0F)
                  .m_38762_(new MobEffectInstance(MobEffects.f_19603_, 1200, 1), 1.0F)
                  .m_38767_()
            )
      );
   }

   public UseAnim m_6164_(ItemStack stack) {
      return UseAnim.DRINK;
   }

   public SoundEvent m_6061_() {
      return SoundEvents.f_11911_;
   }

   public SoundEvent m_6023_() {
      return SoundEvents.f_11911_;
   }
}
