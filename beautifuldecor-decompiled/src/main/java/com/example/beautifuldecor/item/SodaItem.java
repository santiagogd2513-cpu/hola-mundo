package com.example.beautifuldecor.item;

import com.example.beautifuldecor.init.ModSounds;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class SodaItem extends Item {
   private final Supplier<Item> container;

   public SodaItem(Supplier<MobEffect> effect, int amplifier, int seconds, int nutrition, Supplier<Item> container) {
      super(
         new Properties()
            .m_41487_(16)
            .m_41489_(
               new Builder()
                  .m_38760_(nutrition)
                  .m_38758_(0.2F)
                  .m_38765_()
                  .effect(() -> new MobEffectInstance(effect.get(), seconds * 20, amplifier), 1.0F)
                  .m_38767_()
            )
      );
      this.container = container;
   }

   public UseAnim m_6164_(ItemStack stack) {
      return UseAnim.DRINK;
   }

   public SoundEvent m_6061_() {
      return (SoundEvent)ModSounds.SODA_GULP.get();
   }

   public SoundEvent m_6023_() {
      return (SoundEvent)ModSounds.SODA_GULP.get();
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      InteractionResultHolder<ItemStack> result = super.m_7203_(level, player, hand);
      if (!level.f_46443_ && result.m_19089_().m_19077_()) {
         level.m_6263_(null, player.m_20185_(), player.m_20186_(), player.m_20189_(), (SoundEvent)ModSounds.SODA_OPEN.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
      }

      return result;
   }

   public ItemStack m_5922_(ItemStack stack, Level level, LivingEntity entity) {
      ItemStack rest = super.m_5922_(stack, level, entity);
      if (entity instanceof Player player && !player.m_150110_().f_35937_) {
         ItemStack empty = new ItemStack((ItemLike)this.container.get());
         if (rest.m_41619_()) {
            return empty;
         }

         if (!player.m_150109_().m_36054_(empty)) {
            player.m_36176_(empty, false);
         }
      }

      return rest;
   }
}
