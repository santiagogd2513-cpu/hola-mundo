package com.example.beautifuldecor.entity;

import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class AirlinerEvents {
   private AirlinerEvents() {
   }

   @SubscribeEvent
   public static void onAttack(LivingAttackEvent event) {
      if (event.getEntity().getVehicle() instanceof AirlinerEntity && event.getSource().is(DamageTypes.IN_WALL)) {
         event.setCanceled(true);
      }
   }
}
