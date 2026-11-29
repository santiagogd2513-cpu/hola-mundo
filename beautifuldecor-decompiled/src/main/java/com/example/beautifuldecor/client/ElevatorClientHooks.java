package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.ElevatorCabinEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class ElevatorClientHooks {
   private ElevatorClientHooks() {
   }

   public static boolean isLocalPlayer(Entity entity) {
      return entity == Minecraft.m_91087_().f_91074_;
   }

   public static void startHum(ElevatorCabinEntity cabin) {
      Minecraft.m_91087_().m_91106_().m_120367_(new ElevatorHumSound(cabin));
   }
}
