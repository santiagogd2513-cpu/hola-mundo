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
      if (event.getEntity().m_20202_() instanceof AirlinerEntity && event.getSource().m_276093_(DamageTypes.f_268612_)) {
         event.setCanceled(true);
      }
   }
}
