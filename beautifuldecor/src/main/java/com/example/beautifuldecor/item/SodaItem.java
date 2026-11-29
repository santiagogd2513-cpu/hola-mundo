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
            .stacksTo(16)
            .food(
               new Builder()
                  .nutrition(nutrition)
                  .saturationMod(0.2F)
                  .alwaysEat()
                  .effect(() -> new MobEffectInstance(effect.get(), seconds * 20, amplifier), 1.0F)
                  .build()
            )
      );
      this.container = container;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.DRINK;
   }

   public SoundEvent getEatingSound() {
      return (SoundEvent)ModSounds.SODA_GULP.get();
   }

   public SoundEvent getDrinkingSound() {
      return (SoundEvent)ModSounds.SODA_GULP.get();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      InteractionResultHolder<ItemStack> result = super.use(level, player, hand);
      if (!level.isClientSide && result.getResult().consumesAction()) {
         level.playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ModSounds.SODA_OPEN.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
      }

      return result;
   }

   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
      ItemStack rest = super.finishUsingItem(stack, level, entity);
      if (entity instanceof Player player && !player.getAbilities().instabuild) {
         ItemStack empty = new ItemStack((ItemLike)this.container.get());
         if (rest.isEmpty()) {
            return empty;
         }

         if (!player.getInventory().add(empty)) {
            player.drop(empty, false);
         }
      }

      return rest;
   }
}
